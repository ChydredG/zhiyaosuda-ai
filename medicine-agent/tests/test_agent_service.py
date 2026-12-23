"""Agent 最终输出解析测试，不调用真实模型。"""

import json

from app.agent.orchestrator import parse_reply
from app.services.streaming import JsonStringFieldExtractor


def valid_reply() -> dict:
    return {
        "intent": "SPECIFICATION_COMPARE",
        "riskLevel": "SELF_CARE",
        "answer": "当前有一个在售规格。",
        "conversationTitle": "药品规格咨询",
        "missingQuestions": [],
        "recommendations": [
            {
                "spuId": 12,
                "skuId": 4,
                "reason": "用户正在查询该规格",
                "warnings": [],
            }
        ],
        "needHumanHandoff": False,
        "disclaimer": "测试免责声明",
        "promptVersion": "test-v1",
    }


def test_parse_reply_accepts_structured_dictionary():
    reply = parse_reply(valid_reply())

    assert reply.intent == "SPECIFICATION_COMPARE"
    assert reply.conversation_title == "药品规格咨询"
    assert reply.recommendations[0].sku_id == 4


def test_parse_reply_accepts_json_ai_message():
    content = json.dumps(valid_reply(), ensure_ascii=False)

    reply = parse_reply(content)

    assert reply.answer == "当前有一个在售规格。"
    assert reply.conversation_title == "药品规格咨询"
    assert reply.recommendations[0].spu_id == 12


def test_parse_reply_extracts_json_from_wrapped_text():
    content = (
        "I have the information needed.\n"
        + json.dumps(valid_reply(), ensure_ascii=False)
        + "\nDone."
    )

    reply = parse_reply(content)

    assert reply.intent == "SPECIFICATION_COMPARE"
    assert reply.recommendations[0].sku_id == 4


def test_streaming_extractor_reads_split_answer_and_json_escapes():
    extractor = JsonStringFieldExtractor("answer")
    fragments = [
        '{"intent":"DRUG_SEARCH","ans',
        'wer":"第一行\\n含引号：\\"安',
        '全\\"，表情：\\ud83d',
        '\\ude0a","recommendations":[]}',
    ]

    result = "".join(extractor.feed(fragment) for fragment in fragments)

    assert result == '第一行\n含引号："安全"，表情：😊'
    assert extractor.finished is True
