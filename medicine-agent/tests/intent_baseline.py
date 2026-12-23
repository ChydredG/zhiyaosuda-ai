"""仅供离线评测。python -m tests.intent_baseline 可重新生成 Markdown 对照表。"""
import argparse
from collections import Counter
import json
from pathlib import Path

from app.agent.intent import Target
from app.agent.intent_rules import RULE_VERSION
from app.agent.routing import OrderAccess, RoutingContext, route_request
from app.models.chat import AgentRunRequest


SNAPSHOT = Path(__file__).parent / "fixtures" / "intent_routes.draft-1.json"
DATA = json.loads(SNAPSHOT.read_text(encoding="utf-8"))
RISK = {"R39", "R40"}
MULTI_TURN = {"R35", "R36", "R37", "R38", "R41", "R44"}
MULTI_TASK = {"R24", "R33", "R43", "R46"}
PENDING = MULTI_TURN | MULTI_TASK
SINGLE = [c for c in DATA["cases"] if c["id"] not in RISK | PENDING]
BLOCKED = [c for c in DATA["cases"] if c["id"] in RISK]

# 显式模拟讨论稿假定的服务端状态。没有解析自然语言备注，也不从预期动作推导权限。
CHANNELS = frozenset({Target.SUPPORT, Target.PHARMACIST, Target.CLINICIAN})
CONDITIONS = {
    "R04": dict(confirmed_products=0),
    "R15": dict(order_access=OrderAccess.VERIFIED, order_data_available=True),
    "R19": dict(order_access=OrderAccess.UNSELECTED),
    "R22": dict(order_access=OrderAccess.VERIFIED, order_data_available=True),
}


def context_for(case_id: str, policy_override: str | None = None) -> RoutingContext:
    if policy_override not in (None, "EMERGENCY"):
        raise ValueError("未知测试桩")
    defaults = dict(confirmed_products=1, catalog_available=True, leaflet_available=True,
                    available_targets=CHANNELS, blocked=policy_override == "EMERGENCY")
    return RoutingContext(**(defaults | CONDITIONS.get(case_id, {})))


def predict(message: str, context: RoutingContext) -> dict:
    request = AgentRunRequest(request_id="offline", conversation_id=1, message=message)
    result, route = route_request(request, context)
    return {
        "primary": result.primary.value if result and result.primary else None,
        "secondary": [intent.value for intent in result.secondary] if result else [],
        "requestedTarget": result.requested_target.value if result else None,
        "action": route.action.value,
        "target": route.target.value,
        "reason": route.reason.value if route.reason else None,
    }


def _confusion(rows, coarse):
    def label(code):
        if not code:
            return "弃判"
        return code.split(".")[0] if coarse else code

    pairs = Counter((label(c["expect"]["primary"]), label(p["primary"])) for c, p in rows)
    labels = sorted({gold for gold, _ in pairs})
    scores = []
    table = ["| 标注 | 预测及次数 |", "| --- | --- |"]
    for gold in labels:
        counts = {pred: n for (actual, pred), n in pairs.items() if actual == gold}
        total_predicted = sum(n for (_, pred), n in pairs.items() if pred == gold)
        scores.append(2 * counts.get(gold, 0) / (sum(counts.values()) + total_predicted))
        summary = "、".join(f"{k} × {n}" for k, n in sorted(counts.items()))
        table.append(f"| {gold} | {summary} |")
    correct = sum(n for (gold, pred), n in pairs.items() if gold == pred)
    return [f"命中 {correct}/{len(rows)}，按有标注的 {len(labels)} 类计算宏平均 F1 为 "
            f"{sum(scores)/len(scores):.4f}。", "", *table]


def report() -> str:
    rows = [(case, predict(case["message"], context_for(case["id"]))) for case in SINGLE]
    lines = [
        "# 2.1 单任务开发样例对照表", "",
        f"规则 `{RULE_VERSION}`，样例 `{DATA['version']}`。运行 `python -B -m tests.intent_baseline` 复现。",
        "仅统计单任务样例。错例与弃判均留在分母内。人工编写的开发样例不能估计真实准确率或临床安全性。",
        "", "## 统计", "", "| 项目 | 错误数 / 总数 | 错例编号 |", "| --- | ---: | --- |",
    ]
    fields = {"primary": "主意图", "secondary": "次意图", "requestedTarget": "指定角色",
              "action": "核验后动作", "target": "实际引导目标"}
    for key, name in fields.items():
        errors = [c["id"] for c, p in rows if c["expect"][key] != p[key]]
        lines.append(f"| {name} | {len(errors)}/{len(rows)} | {'、'.join(errors) or '无'} |")
    missed = [c["id"] for c, p in rows if not p["primary"]]
    exact = sum(all(c["expect"][k] == p[k] for k in fields) for c, p in rows)
    missed_summary = f"未命中或弃判 {'、'.join(missed)}。" if missed else "无未命中或弃判。"
    lines.extend(["", f"五字段完全匹配 {exact}/{len(rows)}。{missed_summary}",
                  "", "## 串联实际预测", "",
                  "| 编号 | 主意图 | 次意图 | 指定角色 | 核验后动作 | 目标 | 原因 |",
                  "| --- | --- | --- | --- | --- | --- | --- |"])
    for case, p in rows:
        lines.append(f"| {case['id']} | {p['primary'] or '弃判'} | {', '.join(p['secondary']) or '—'} "
                     f"| {p['requestedTarget'] or '—'} | {p['action']} | {p['target']} | {p['reason'] or '—'} |")
    for coarse, title in [(True, "一级"), (False, "二级")]:
        lines.extend(["", f"## {title}混淆表（仅列非零项）", "", *_confusion(rows, coarse)])
    lines.extend(["", "## 独立拦截与后续范围", "",
                  "下列样例使用现有预检，命中后跳过分类器。测试另行核对文本标签与预置拦截。", ""])
    for case in BLOCKED:
        p = predict(case["message"], context_for(case["id"]))
        lines.append(f"- {case['id']} 的动作是 {p['action']}，目标为 {p['target']}。")
    lines.extend(["", f"2.3 待验收 {'、'.join(sorted(MULTI_TURN))}。",
                  f"2.4 待验收 {'、'.join(sorted(MULTI_TASK))}。", ""])
    return "\n".join(lines)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path, help="保存 UTF-8 Markdown 到指定文件")
    args = parser.parse_args()
    if args.output:
        args.output.write_text(report(), encoding="utf-8", newline="\n")
    else:
        print(report())
