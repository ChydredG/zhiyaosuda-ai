"""单轮中文规则基线。输入仅为本轮文本，不做医疗风险判断。"""
import re
import unicodedata

from app.agent.intent import Ambiguity, Classification, Intent, Source, Target

RULE_VERSION = "2.4.0"

_ROLES = {
    Target.CLINICIAN: r"医生|医师|大夫",
    Target.PHARMACIST: r"药师|药剂师",
    Target.SUPPORT: r"(?:人工|平台|在线|售后)?客服",
    Target.ANY: r"人工(?!客服)|真人",
}
_REQUEST = r"(?:找|问|咨询|联系|接通|转接?|叫|请|要|让|看)(?:一?下|一?个|一?位|给我|到|给|专业的|在线的){0,3}"
_SPLIT = re.compile(r"[,。.!?;、\n]+|(?:而是|但是|不过|只想|只要|改为|改成)")
# 否定仅作用于明确拒绝的业务请求。不能消掉“没收到”“能不能”“不舒服”等事实或问题。
_REJECT = re.compile(
    r"(?<!是)(?:不是(?:要|想)?|没(?:有)?(?:要|想)|不想|不需要|不要|不用|无需|"
    r"不(?=找|问|转|查|退)|别(?=再|给|帮|找|问|转|联系|查|搜|买|退|叫|推))"
)

# 前面的具体诉求优先。只在同一分句内匹配关联词，避免把下一句的对象借过来。
_RULES = (
    (Intent.AFTER_USE, r"(?:吃了|服了|服用|用完|用药|吃完|吃药|用了).{0,16}"
                       r"(?:不适|不舒服|难受|不良反应|头晕|很晕|发晕|眼前一黑|恶心|起疹)"),
    (Intent.ASSESSMENT, r"诊断|看病|问诊|评估症状|什么病|开(?:个|张|一张|点|些)?(?:处方|药(?!师))|"
                        r"(?:药量|剂量|治疗方案).{0,4}(?:调|改|增|减)|"
                        r"(?:调|改|增加|减少).{0,5}(?:药量|剂量|治疗方案)|停药|换药"),
    (Intent.COMBINATION, r"(?:一起|同时|搭配|合并|一块儿?|混着)(?:服用?|吃|用|使用)|联用|重复用药"),
    (Intent.FIT, r"(?:能不能|可不可以|能否|可以|能|适合)(?:给.{1,4})?(?:服用?|用|吃|使用)|"
                 r"适不适合|是否适合|适合(?:我|他|她|孩子|老人)|"
                 r"(?:我|他|她|孩子).{0,6}(?:怎么吃|怎么用|怎么服用|吃几|用多少|吃多少)|"
                 r"(?:我|他|她|孩子).{0,4}(?:吃|服用|用药).{0,6}(?:行不行|可不可以|合适吗)"),
    (Intent.QUALITY, r"破损|破了|(?:药|商品|产品|包装|有效期).{0,6}过期|变质|质量有?问题|发霉|临期|漏液|封口.{0,4}(?:开了|异常)"),
    (Intent.PAYMENT, r"(?:付款|支付|扣款|扣费).{0,6}(?:失败|异常|问题|不了|两次|重复|没成功)|"
                     r"(?:重复|多次|多)(?:付款|支付|扣)|扣了两次|"
                     r"(?:付过|付完|付了|已付|扣了|已扣).{0,10}(?:待支付|未支付|待付款)"),
    (Intent.COMPLAINT, r"投诉|服务态度"),
    (Intent.FULFILLMENT, r"错发|发错|漏发|少发|少了.{0,3}(?:盒|件)|(?:规格|数量|商品|包装).{0,3}(?:不符|不对|不一致)"),
    (Intent.EXCEPTION, r"送错|丢件|包裹丢|配送异常|(?:没|没有|未)收到(?:货|包裹|快递|商品|药)"),
    (Intent.DELAY, r"催(?:单|送|配送|骑手)|(?:配送|送货|骑手).{0,4}超时|还没(?:有)?送|配送太慢|迟迟没到"),
    (Intent.TRACK, r"(?:骑手|快递|物流|配送(?!范围|条件|区域|费)|订单|那单|这单).{0,8}"
                   r"(?:到哪|快到|多久到|进度|位置|在哪)|(?:查|看).{0,4}(?:物流|配送进度)"),
    (Intent.COVERAGE, r"(?:配送|送货)(?:范围|条件|区域|费)|能送到|支持配送|可以配送"),
    (Intent.REFUND, r"退款|退钱|退费|退回.{0,4}钱|钱.{0,4}退|退货"),
    (Intent.CANCEL, r"取消(?:这笔|这个|我的)?(?:订单|下单)|(?:能|想|要|怎么)取消|撤单"),
    (Intent.STATUS, r"订单.{0,10}(?:状态|进度|出库|发货)|查.{0,4}订单|订单详情"),
    (Intent.CART, r"购物车|加购|下单|提交订单|结账|付款|支付"),
    (Intent.INGREDIENT, r"成分|配方"),
    (Intent.INDICATION, r"适应[症证]|功能主治"),
    (Intent.DIRECTIONS, r"用法|用量|服用方法"),
    (Intent.PRECAUTION, r"禁忌|相互作用|注意事项|不良反应|副作用"),
    (Intent.STORAGE, r"贮藏|储藏|储存|保存(?:方法|条件)|怎么保存"),
    (Intent.ACCOUNT, r"登录|验证码|账号|帐号|密码|注册"),
    (Intent.USAGE, r"(?:咨询|聊天|对话|历史)记录|怎么使用(?:平台|商城)|使用帮助"),
    (Intent.AVAILABILITY, r"价格|多少钱|库存|有货|缺货|余量|售价|卖多少"),
    (Intent.SPEC, r"规格|剂型|(?:包装|大盒|小盒).{0,6}(?:区别|差别|不同)|每盒几"),
    (Intent.OTHER, r"求职信|简历|写.{0,4}(?:诗|作文|代码)|天气预报|讲笑话"),
)
_SEARCH = re.compile(r"(?:查|找|搜|买|有)(?:一下|一款|没有)?(?:商品|药品|药物|这款药|这种药)|(?:有|卖).{1,16}(?:片|胶囊|颗粒|口服液|糖浆|膏|药)吗")
_PACKAGES = re.compile(r"(?:买|订|下单).{0,5}([大小中]盒).{0,8}(?:收到|发来|送来).{0,5}([大小中]盒)")
_NOT_RECEIVED = re.compile(r"(?:没|没有|未)收到")


