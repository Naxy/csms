# CSMS 订单客服管理系统

基于 Spring Boot 3 + AgentScope Java 2.0（ReAct Agent）+ Vue 3 + Element Plus 构建的 AI 智能客服系统。

## 功能概览

| 模块 | 功能 |
|------|------|
| 订单管理 | 增删改查、状态筛选、状态流转（待支付→已支付→已发货→已完成/退款中→已退款） |
| AI 智能客服 | 基于 AgentScope Java ReAct Agent，支持查订单、查物流、申请退款、创建工单 |
| 工单系统 | 创建、分配客服、处理、关闭，含类型与优先级 |
| 人工接管 | 客服后台接管会话，AI 停止自动回复；可释放回 AI |
| 聊天记录 | 会话与消息持久化 PostgreSQL，后台可查历史 |
| 实时通信 | WebSocket（`/ws/chat`）双向推送 |

## 技术栈

- **后端**：Java 17+、Spring Boot 3.3.6、MyBatis-Plus 3.5.7、PostgreSQL 16
- **AI Agent**：AgentScope Java 2.0.5（`agentscope-core` + `agentscope-spring-boot-starter` + `agentscope-extensions-model-openai`）
- **前端**：Vue 3.5、Element Plus 2.x、Vite 5、Pinia、Vue Router 4
- **部署**：Docker + Docker Compose（postgres / backend / frontend 三容器）

---

## 环境要求

| 工具 | 版本要求 |
|------|---------|
| Docker | 20.10+（含 Docker Compose v2） |
| （可选，仅本地联调）JDK | 17 或更高 |
| （可选，仅本地联调）Maven | 3.6+ |
| （可选，仅本地联调）Node.js | 18+ |

---

## 一、快速启动（Docker + PostgreSQL）

```bash
# 1. 复制环境变量模板并按实际情况修改
cp .env.example .env

# 2. 一键构建并启动（postgres + backend + frontend）
docker compose up -d --build

# 3. 查看状态 / 日志
docker compose ps
docker compose logs -f backend
```

启动后：

| 入口 | 地址 | 说明 |
|------|------|------|
| 前端页面 | http://localhost:5173 | nginx 托管，API/WS 反向代理到后端 |
| 后端 API | http://localhost:8080/api/... | Spring Boot |
| PostgreSQL | localhost:5432 | 账号/密码见 `.env` |
| H2 控制台 | 仅 dev profile 可用 | 见「三、离线联调」 |

停止与清理：

```bash
docker compose down          # 停止容器，保留数据库卷
docker compose down -v       # 连同数据库卷一起删除（数据清空）
```

数据库表由后端启动时通过 `schema-postgres.sql` + `data-postgres.sql` 自动创建并灌入示例数据；脚本是幂等的（建表 `IF NOT EXISTS`、插入 `ON CONFLICT DO NOTHING`），重启容器不会重复插入。

---

## 二、环境变量配置（.env）

所有可变配置集中在项目根目录 `.env`，Compose 会自动读取并注入容器。模板见 `.env.example`。

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `AI_BASE_URL` | `https://api.openai.com` | OpenAI 兼容接口地址 |
| `AI_API_KEY` | `sk-placeholder` | 大模型 API Key |
| `AI_MODEL` | `gpt-4o-mini` | 模型名 |
| `AI_MOCK` | `true` | `true`=本地模拟模型（零 Key 联调），`false`=调用真实大模型 |
| `DB_NAME` | `csms` | 数据库名 |
| `DB_USER` | `csms` | 数据库账号 |
| `DB_PASSWORD` | `csms123` | 数据库密码 |
| `DB_PORT_HOST` | `5432` | 宿主机映射的 PostgreSQL 端口 |
| `BACKEND_PORT` | `8080` | 宿主机映射的后端端口 |
| `FRONTEND_PORT` | `5173` | 宿主机映射的前端端口 |
| `CSMS_DB_TYPE` | `POSTGRE_SQL` | MyBatis-Plus 分页方言 |

**支持的兼容接口示例：**

| 服务 | `AI_BASE_URL` |
|------|---------------|
| OpenAI | `https://api.openai.com` |
| DeepSeek | `https://api.deepseek.com` |
| 阿里云 DashScope | `https://dashscope.aliyuncs.com/compatible-mode/v1` |
| 本地 Ollama | `http://host.docker.internal:11434/v1` |

> 想用真实大模型：在 `.env` 里设 `AI_MOCK=false` 并填好 `AI_BASE_URL` / `AI_API_KEY` / `AI_MODEL`，然后 `docker compose up -d --build` 重建后端容器。

---

## 三、离线联调（H2 + 模拟模型，不依赖 Docker）

不装 Docker、不连 PostgreSQL、不调用真实大模型，也能把后端全链路跑起来。仅当 `--spring.profiles.active=dev` 时生效。

```bash
cd backend
mvn -q -DskipTests package
java -jar target/csms-backend-1.0.0.jar --spring.profiles.active=dev
```

- **数据库**：H2 内存库，启动时自动执行 `schema-h2.sql` 与 `data-h2.sql`（5 条订单、2 条工单、1 条示例会话），分页方言自动切为 MYSQL。
- **模拟模型**：dev profile 固定 `csms.ai.mock=true`，注册本地 `MockChatModel`，不受 `.env` 中 `AI_MOCK` 影响。
- **H2 控制台**：<http://localhost:8080/h2-console>，JDBC URL 填 `jdbc:h2:mem:csms;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;NON_KEYWORDS=VALUE`，user 为 `sa`，密码留空。
- **HTTP 聊天入口**：dev 额外开放 `POST /api/chat/send`，方便脚本联调；生产走 WebSocket `/ws/chat`。

