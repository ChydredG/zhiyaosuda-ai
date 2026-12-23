"""手动联调入口。仅显式执行时运行，使用当前 AI_MODE 的完整策略。"""

import argparse
import asyncio

from app.core.config import get_settings
from app.models.chat import AgentRunRequest
from app.services.agent_service import AgentService


async def main(message: str) -> None:
    service = AgentService(get_settings())
    try:
        request = AgentRunRequest(request_id="manual-check", conversation_id=1, message=message)
        response = await service.run(request)
        # 此处不经过 Java 最终复核，仅报告决策和计数。
        print(response.mode, response.decision, len(response.result.recommendations))
    finally:
        await service.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="真实模式会实际调用模型和工具。")
    parser.add_argument("message", help="仅使用虚构测试数据")
    asyncio.run(main(parser.parse_args().message))
