# -*- coding: utf-8 -*-
"""
seed_drug_images.py
===================
为 S002 扩展 OTC 目录（SEED-OTC-014 ~ 027）下载包装主图并写入 drug_image 表。

设计说明
--------
1. 图片来源：2026-09 通过公开药品展示页检索到的包装图（经 doubaocdn 代理缓存），
   仅用于本演示项目；版权归各权利人所有，链接为来源页缓存地址。
2. 图片经 Pillow 校验为可解码图片，统一转为 JPEG（最长边 <= 800px，质量 85），
   远低于后端 5MB 上传上限，以 LONGBLOB 存入 drug_image.image_data。
3. 幂等：某 SPU 已存在 image_type='MAIN' 的图片时自动跳过，可重复执行。
4. 数据库连接默认 127.0.0.1:3306 root/root zysd，可用环境变量
   MEDICINE_MYSQL_HOST/PORT/DATABASE/USERNAME/PASSWORD 覆盖（与后端配置一致）。

依赖：pymysql、Pillow、requests（medicine conda 环境已安装）。
"""

import io
import os
import sys
import requests
import pymysql
from PIL import Image

DB_CONFIG = {
    "host": os.environ.get("MEDICINE_MYSQL_HOST", "127.0.0.1"),
    "port": int(os.environ.get("MEDICINE_MYSQL_PORT", "3306")),
    "user": os.environ.get("MEDICINE_MYSQL_USERNAME", "root"),
    "password": os.environ.get("MEDICINE_MYSQL_PASSWORD", "root"),
    "database": os.environ.get("MEDICINE_MYSQL_DATABASE", "zysd"),
    "charset": "utf8mb4",
}

HEADERS = {
    "User-Agent": (
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
        "(KHTML, like Gecko) Chrome/124.0 Safari/537.36"
    ),
    "Referer": "https://www.baidu.com/",
}

# spu_code -> (文件名, [候选图片 URL，按优先级])
PRODUCTS = {
    "SEED-OTC-014": ("seed-otc-014-lianhuaqingwen-main.jpg", [
        "https://aka.doubaocdn.com/s/HfpbaV8cVG",
        "https://aka.doubaocdn.com/s/M0HwPLCnUu",
    ]),
    "SEED-OTC-015": ("seed-otc-015-banlangen-main.jpg", [
        "https://aka.doubaocdn.com/s/MlWbrPZem3",
        "https://aka.doubaocdn.com/s/UYfm2woVhr",
    ]),
    "SEED-OTC-016": ("seed-otc-016-gankang-main.jpg", [
        "https://aka.doubaocdn.com/s/Vn22pYXvC1",
        "https://aka.doubaocdn.com/s/49rJDItxWq",
    ]),
    "SEED-OTC-017": ("seed-otc-017-jizhitangjiang-main.jpg", [
        "https://aka.doubaocdn.com/s/kvTfcl3Ytu",
        "https://aka.doubaocdn.com/s/Vj6Umq3YFe",
    ]),
    "SEED-OTC-018": ("seed-otc-018-meilin-main.jpg", [
        "https://aka.doubaocdn.com/s/aMEtc1NBD4",
        "https://aka.doubaocdn.com/s/PWeuLyl18E",
    ]),
    "SEED-OTC-019": ("seed-otc-019-smecta-main.jpg", [
        "https://aka.doubaocdn.com/s/G35Bw9gRWS",
        "https://aka.doubaocdn.com/s/B0eyJhSluD",
    ]),
    "SEED-OTC-020": ("seed-otc-020-huoxiang-main.jpg", [
        "https://aka.doubaocdn.com/s/t4u17c78Yi",
        "https://aka.doubaocdn.com/s/cU82hn71Lk",
    ]),
    "SEED-OTC-021": ("seed-otc-021-talcid-main.jpg", [
        "https://aka.doubaocdn.com/s/QrpFEU7hNA",
        "https://aka.doubaocdn.com/s/Fv35mIvUfV",
    ]),
    "SEED-OTC-022": ("seed-otc-022-motilium-main.jpg", [
        "https://aka.doubaocdn.com/s/pJYIUs8IKk",
        "https://aka.doubaocdn.com/s/fmCiUZT8SB",
    ]),
    "SEED-OTC-023": ("seed-otc-023-bactroban-main.jpg", [
        "https://aka.doubaocdn.com/s/rNYjCGnR7C",
        "https://aka.doubaocdn.com/s/HhK6fT8uVm",
    ]),
    "SEED-OTC-024": ("seed-otc-024-zhuoer-main.jpg", [
        "https://aka.doubaocdn.com/s/jt5N7wuXw7",
        "https://aka.doubaocdn.com/s/DBgcPA4niG",
    ]),
    "SEED-OTC-025": ("seed-otc-025-hongmeisu-main.jpg", [
        "https://aka.doubaocdn.com/s/jhx1wkfD3C",
    ]),
    "SEED-OTC-026": ("seed-otc-026-weishengsu-c-main.jpg", [
        "https://aka.doubaocdn.com/s/fagOaifDg5",
        "https://aka.doubaocdn.com/s/r84MbQTdiE",
    ]),
    "SEED-OTC-027": ("seed-otc-027-putaotangsuanxin-main.jpg", [
        "https://aka.doubaocdn.com/s/ASV72FdpS7",
        "https://aka.doubaocdn.com/s/Q1UCdARF6V",
    ]),
}


