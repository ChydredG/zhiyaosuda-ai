# Docker Compose 本地开发 FAQ

> 适用目录：`medicine-platform/medicine-cloud`  
> 更新日期：2026-10-22

## 1. Docker Compose 是什么？

Docker Compose 使用一个 YAML 文件统一管理多个容器、端口、网络和数据卷。本项目的
`deploy/docker-compose.yml` 只启动 MySQL、Redis、RabbitMQ、Nacos；Java 网关和业务微服务
仍由 `scripts/start-services.ps1` 在本机启动。

## 2. `${MEDICINE_MYSQL_PORT:-3307}` 是什么？

这是 Compose 环境变量替换语法：变量存在且非空时使用变量值，否则使用默认值 `3307`。

```yaml
ports:
  - "${MEDICINE_MYSQL_PORT:-3307}:3306"
```

默认表示“宿主机 `3307` 端口转发到容器 `3306` 端口”。端口映射加双引号，是为了让 YAML
明确将 `3307:3306` 当作字符串，避免冒号和数字产生解析歧义。

## 3. Compose 读取哪个 `.env`？

当前脚本明确读取 `medicine-cloud/.env`：

```powershell
docker compose --env-file .env -f deploy\docker-compose.yml up -d
```

首次使用先执行：

```powershell
Copy-Item .env.example .env
```

也可以用 `--env-file .env.test` 指定其他文件。`.env.example` 只是模板，不会自动被读取。

## 4. `$cloudRoot`、`$environmentFile` 是环境变量吗？

不是，它们只是 PowerShell 脚本普通变量：

```powershell
$cloudRoot = Split-Path -Parent $PSScriptRoot
$environmentFile = Join-Path $cloudRoot '.env'
```

`$cloudRoot` 保存 `medicine-cloud` 根目录，`$environmentFile` 保存 `.env` 路径。PowerShell
环境变量写作 `$env:MEDICINE_MYSQL_PORT`，或通过
`[Environment]::SetEnvironmentVariable(..., 'Process')` 设置。

## 5. `MYSQL_ROOT_PASSWORD` 配置是什么意思？

```yaml
MYSQL_ROOT_PASSWORD: "${MEDICINE_MYSQL_PASSWORD:-medicine_dev_password}"
```

`MYSQL_ROOT_PASSWORD` 是 MySQL 官方镜像识别的容器环境变量；外部未配置
`MEDICINE_MYSQL_PASSWORD` 时，使用本地开发默认密码 `medicine_dev_password`。双引号可以加，
而且推荐加，它不会成为密码内容。默认密码只适合本地开发。

## 6. 为什么没有指定 MySQL 用户名？

MySQL 已内置 `root` 用户，镜像初始化时只需要设置 root 密码。Java 服务通过 `.env` 中的：

```text
MEDICINE_MYSQL_USERNAME=root
MEDICINE_MYSQL_PASSWORD=medicine_dev_password
```

连接数据库。生产环境应为每个微服务创建独立数据库用户并只授予所属数据库权限。

## 7. `/var/lib/mysql` 是什么？

它是容器内部的 Linux 路径：

```yaml
medicine-cloud-mysql-data:/var/lib/mysql
```

冒号左边是 Docker 管理的命名数据卷，右边是容器内 MySQL 数据目录。Windows Docker Desktop
通常把命名卷保存在其 Linux 虚拟磁盘中，而不是项目目录。可通过以下命令查看：

```powershell
docker volume ls
docker volume inspect deploy_medicine-cloud-mysql-data
```

## 8. 删除容器后数据为什么还在？

容器和命名数据卷生命周期相互独立。新容器挂载同一个卷后，会直接使用卷中的原数据，不是
把数据复制进容器。不要让两个 MySQL 实例同时读写同一个数据卷。

```powershell
# 删除容器和网络，保留数据卷
docker compose --env-file .env -f deploy\docker-compose.yml down

# 连数据卷一起删除，会清空数据库
docker compose --env-file .env -f deploy\docker-compose.yml down -v
```

MySQL 初始化 SQL 和 `MYSQL_ROOT_PASSWORD` 通常只在空数据卷第一次初始化时生效。

## 9. Nacos 为什么映射三个端口？

```text
8848：HTTP API、Nacos 2.x 控制台和部分客户端请求
9848：客户端到 Nacos 服务端的 gRPC 通信，8848 + 1000
9849：Nacos 服务端节点之间的 gRPC 通信，8848 + 1001
```

Java 客户端只配置 `127.0.0.1:8848`，会自动计算并连接 `9848`。当前是 standalone 模式，
`9849` 通常不是客户端注册所必需，但配置中为完整性和未来集群化保留。

## 10. 常用启停与配置命令

```powershell
# 启动或应用修改后的配置
docker compose --env-file .env -f deploy\docker-compose.yml up -d

# 临时停止，保留容器
docker compose --env-file .env -f deploy\docker-compose.yml stop

# 恢复被 stop 的容器
docker compose --env-file .env -f deploy\docker-compose.yml start

# 删除容器和网络，保留数据卷
docker compose --env-file .env -f deploy\docker-compose.yml down

# 查看状态和日志
docker compose --env-file .env -f deploy\docker-compose.yml ps
docker compose --env-file .env -f deploy\docker-compose.yml logs -f

# 查看变量替换后的最终配置
docker compose --env-file .env -f deploy\docker-compose.yml config
```

修改 `.env` 或 `docker-compose.yml` 后应执行 `up -d` 应用配置；`restart` 只重启已有容器，
不会应用容器定义变化。Java 微服务需要单独使用 `scripts/stop-services.ps1` 和
`scripts/start-services.ps1` 停止、启动。