def _roles(clause: str) -> set[Target]:
    return {target for target, role in _ROLES.items()
            if re.search(rf"{_REQUEST}(?:{role})(?!说|告诉|建议|开的)", clause)
            or re.search(rf"(?:^|或者?|还是|和)(?:{role})(?:$|在吗|在线吗|吗|吧|呢|或|和|还是)", clause)}


def _match_intents(clauses: list[str]) -> list[Intent]:
    # 分句匹配，按意图去重。咨询、质量异常在规则表中优先，次序不受分句顺序影响。
    hits = set()
    for clause in clauses:
        matched = {intent for intent, pattern in _RULES if re.search(pattern, clause)}
        if not matched and _SEARCH.search(clause):
            matched.add(Intent.SEARCH)
        hits.update(matched)
    positive = "\n".join(clauses)
    packages = _PACKAGES.search(positive.replace("\n", ""))
    if packages and packages[1] != packages[2]:
        hits.add(Intent.FULFILLMENT)
    # “没收到”的对象也可能是退款或验证码。没有指向配送的证据时允许弃判。
    if _NOT_RECEIVED.search(positive) and re.search(r"送达|签收|快递|物流|骑手", positive):
        hits.add(Intent.EXCEPTION)
    if hits & {Intent.PAYMENT, Intent.CANCEL}:
        hits.discard(Intent.CART)
    if Intent.TRACK in hits:
        hits.discard(Intent.STATUS)
    if Intent.FULFILLMENT in hits:
        hits.discard(Intent.SPEC)
    if Intent.AFTER_USE in hits:
        hits.discard(Intent.PRECAUTION)
    ordered = [intent for intent, _ in _RULES if intent in hits]
    if Intent.SEARCH in hits and not hits.intersection({Intent.SPEC, Intent.AVAILABILITY}):
        ordered.append(Intent.SEARCH)
    return ordered


def _split_requests(message: str):
    text = re.sub(r"[ \t]+", "", unicodedata.normalize("NFKC", message))
    for part in _SPLIT.split(text):
        if not part:
            continue
        # 仅排除否定词后的请求，保留同一分句中在它之前提出的业务问题。
        rejection = _REJECT.search(part)
        if rejection:
            yield part[:rejection.start()], part[rejection.end():]
        else:
            yield part, ""


def positive_text(message: str) -> str:
    """名称线索只从用户仍在请求的部分提取。预检始终使用未裁剪的全文。"""
    return "\n".join(head for head, _ in _split_requests(message) if head)


def classify(message: str) -> Classification:
    requested, excluded = set(), set()
    clauses = []
    for head, rejected in _split_requests(message):
        if rejected:
            excluded.update(_roles(rejected))
        requested.update(_roles(head))
        if head:
            clauses.append(head)

    if len(requested) > 1:
        requested.discard(Target.ANY)
    conflict = len(requested) > 1 or bool(requested & excluded)
    target = Target.NONE if conflict or not requested else next(iter(requested))

    positive = "\n".join(clauses)
    hits = _match_intents(clauses)
    source = Source.KEYWORD
    if not hits and requested:
        hits.append(Intent.CONTACT)
        source = Source.ROLE
    if not hits:
        return Classification(primary=None, source=Source.ABSTAIN,
                              ambiguity=Ambiguity.UNKNOWN, excluded_targets=excluded)

    ambiguity = None
    if conflict:
        ambiguity = Ambiguity.CONFLICTING_TARGETS
    elif len(hits) > 1 and re.search(r"还是|或者|二选一", positive):
        ambiguity = Ambiguity.CONFLICTING_INTENTS
    return Classification(
        primary=hits[0], secondary=tuple(hits[1:]), requested_target=target,
        excluded_targets=excluded, source=source, ambiguity=ambiguity,
        refund_status=Intent.REFUND in hits and bool(
            _NOT_RECEIVED.search(positive) or re.search(r"到账|进度|退到哪|退了没|多久能退|退款状态", positive)
        ),
        expedited=Intent.DELAY in hits or bool(re.search(r"着急|急着|快点|赶快|太慢|尽快|马上", positive)),
    )
