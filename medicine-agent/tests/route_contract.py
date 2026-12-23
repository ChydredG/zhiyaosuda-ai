"""可选跨仓回归。需先编译 Java 测试类，命令见 2.2 验收说明。"""
import asyncio
import io
import json
import logging
import os
import re
import socket
import subprocess

import uvicorn

from app.main import app
from app.services.agent_service import AgentService
from tests.conftest import make_test_settings
from tests.context_fixtures import catalog, model_step
from tests.route_replay import replay, stub_model


async def main():
    classpath = os.environ["AI_REPLAY_CLASSPATH"]
    rows = await replay()
    requests = [
        {"requestId": row["response"]["requestId"], "conversationId": 13,
         "message": row["message"], "recentMessages": [{"role": "user", "content": "TEST_PERSON TEST_PRIVATE_TEXT"}]}
        for row in rows
    ]
    settings = make_test_settings().model_copy(update={
        "ai_mode": "deepseek", "ai_internal_token": "TEST_INTERNAL_TOKEN", "ai_routing_mode": "test",
    })
    model = stub_model()
    legacy_messages = {r["message"] for r in requests}
    cancelled = asyncio.Event()

    async def complete(messages, tools):
        message = next(m["content"] for m in reversed(messages) if m["role"] == "user")
        if "TEST_CANCEL" in message:
            try:
                await asyncio.sleep(15)
            except asyncio.CancelledError:
                cancelled.set()
                raise
        if message in legacy_messages:
            return model.complete.return_value
        return await model_step(messages, tools)
    model.complete.side_effect = complete
    service = AgentService(settings, model=model)
    app.state.agent_service, app.state.settings = service, settings
    # 使用真实 FastAPI 端点，关闭读取本机配置的 lifespan。只在回环接口短时监听。
    capture = io.StringIO()
    handler = logging.StreamHandler(capture)
    logger = logging.getLogger("uvicorn")
    logger.addHandler(handler)
    logger.setLevel(logging.INFO)
    config = uvicorn.Config(app, lifespan="off", log_config=None, access_log=False)
    server = uvicorn.Server(config)
    with socket.socket() as listener:
        listener.bind(("127.0.0.1", 0))
        port = str(listener.getsockname()[1])
        task = asyncio.create_task(server.serve(sockets=[listener]))
        try:
            while not server.started:
                if task.done():
                    raise RuntimeError("回环测试服务启动失败") from task.exception()
                await asyncio.sleep(0.02)
            with catalog() as (search, detail, sizes):
                proc = await asyncio.to_thread(
                    subprocess.run, ["java", "-Dfile.encoding=UTF-8", "-cp", classpath,
                                     "com.medicine.cloud.aichat.service.RouteContractReplay", port],
                    input=json.dumps(requests, ensure_ascii=False).encode(), capture_output=True, timeout=60,
                )
        finally:
            server.should_exit = True
            await task
            await service.close()
            logger.removeHandler(handler)
    java = (proc.stdout + proc.stderr).decode("utf-8", errors="replace")
    python = capture.getvalue()
    for marker in ("TEST_PERSON", "TEST_PRIVATE_TEXT", "TEST_INTERNAL_TOKEN", "sourceRound", "stateUpdate",
                   "TEST_CANCEL", "executionId", "deferredTasks"):
        assert marker not in java and marker not in python, "日志出现虚构敏感标记"
    if proc.returncode != 0:
        raise RuntimeError(java[-1800:])
    traces = re.compile(r"agent_round trace=([a-f0-9]{32})")
    sent, received = traces.findall(java), traces.findall(python)
    assert cancelled.is_set() and not service.executions._active
    assert len(sent) == len(set(sent)) == (len(requests) + 4 + 4 + 2) * 2 + 4 + 2 and sent == received
    assert search.await_count == detail.await_count == sizes.await_count == 8
    assert [c.args[0] for c in detail.await_args_list] == [11, 11, 11, 22] * 2
    print(next(line for line in java.splitlines() if line.startswith("REPLAY_OK")))
    print("matched traces", len(sent), "sensitive marker matches 0")


if __name__ == "__main__":
    asyncio.run(main())
