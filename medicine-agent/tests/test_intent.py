import pytest
from pydantic import ValidationError

from app.agent.intent import Ambiguity, Category, Classification, Intent, Source, Target
from app.agent.intent_rules import classify


@pytest.mark.parametrize("fields", [
    dict(primary="CATALOG.REFUND"),
    dict(primary="CONSULT.SEARCH"),
    dict(primary=Intent.SEARCH, secondary=["TRADE.COMPLAINT"]),
    dict(primary=Intent.QUALITY, secondary=[Intent.REFUND, Intent.REFUND]),
    dict(primary=Intent.PAYMENT, secondary=[Intent.PAYMENT]),
    dict(primary=Intent.CONTACT, requestedTarget="ROBOT"),
    dict(primary=Intent.CONTACT, requestedTarget="SUPPORT", excluded_targets=["SUPPORT"]),
    dict(primary=Intent.CONTACT, excluded_targets=["NONE"]),
    dict(primary=Intent.SEARCH, refund_status=True),
    dict(primary=None),
    dict(primary=None, ambiguity=Ambiguity.UNKNOWN, source=Source.ABSTAIN, secondary=[Intent.FIT]),
    dict(primary=Intent.SEARCH, source=Source.ABSTAIN),
    dict(primary=Intent.SEARCH, source=Source.ROLE),
    dict(primary=Intent.SEARCH, action="CATALOG_READ"),
    dict(primary=Intent.SEARCH, available_targets=["SUPPORT"]),
])
def test_reject_invalid_or_conflicting_labels(fields):
    with pytest.raises(ValidationError):
        Classification(**fields)


def test_role_alias_and_category():
    result = classify("帮我转给一位药剂师吧")
    assert result.primary.category == Category.SERVICE
    assert result.source == Source.ROLE
    data = result.model_dump(by_alias=True, mode="json")
    assert data["requestedTarget"] == "PHARMACIST"
    assert not data["ambiguous"]


@pytest.mark.parametrize("message, intent, target", [
    ("能帮我搜一下这款药吗", Intent.SEARCH, Target.NONE),
    ("这两种包装有什么区别呀", Intent.SPEC, Target.NONE),
    ("还有别的剂型没", Intent.SPEC, Target.NONE),
    ("配送区域在哪儿看", Intent.COVERAGE, Target.NONE),
    ("物流进度怎么查", Intent.TRACK, Target.NONE),
    ("快递已经签收了但我没收到", Intent.EXCEPTION, Target.NONE),
    ("还没收到验证码", Intent.ACCOUNT, Target.NONE),
    ("我没有收到退款", Intent.REFUND, Target.NONE),
    ("验证码过期了", Intent.ACCOUNT, Target.NONE),
    ("查订单到哪了", Intent.TRACK, Target.NONE),
    ("为什么扣了两次钱", Intent.PAYMENT, Target.NONE),
    ("不查商品，直接问医生", Intent.CONTACT, Target.CLINICIAN),
    ("不想找医生只要问药师", Intent.CONTACT, Target.PHARMACIST),
    ("付完款一直显示待支付", Intent.PAYMENT, Target.NONE),
    ("收到的规格不符", Intent.FULFILLMENT, Target.NONE),
    ("请问下医生这两种能一起用不", Intent.COMBINATION, Target.CLINICIAN),
    ("药师说的这个我能不能吃", Intent.FIT, Target.NONE),
    ("说明书写了哪些注意事项", Intent.PRECAUTION, Target.NONE),
    ("我这种情况该吃几片", Intent.FIT, Target.NONE),
    ("我吃这个行不行", Intent.FIT, Target.NONE),
    ("不要查库存，我只要找大夫", Intent.CONTACT, Target.CLINICIAN),
    ("我没想找药师，只想看价格", Intent.AVAILABILITY, Target.NONE),
    ("不用找医生，转接平台客服", Intent.CONTACT, Target.SUPPORT),
    ("不是要退钱，而是问配送进度", Intent.TRACK, Target.NONE),
    ("别给我转人工，想看成分", Intent.INGREDIENT, Target.NONE),
    ("不要找医生只想查一下库存", Intent.AVAILABILITY, Target.NONE),
    ("不想查商品了，找个真人", Intent.CONTACT, Target.ANY),
    ("替我加购并提交订单", Intent.CART, Target.NONE),
])
def test_paraphrases_and_local_negation(message, intent, target):
    result = classify(message)
    assert result.primary == intent
    assert result.requested_target == target
    assert not result.secondary and not result.ambiguous


@pytest.mark.parametrize("message, reason", [
    ("", Ambiguity.UNKNOWN),
    ("那怎么办啊", Ambiguity.UNKNOWN),
    ("不需要人工", Ambiguity.UNKNOWN),
    ("医生说再看看", Ambiguity.UNKNOWN),
    ("没收到", Ambiguity.UNKNOWN),
    ("怎么还不来啊", Ambiguity.UNKNOWN),
    ("转医生还是药师", Ambiguity.CONFLICTING_TARGETS),
    ("帮我找医生，又不想找医生", Ambiguity.CONFLICTING_TARGETS),
    ("是查库存还是申请退款", Ambiguity.CONFLICTING_INTENTS),
])
def test_unknown_and_conflicting_messages(message, reason):
    result = classify(message)
    assert result.ambiguous and result.ambiguity == reason
    if reason == Ambiguity.UNKNOWN:
        assert result.primary is None and result.source == Source.ABSTAIN


def test_quality_precedes_refund_and_duplicates_are_merged():
    result = classify("我要退款，收到的包装破损了，帮我退钱！")
    assert result.primary == Intent.QUALITY
    assert result.secondary == (Intent.REFUND,)
    assert not result.refund_status
