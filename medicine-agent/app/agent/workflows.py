"""受限的版本化流程。文件没有提示词、脚本、地址或风险规则的执行能力。"""
from dataclasses import dataclass
import json
from pathlib import Path

from app.agent.routing import CATALOG_TOOLS
from app.models.chat import RoutingHint

_ROOT = Path(__file__).resolve().parents[1] / "skills"
_STEPS = {
    "specifications": ["search", "verify_detail_and_skus", "review"],
    "orders": ["select_owned_order_in_java", "show_status_or_detail"],
    "contact": ["preserve_recipient", "explain_entry", "wait_for_confirmation"],
}
_TEMPLATES = {
    "specifications": {"ASK_CHOICE", "ASK_PRODUCT", "ASK_SPEC"},
    "orders": {"ASK_ORDER", "ASK_REFUND", "ORDERS", "CART", "COVERAGE"},
    "contact": {"ASK_ROLE", "SUPPORT", "PHARMACIST", "CLINICIAN"},
}
_SCOPED = set.union(*_TEMPLATES.values())


@dataclass(frozen=True)
class Workflows:
    version: str
    tools: frozenset[str]
    templates: frozenset[str]

    def restrict(self, allowed: frozenset[str]) -> frozenset[str]:
        return self.tools & allowed

    def template(self, hint: RoutingHint) -> RoutingHint:
        if hint.code in _SCOPED and hint.code not in self.templates:
            return RoutingHint(code="UNAVAILABLE")
        return hint


def load_workflows(version: str, root: Path = _ROOT) -> Workflows:
    """只允许减少已授权工具或模板。未知步骤、跨领域模板及越权配置拒绝加载。"""
    if version == "builtin":
        return Workflows(version, CATALOG_TOOLS, frozenset(_SCOPED))
    if version != "v1":
        raise ValueError("unknown workflow version")
    tools, templates = set(), set()
    for name, steps in _STEPS.items():
        rule = json.loads((root / version / f"{name}.json").read_text(encoding="utf-8"))
        if (not isinstance(rule, dict) or set(rule) != {"flow", "version", "steps", "tools", "templates"}
                or rule["version"] != version or rule["flow"] != name or rule["steps"] != steps):
            raise ValueError("invalid workflow schema")
        for key, limit, collected in (
            ("tools", CATALOG_TOOLS if name == "specifications" else set(), tools),
            ("templates", _TEMPLATES[name], templates),
        ):
            values = rule[key]
            if not isinstance(values, list) or not all(isinstance(v, str) and v in limit for v in values):
                raise ValueError("workflow outside authorization")
            collected.update(values)
    return Workflows(version, frozenset(tools), frozenset(templates))
