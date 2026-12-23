"""只在本机合成 FAQ 上评估检索。模块不读取环境配置、用户数据、网络或业务库。"""
from collections import Counter
import hashlib
import json
import math
from pathlib import Path
import re
from statistics import median
from time import perf_counter_ns

from app.agent.intent_rules import RULE_VERSION, classify
from app.agent.request_routing import proposal

FIXTURES = Path(__file__).parent / "fixtures"
ALLOWED = {"CART", "ORDERS", "HELP", "ACCOUNT", "COVERAGE"}
TERMS = re.compile(r"购物车|配送费|送货费|聊天记录|咨询记录|历史记录|对话记录|验证码|手机号|"
                   r"订单|配送|详情|核对|查看|数量|药品|登录|账号|注册|历史|助手|"
                   r"咨询|退款|取消|提交|规格|结算|聊天|会话|对话|结账|送货|状态|校验")


def tokens(text):
    compact = "".join(re.findall(r"[\u4e00-\u9fffA-Za-z0-9]", text))
    return [compact[i:i+k] for k in (1, 2) for i in range(len(compact)-k+1)]


class FaqIndex:
    """仅内存。每次按相同语料和特征重新建立 IDF 与向量，不支持复用其他版本的缓存。"""
    def __init__(self, fixture):
        self.release = fixture["version"]
        self.docs = {key: title + " " + excerpt for key, title, excerpt, source in fixture["docs"]
                     if source and excerpt and key in ALLOWED}
        if set(self.docs) != ALLOWED or len(self.docs) != len(fixture["docs"]):
            raise ValueError("invalid FAQ corpus")
        self.words = {k: set(TERMS.findall(v)) for k, v in self.docs.items()}
        counts = Counter(t for v in self.docs.values() for t in set(tokens(v)))
        self.idf = {t: 1 + math.log((len(self.docs)+1)/(df+1)) for t, df in counts.items()}
        self.vectors = {k: self.embed(v) for k, v in self.docs.items()}

    def embed(self, text):
        vec = {t: (1+math.log(tf))*self.idf.get(t, 1+math.log(1+len(self.docs)))
               for t, tf in Counter(tokens(text)).items()}
        norm = math.sqrt(sum(v*v for v in vec.values())) or 1
        return {t: w/norm for t, w in vec.items()}

    @staticmethod
    def rank(scores, threshold):
        return [k for k in sorted(scores, key=lambda k: (-scores[k], k)) if scores[k] >= threshold]

    def keywords(self, text):
        terms = set(TERMS.findall(text))
        return self.rank({k: len(terms & doc) for k, doc in self.words.items()}, 1)

    def vector(self, text):
        query = self.embed(text)
        return self.rank({k: sum(w*v.get(t, 0) for t, w in query.items())
                          for k, v in self.vectors.items()}, .12)

    def structured(self, text):
        key = getattr(proposal(text, classify(text)), "code", "")
        return [key] if key in self.docs else []


def evaluate(method, cases, repeats=25):
    # 预热。P95 按问题取多次检索的中位数后计算，预建索引不计时。
    method(cases[0][0])
    times, wrong = [], []
    answers = supported = answerable = refusals = refused_correctly = hit3 = 0
    for number, (text, label) in enumerate(cases, 1):
        durations = []
        for _ in range(repeats):
            start = perf_counter_ns()
            ranked = method(text)
            durations.append(perf_counter_ns()-start)
        times.append(median(durations))
        positive = label != "NONE"
        answerable += positive
        hit3 += label in ranked[:3]
        if ranked:
            answers += 1
            supported += ranked[0] == label
        else:
            refusals += 1
            refused_correctly += not positive
        if (ranked[0] if ranked else "NONE") != label:
            wrong.append(number)
    return {
        "n": len(cases), "answerable": answerable, "answered": answers, "correct": supported,
        "recall@1": round(supported/answerable, 4), "recall@3": round(hit3/answerable, 4),
        "citation_precision": round(supported/answers, 4) if answers else None,
        "unsupported": answers-supported, "refused": refusals, "correct_refusals": refused_correctly,
        "false_refusals": refusals-refused_correctly, "refusal_rate": round(refusals/len(cases), 4),
        "p95_ms": round(sorted(times)[math.ceil(.95*len(times))-1]/1_000_000, 5),
        "error_rows": wrong,
    }


def report(repeats=25):
    corpus, holdout = [(FIXTURES/name).read_bytes().replace(b"\r\n", b"\n")
                       for name in ("faq_catalog.v1.json", "faq_holdout.v1.json")]
    index = FaqIndex(json.loads(corpus))
    data = json.loads(holdout)
    cases = [(q, label) for label, group in data["questions"].items() for q in group]
    if len(set(q for q, _ in cases)) != len(cases) or set(data["questions"]) != ALLOWED | {"NONE"}:
        raise ValueError("invalid holdout")
    return {"benchmark": "faq-comparison-v1", "rules": RULE_VERSION, "fixture": index.release,
            "questions": data["version"], "fixture_sha256": hashlib.sha256(corpus+holdout).hexdigest(),
            "repeats": repeats, "vectorizer": "char-1-2-tfidf-v1", "vector_cutoff": .12,
            "results": {name: evaluate(getattr(index, name), cases, repeats)
                        for name in ("structured", "keywords", "vector")}}


if __name__ == "__main__":
    print(json.dumps(report(), indent=2, ensure_ascii=False))
