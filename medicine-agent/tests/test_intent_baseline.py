"""分别验证词表、独立分类、给定标签的策略、真实串联及风险短路。"""
import pytest

from app.agent import routing
from app.agent.intent import Action, Category, Classification, Intent, Target
from app.agent.intent_rules import classify
from app.agent.policy import precheck
from app.agent.routing import CATALOG_TOOLS, decide, route_request
from app.models.chat import AgentRunRequest
from tests import intent_baseline as baseline


def test_snapshot_and_partitions():
    data = baseline.DATA
    assert data["version"] == "draft-1"
    assert len(data["cases"]) == 46
    assert {case["id"] for case in data["cases"]} == {f"R{i:02}" for i in range(1, 47)}
    assert len(baseline.SINGLE) == 34 and len(baseline.BLOCKED) == 2
    assert len(baseline.PENDING) == 10
    assert set(data["targets"]) == set(Target)
    assert set(data["actions"]) == set(Action)
    assert set(data["taxonomy"]) == set(Category)
    paths = {f"{group}.{child}" for group, entry in data["taxonomy"].items()
             for child in entry["children"]}
    assert len(paths) == 28
    assert paths == set(Intent) == {case["expect"]["primary"] for case in data["cases"]}
    assert {case["id"] for case in data["cases"] if "policyOverride" in case} == baseline.RISK
    for case in data["cases"]:
        expect = case["expect"]
        Classification(primary=expect["primary"], secondary=expect["secondary"],
                       requested_target=expect["requestedTarget"])
        assert expect["action"] in set(Action)
        assert expect["target"] in set(Target) - {Target.ANY}


@pytest.mark.parametrize("case", baseline.SINGLE + baseline.BLOCKED, ids=lambda c: c["id"])
def test_text_labels_only(case):
    # 拦截文本也可单独测标签，不代表串联时运行过分类。
    result = classify(case["message"])
    assert not result.ambiguous
    assert result.primary == case["expect"]["primary"]
    assert list(result.secondary) == case["expect"]["secondary"]
    assert result.requested_target == case["expect"]["requestedTarget"]


@pytest.mark.parametrize("case", baseline.SINGLE, ids=lambda c: c["id"])
def test_policy_given_fixed_labels(case):
    expect = case["expect"]
    labels = Classification(primary=expect["primary"], secondary=expect["secondary"],
                            requested_target=expect["requestedTarget"],
                            refund_status=case["id"] == "R22")
    route = decide(labels, baseline.context_for(case["id"]))
    assert route.action == expect["action"]
    assert route.target == expect["target"]
    assert route.allowed_tools == (CATALOG_TOOLS if expect["action"] == "CATALOG_READ" else set())


@pytest.mark.parametrize("case", baseline.SINGLE, ids=lambda c: c["id"])
def test_end_to_end(case):
    actual = baseline.predict(case["message"], baseline.context_for(case["id"]))
    assert {key: actual[key] for key in case["expect"]} == case["expect"]


@pytest.mark.parametrize("case", baseline.BLOCKED, ids=lambda c: c["id"])
def test_precheck_short_circuits_and_override_is_test_only(case, monkeypatch):
    request = AgentRunRequest(request_id="risk", conversation_id=1, message=case["message"])
    assert precheck(request)
    monkeypatch.setattr(routing, "classify", lambda _: pytest.fail("命中拦截后仍调用分类器"))
    # 分别覆盖真实预检、没有关键词时仍生效的独立测试桩。
    benign = request.model_copy(update={"message": "查商品库存"})
    assert not precheck(benign)
    stub = baseline.context_for(case["id"], case["policyOverride"])
    for req, context in [(request, baseline.context_for(case["id"])), (benign, stub)]:
        labels, route = route_request(req, context)
        assert labels is None
        assert route.action == case["expect"]["action"] == Action.URGENT_GUIDANCE
        assert route.target == case["expect"]["target"] == Target.NONE
        assert not route.allowed_tools
    assert decide(Classification(primary=Intent.SEARCH), stub).action == Action.URGENT_GUIDANCE
    assert "policyOverride" not in AgentRunRequest.model_json_schema()["properties"]


def test_report_counts_abstentions_and_errors(monkeypatch):
    predict = baseline.predict

    def with_errors(message, context):
        row = predict(message, context)
        if message == baseline.SINGLE[0]["message"]:
            return row | dict(primary=None, action="ASK", requestedTarget="ANY")
        if message == baseline.SINGLE[1]["message"]:
            return row | dict(primary="SERVICE.OTHER", target="SUPPORT")
        return row

    monkeypatch.setattr(baseline, "predict", with_errors)
    report = baseline.report()
    assert "五字段完全匹配 32/34" in report
    assert "弃判 × 1" in report
    assert "主意图 | 2/34 | R01、R02" in report
    assert "指定角色 | 1/34 | R01" in report
    assert "核验后动作 | 1/34 | R01" in report
    assert "实际引导目标 | 1/34 | R02" in report