def fetch_and_normalize(urls):
    """按候选顺序下载图片，校验并标准化为 JPEG 字节，返回 (blob, mime)。"""
    last_err = None
    for url in urls:
        try:
            resp = requests.get(url, headers=HEADERS, timeout=25)
            resp.raise_for_status()
            raw = resp.content
            img = Image.open(io.BytesIO(raw))
            img.load()  # 强制解码，损坏文件会在此抛异常
            if img.mode in ("RGBA", "LA", "P"):
                img = img.convert("RGBA").convert("RGB")
            elif img.mode != "RGB":
                img = img.convert("RGB")
            img.thumbnail((800, 800), Image.LANCZOS)
            buf = io.BytesIO()
            img.save(buf, format="JPEG", quality=85, optimize=True)
            blob = buf.getvalue()
            if len(blob) == 0 or len(blob) > 5 * 1024 * 1024:
                raise ValueError(f"图片大小异常: {len(blob)} bytes")
            print(f"    下载成功 {url} -> {img.size[0]}x{img.size[1]}, {len(blob)//1024}KB")
            return blob, "image/jpeg"
        except Exception as exc:  # noqa: BLE001
            last_err = exc
            print(f"    候选失败 {url}: {exc}")
    raise RuntimeError(f"所有候选 URL 均失败: {last_err}")


def main():
    conn = pymysql.connect(**DB_CONFIG)
    inserted, skipped, failed = 0, 0, []
    try:
        with conn.cursor() as cur:
            for spu_code, (original_name, urls) in PRODUCTS.items():
                cur.execute("SELECT id FROM drug_spu WHERE spu_code=%s AND deleted=0", (spu_code,))
                row = cur.fetchone()
                if not row:
                    print(f"[跳过] {spu_code} 不存在")
                    failed.append((spu_code, "SPU 不存在"))
                    continue
                spu_id = row[0]
                cur.execute(
                    "SELECT id FROM drug_image WHERE spu_id=%s AND image_type='MAIN' LIMIT 1",
                    (spu_id,),
                )
                if cur.fetchone():
                    print(f"[跳过] {spu_code} 已有 MAIN 图")
                    skipped += 1
                    continue
                try:
                    blob, mime = fetch_and_normalize(urls)
                except Exception as exc:  # noqa: BLE001
                    print(f"[失败] {spu_code}: {exc}")
                    failed.append((spu_code, str(exc)))
                    continue
                cur.execute(
                    """INSERT INTO drug_image
                       (spu_id, sku_id, image_data, content_type, original_name,
                        file_size, image_type, sort)
                       VALUES (%s, NULL, %s, %s, %s, %s, 'MAIN', 0)""",
                    (spu_id, blob, mime, original_name, len(blob)),
                )
                inserted += 1
                print(f"[入库] {spu_code} (spu_id={spu_id}) {original_name}")
        conn.commit()
    finally:
        conn.close()

    print("\n========== 汇总 ==========")
    print(f"新增 {inserted} 张，跳过(已有主图) {skipped} 张，失败 {len(failed)} 个")
    for code, reason in failed:
        print(f"  失败 {code}: {reason}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
