"""Java 为每次租约生成随机执行号。仅在当前 ASGI 进程内协调取消。"""
import asyncio
from collections import OrderedDict
import time

from app.core.llm_client import AgentRunError


class ExecutionRegistry:
    def __init__(self):
        self._active: dict[str, asyncio.Task] = {}
        self._stopped: OrderedDict[str, float] = OrderedDict()

    def _expire(self):
        now = time.monotonic()
        while self._stopped and next(iter(self._stopped.values())) <= now:
            self._stopped.popitem(last=False)

    async def run(self, key, operation):
        if not key:
            return await operation()
        self._expire()
        if key in self._stopped or key in self._active:
            raise AgentRunError("EXECUTION_REJECTED")
        task = asyncio.create_task(operation())
        self._active[key] = task
        try:
            result = await task
            if key in self._stopped:
                raise AgentRunError("EXECUTION_CANCELLED")
            return result
        except asyncio.CancelledError:
            if key in self._stopped:
                raise AgentRunError("EXECUTION_CANCELLED") from None
            raise
        finally:
            self._active.pop(key, None)

    async def stop(self, key: str):
        # 取消可能比 runs 更早到达。保留超过一次 Java 租约的短期标记。
        self._expire()
        if key not in self._stopped:
            self._stopped[key] = time.monotonic() + 420
            if len(self._stopped) > 8192:
                self._stopped.popitem(last=False)
            if key in self._active:
                self._active[key].cancel()
        task = self._active.get(key)
        if task is not None:
            await asyncio.gather(task, return_exceptions=True)
        return {"stopped": task is not None}
