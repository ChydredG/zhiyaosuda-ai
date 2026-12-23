"""流式结构化输出辅助工具。"""

import re
from typing import Optional


class JsonStringFieldExtractor:
    """从持续追加的 JSON 文本中增量提取一个字符串字段。

    仅供原有独立解析测试使用。公开 SSE 不得以增量形式显示模型草稿。
    """

    def __init__(self, field_name: str):
        self._field_pattern = re.compile(
            r'"' + re.escape(field_name) + r'"\s*:\s*"'
        )
        self._buffer = ""
        self._cursor = 0
        self._started = False
        self._finished = False
        self._escaped = False
        self._unicode_digits: Optional[str] = None
        self._pending_high_surrogate: Optional[int] = None

    @property
    def finished(self) -> bool:
        return self._finished

    def feed(self, fragment: str) -> str:
        if self._finished or not fragment:
            return ""

        self._buffer += fragment
        if not self._started:
            match = self._field_pattern.search(self._buffer)
            if match is None:
                return ""
            self._started = True
            self._cursor = match.end()

        output: list[str] = []
        while self._cursor < len(self._buffer) and not self._finished:
            character = self._buffer[self._cursor]
            self._cursor += 1

            if self._unicode_digits is not None:
                self._unicode_digits += character
                if len(self._unicode_digits) == 4:
                    self._append_codepoint(int(self._unicode_digits, 16), output)
                    self._unicode_digits = None
                    self._escaped = False
                continue

            if self._escaped:
                if character == "u":
                    self._unicode_digits = ""
                    continue
                escape_values = {
                    '"': '"',
                    "\\": "\\",
                    "/": "/",
                    "b": "\b",
                    "f": "\f",
                    "n": "\n",
                    "r": "\r",
                    "t": "\t",
                }
                output.append(escape_values.get(character, character))
                self._escaped = False
                continue

            if character == "\\":
                self._escaped = True
            elif character == '"':
                self._finished = True
                if self._pending_high_surrogate is not None:
                    output.append("\ufffd")
                    self._pending_high_surrogate = None
            else:
                output.append(character)

        return "".join(output)

    def _append_codepoint(self, codepoint: int, output: list[str]) -> None:
        if self._pending_high_surrogate is not None:
            if 0xDC00 <= codepoint <= 0xDFFF:
                high = self._pending_high_surrogate
                combined = 0x10000 + ((high - 0xD800) << 10) + (codepoint - 0xDC00)
                output.append(chr(combined))
                self._pending_high_surrogate = None
                return
            output.append("\ufffd")
            self._pending_high_surrogate = None

        if 0xD800 <= codepoint <= 0xDBFF:
            self._pending_high_surrogate = codepoint
        elif 0xDC00 <= codepoint <= 0xDFFF:
            output.append("\ufffd")
        else:
            output.append(chr(codepoint))