快速冒烟：

```bash
curl "http://localhost:8080/api/orders?page=1&size=10"

curl -X POST http://localhost:8080/api/chat/send -H "Content-Type: application/json" -d "{\"userId\":1001,\"username\":\"张三\",\"content\":\"查询订单 ORD-20240601-00001\"}"
curl -X POST http://localhost:8080/api/chat/send -H "Content-Type: application/json" -d "{\"userId\":1001,\"username\":\"张三\",\"content\":\"我要退款\"}"
curl -X POST http://localhost:8080/api/chat/send -H "Content-Type: application/json" -d "{\"userId\":1001,\"username\":\"张三\",\"content\":\"转人工\"}"

# 人工接管 / 释放
curl -X POST http://localhost:8080/api/chat/sessions/dev-session-0001/take-over -H "Content-Type: application/json" -d "{\"agentId\":9001,\"agentName\":\"客服小张\"}"
curl -X POST http://localhost:8080/api/chat/sessions/dev-session-0001/release
```

「我要退款」命中示例订单 `ORD-20240602-00002`，成功后状态变为 `REFUNDING`；「转人工」会真正写入一条工单。H2 数据只在进程内存中，重启即恢复为示例数据。

---

## 四、主要 API 路由

| 路径 | 说明 |
|------|------|
| `GET  /api/orders` | 订单分页列表 |
| `POST /api/orders` | 新建订单 |
| `POST /api/orders/{id}/transition` | 状态流转 |
| `GET  /api/tickets` | 工单分页列表 |
| `POST /api/tickets` | 新建工单 |
| `POST /api/tickets/{id}/assign` | 分配客服 |
| `GET  /api/chat/sessions` | 会话列表 |
| `GET  /api/chat/sessions/{id}/messages` | 消息历史 |
| `POST /api/chat/sessions/{id}/take-over` | 人工接管 |
| `POST /api/chat/sessions/{id}/release` | 释放给 AI |
| `WS   /ws/chat` | WebSocket 聊天通道 |

---

## 五、页面说明

| 路由 | 页面 | 说明 |
|------|------|------|
| `/orders` | 订单管理 | 列表搜索、状态筛选、新建、状态流转；点整行可看详情 |
| `/tickets` | 工单管理 | 创建工单、分配客服、填写解决方案、关闭 |
| `/chat/sessions` | 会话列表 | 查看所有对话、历史记录、跳转接管页 |
| `/chat/agent/:id` | 人工接管窗口 | 实时接收用户消息（WebSocket），人工回复，可释放给 AI |
| `/user-chat` | 模拟用户端 | 测试 AI 客服对话，输入用户 ID 和名字后开始对话 |

---

## 六、WebSocket 消息协议

连接地址：`ws://localhost:8080/ws/chat`（Docker 部署时前端经 nginx 代理，无需直连）

**初始化（必须先发）：**
```json
{ "type": "INIT", "userId": 1001, "username": "张三", "sessionId": null }
```

**发送消息（用户端）：**
```json
{ "type": "CHAT", "content": "我想查一下订单" }
```

**客服接管：**
```json
{ "type": "TAKE_OVER", "sessionId": "xxx", "agentId": 9001, "agentName": "客服小张" }
```

**客服回复：**
```json
{ "type": "AGENT_CHAT", "agentId": 9001, "agentName": "客服小张", "content": "您好，请问有什么可以帮您？" }
```

**释放给 AI：**
```json
{ "type": "RELEASE", "sessionId": "xxx" }
```

---

## 七、AI 客服工具说明

Agent 可调用以下工具（通过 LLM function-calling 触发）：

| 工具名 | 功能 |
|--------|------|
| `query_order_by_no` | 按订单编号查询订单详情 |
| `query_order_by_id` | 按订单 ID 查询 |
| `query_logistics` | 查询物流状态 |
| `apply_refund` | 申请退款（需已支付或已发货状态） |
| `create_ticket` | 创建客服工单 |

---

## 八、目录结构

```
csms/
├── .env.example                # 环境变量模板
├── docker-compose.yml          # postgres + backend + frontend
├── backend/
│   ├── Dockerfile
│   ├── .dockerignore
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/csms/
│       │   ├── agent/          # AgentScope ReAct Agent 集成、MockChatModel
│       │   ├── config/         # MyBatisPlus、WebSocket、AI 模型配置
│       │   ├── controller/     # REST 控制器
│       │   ├── dto/            # 请求 DTO
│       │   ├── entity/         # MyBatis-Plus 实体
│       │   ├── mapper/         # Mapper 接口
│       │   ├── service/        # Service 接口与实现
│       │   ├── vo/             # 响应 VO
│       │   └── ws/             # WebSocket Handler
│       └── resources/
│           ├── application.yml          # PostgreSQL + env 注入
│           ├── application-dev.yml      # H2 + 模拟模型
│           ├── schema-postgres.sql / data-postgres.sql
│           ├── schema-h2.sql / data-h2.sql
│           └── sql/init.sql              # 历史 MySQL 脚本（仅参考）
└── frontend/
    ├── Dockerfile
    ├── .dockerignore
    ├── nginx.conf              # 静态托管 + API/WS 反向代理
    ├── package.json
    ├── vite.config.js
    └── src/
        ├── api/                # axios 请求封装
        ├── layout/             # 管理后台布局
        ├── router/             # Vue Router
        ├── utils/              # request 拦截器
        └── views/
            ├── order/          # 订单管理页
            ├── ticket/         # 工单管理页
            └── chat/           # 会话列表、人工接管、用户端聊天
```
