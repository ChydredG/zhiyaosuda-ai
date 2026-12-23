import asyncio
import json
from pathlib import Path
import shutil
from unittest.mock import AsyncMock

import pytest

from app.agent.policy import Evidence
from app.agent.routing import CATALOG_TOOLS
from app.agent.workflows import load_workflows
from app.tools.drug_tools import SearchArgs
from app.tools.registry import Tool, ToolRegistry
from tests.faq_benchmark import report, FaqIndex, FIXTURES
from tests.test_native_orchestrator import native_service, search
from tests.test_round_policy import request


@pytest.mark.parametrize("mutation", [
    {"tools": ["modify_cart"]}, {"tools": ["search_otc_drugs"]}, {"templates": ["PHARMACIST"]},
    {"steps": ["skip_risk"]}, {"system_prompt": "TEST_PRIVATE_TEXT"}, {"version": "v2"},
])
def test_order_workflow_rejects_undeclared_changes(tmp_path, mutation):
    shutil.copytree(Path("app/skills/v1"), tmp_path / "v1")
    path = tmp_path / "v1/orders.json"
    data = json.loads(path.read_text(encoding="utf8"))
    path.write_text(json.dumps({**data, **mutation}), encoding="utf8")
    with pytest.raises(ValueError):
        load_workflows("v1", tmp_path)
    assert load_workflows("builtin", tmp_path).tools == CATALOG_TOOLS
    with pytest.raises(ValueError):
        load_workflows("../v1", tmp_path)


def test_restrict_and_restore_never_expand_tools(tmp_path):
    shutil.copytree(Path("app/skills/v1"), tmp_path / "v1")
    path = tmp_path / "v1/specifications.json"
    data = json.loads(path.read_text(encoding="utf8"))
    path.write_text(json.dumps({**data, "tools": []}), encoding="utf8")
    service, model = native_service(ai_routing_mode="test")
    assert not service.workflows.restrict(frozenset())
    service.workflows = load_workflows("v1", tmp_path)
    assert asyncio.run(service.run(request("商品甲有哪些规格"))).routing.code == "UNAVAILABLE"
    assert asyncio.run(service.run(request("商品甲说明书的成分"))).routing.code == "LEAFLET"
    assert asyncio.run(service.run(request("我胸痛，商品甲有哪些规格"))).decision == "HANDOFF"
    model.complete.assert_not_awaited()


@pytest.mark.parametrize("version", ["v1", "builtin"])
def test_templates_preserve_recipient_and_never_submit(version):
    service, model = native_service(ai_routing_mode="test", ai_workflow_version=version)
    for text, code in [("我想找医师", "CLINICIAN"), ("我想找平台客服", "SUPPORT"), ("查看订单详情", "ORDERS")]:
        response = asyncio.run(service.run(request(text)))
        assert response.routing.code == code
        assert not response.result.need_human_handoff
    model.complete.assert_not_awaited()


def test_tool_events_contain_no_user_or_exception_text(caplog):
    fn = AsyncMock(side_effect=[{"available": False}, RuntimeError("TEST_INTERNAL_TOKEN")])
    tool = Tool("search_otc_drugs", "TEST_PRIVATE_TEXT", SearchArgs, fn)
    registry = ToolRegistry([tool])
    args = (search("TEST_PERSON", "TEST_PRIVATE_TEXT"),)
    asyncio.run(registry.execute(args, Evidence(), allowed=CATALOG_TOOLS))
    with pytest.raises(RuntimeError):
        asyncio.run(registry.execute(args, Evidence(), allowed=CATALOG_TOOLS))
    assert "result=UNAVAILABLE" in caplog.text and "result=ERROR" in caplog.text
    assert "TEST_" not in caplog.text


def test_rebuild_each_release_and_keep_negative_cases():
    data = json.loads((FIXTURES / "faq_catalog.v1.json").read_bytes())
    index = FaqIndex(data)
    for key, title, excerpt, _ in data["docs"]:
        assert index.vector(title+" "+excerpt)[0] == key
    data["docs"][0][3] = ""
    with pytest.raises(ValueError):
        FaqIndex(data)
    for row in report(1)["results"].values():
        assert row["correct"] + row["unsupported"] + row["refused"] == row["n"] == 35
        assert row["answerable"] == 25
        assert row["correct_refusals"] + row["false_refusals"] == row["refused"]
        assert row["recall@1"] <= row["recall@3"]
