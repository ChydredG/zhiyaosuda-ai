"""本机对照报告。只输出聚合指标、版本指纹和合成问题行号。"""
import asyncio
from collections import Counter
import hashlib
import json
import os
from pathlib import Path
import subprocess

from tests.faq_benchmark import FaqIndex, FIXTURES, report
from tests.route_replay import compare


def gate(name):
    index = FaqIndex(json.loads((FIXTURES / "faq_catalog.v1.json").read_bytes()))
    data = json.loads((FIXTURES / name).read_bytes())
    cases = [(q, label) for label, questions in data["questions"].items() for q in questions]
    rows = [{"code": next(iter(index.structured(q)), "NONE"), "text": q} for q, _ in cases]
    result = subprocess.run(["java", "-Dfile.encoding=UTF-8", "-cp", os.environ["AI_REPLAY_CLASSPATH"],
                             "com.medicine.cloud.aichat.service.FaqGateReplay"],
                            input=json.dumps(rows).encode(), capture_output=True, timeout=30, check=True)
    accepted = json.loads(result.stdout.strip().splitlines()[-1])
    assert len(cases) == len(accepted)
    return {
        "dataset": data["version"], "questions": len(cases),
        "answerable": sum(gold != "NONE" for _, gold in cases),
        "accepted": sum(a != "NONE" for a in accepted),
        "wrong": [i for i, ((_, gold), a) in enumerate(zip(cases, accepted), 1) if a not in ("NONE", gold)],
        "missed": [i for i, ((_, gold), a) in enumerate(zip(cases, accepted), 1) if a == "NONE" and a != gold],
    }


async def run():
    data = report()
    rows = await compare()
    counts = Counter(row["response"]["decision"] for row in rows)
    data["workflow"] = "v1"
    data["workflow_sha256"] = hashlib.sha256(b"".join(
        f.read_bytes().replace(b"\r\n", b"\n") for f in sorted(Path("app/skills/v1").glob("*.json")))).hexdigest()
    data["routing_replay"] = {
        "requests": len(rows), "decisions": dict(counts), "ask_rate": round(counts["ASK"]/len(rows), 4),
        "model_calls": sum(r["calls"] for r in rows),
        "routes": dict(Counter(r["response"].get("routing", {}).get("code", r["response"]["decision"])
                               for r in rows)),
    }
    data["java_navigation_gate_after_review"] = gate("faq_holdout.v1.json")
    data["java_navigation_gate_audit"] = gate("faq_audit.v1.json")
    print(json.dumps(data, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    asyncio.run(run())
