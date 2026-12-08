# CSMS 订单客服管理系统

基于 Spring Boot 3 + AgentScope Java 2.0（ReAct Agent）+ Vue 3 + Element Plus 构建的 AI 智能客服系统。

## 功能概览

| 模块 | 功能 |
|------|------|
| 订单管理 | 增删改查、状态筛选、状态流转（待支付→已支付→已发货→已完成/退款中→已退款） |
| AI 智能客服 | 基于 AgentScope Java ReAct Agent，支持查订单、查物流、申请退款、创建工单 |
| 工单系统 | 创建、分配客服、处理、关闭，含类型与优先级 |
| 人工接管 | 客服后台接管会话，AI 停止自动回复；可释放回 AI |
| 聊天记录 | 会话与消息持久化 MySQL，后台可查历史 |
| 实时通信 | WebSocket（`/ws/chat`）双向推送 |

## 技术栈

- **后端**：Java 17+、Spring Boot 3.3.6、MyBatis-Plus 3.5.7、MySQL 8
- **AI Agent**：AgentScope Java 2.0.5（`agentscope-core` + `agentscope-spring-boot-starter` + `agentscope-extensions-model-openai`）
- **前端**：Vue 3.5、Element Plus 2.x、Vite 5、Pinia、Vue Router 4

---

## 环境要求

| 工具 | 版本要求 |
|------|---------|
| JDK | 17 或更高（已验证 Java 25） |
| Maven | 3.6+ |
| MySQL | 8.0+ |
| Node.js / Bun | Node 18+ 或 Bun 1.x |

---

## 一、MySQL 初始化

```sql
-- 1. 创建数据库
CREATE DATABASE csms DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 2. 执行初始化脚本（含建表 + 示例数据）
USE csms;
SOURCE backend/src/main/resources/sql/init.sql;
```

或通过命令行：

```bash
mysql -u root -p -e "CREATE DATABASE csms DEFAULT CHARACTER SET utf8mb4;"
mysql -u root -p csms < backend/src/main/resources/sql/init.sql
```

---

## 二、配置大模型（OpenAI 兼容接口）

编辑 `backend/src/main/resources/application.yml`，或通过环境变量覆盖：

```yaml
csms:
  ai:
    base-url: https://api.openai.com   # 或自定义兼容接口地址
    api-key: sk-xxxxxxxx
    model: gpt-4o-mini
```

**环境变量方式（推荐生产环境）：**

```bash
export AI_BASE_URL=https://api.openai.com
export AI_API_KEY=sk-xxxxxxxx
export AI_MODEL=gpt-4o-mini
```

**支持的兼容接口示例：**

| 服务 | base-url |
|------|----------|
| OpenAI | `https://api.openai.com` |
| DeepSeek | `https://api.deepseek.com` |
| 阿里云 DashScope | `https://dashscope.aliyuncs.com/compatible-mode` |
| 本地 Ollama | `http://localhost:11434/v1` |

---

## 三、配置数据库

编辑 `backend/src/main/resources/application.yml`，或通过环境变量：

```bash
export DB_HOST=localhost
export DB_PORT=3306
export DB_NAME=csms
export DB_USER=root
export DB_PASSWORD=your_password
```

---

## 四、启动后端

```bash
cd backend

# 编译打包（跳过测试）
mvn -DskipTests package

# 运行
java -jar target/csms-backend-1.0.0.jar
```

后端默认监听 `http://localhost:8080`。

**主要 API 路由：**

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

## 四·五、H2 + 模拟模型快速联调

不装 MySQL、不调用真实大模型，也能把后端全链路跑起来。仅当 `--spring.profiles.active=dev` 时生效；默认启动仍是原来的 MySQL + OpenAI 兼容模型配置，未做改动。

### 1. 启动

```bash
cd backend
mvn -q -DskipTests package
java -jar target\csms-backend-1.0.0.jar --spring.profiles.active=dev
```

- **数据库**：H2 内存库 `jdbc:h2:mem:csms;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH`，启动时自动执行 `schema-h2.sql` 与 `data-h2.sql`（5 条订单、2 条工单、1 条示例会话）。
- **H2 控制台**：<http://localhost:8080/h2-console>，JDBC URL 填上面那串，user 为 `sa`，密码留空。
- **模拟模型**：`csms.ai.mock=true` 时注册本地 `MockChatModel`，不访问 OpenAI；关键词路由后仍由 AgentScope 调用真实工具：订单号 → `query_order_by_no`，`物流` → `query_logistics`，`退款` → `apply_refund`，`投诉/人工` → `create_ticket`，其他走通用回复。
- **HTTP 聊天入口**：dev 额外开放 `POST /api/chat/send`，方便脚本联调；生产仍走 WebSocket `/ws/chat`。

### 2. 快速冒烟

```bash
curl "http://localhost:8080/api/orders?page=1&size=10"

curl -X POST http://localhost:8080/api/chat/send -H "Content-Type: application/json" -d "{\"userId\":1001,\"username\":\"张三\",\"content\":\"查询订单 ORD-20240601-00001\"}"
curl -X POST http://localhost:8080/api/chat/send -H "Content-Type: application/json" -d "{\"userId\":1001,\"username\":\"张三\",\"content\":\"我要退款\"}"
curl -X POST http://localhost:8080/api/chat/send -H "Content-Type: application/json" -d "{\"userId\":1001,\"username\":\"张三\",\"content\":\"转人工\"}"
```

「我要退款」命中示例订单 `ORD-20240602-00002`（已支付、属于用户 1001），成功后状态变为 `REFUNDING`；「转人工」会真正写入一条工单。人工接管会让该会话的 AI 暂停回复，释放后恢复：

```bash
curl -X POST http://localhost:8080/api/chat/sessions/dev-session-0001/take-over -H "Content-Type: application/json" -d "{\"agentId\":9001,\"agentName\":\"客服小张\"}"
curl -X POST http://localhost:8080/api/chat/sessions/dev-session-0001/release
```

H2 数据只在进程内存中，重启即恢复为示例数据；正式环境的 MySQL 配置与真实模型配置保持不变。

---

## 五、启动前端

```bash
cd frontend

# 安装依赖（npm 或 bun）
npm install
# 或
bun install

# 开发模式（代理到后端 8080）
npm run dev
# 或
bun run dev

# 生产构建
npm run build
# 或
bun run build
```

前端开发模式默认 `http://localhost:5173`，API 请求自动代理到 `http://localhost:8080`。

---

## 六、页面说明

| 路由 | 页面 | 说明 |
|------|------|------|
| `/orders` | 订单管理 | 列表搜索、状态筛选、新建、状态流转操作 |
| `/tickets` | 工单管理 | 创建工单、分配客服、填写解决方案、关闭 |
| `/chat/sessions` | 会话列表 | 查看所有对话、历史记录、跳转接管页 |
| `/chat/agent/:id` | 人工接管窗口 | 实时接收用户消息（WebSocket），人工回复，可释放给 AI |
| `/user-chat`（新标签页） | 模拟用户端 | 测试 AI 客服对话，输入用户 ID 和名字后开始对话 |

---

## 七、WebSocket 消息协议

连接地址：`ws://localhost:8080/ws/chat`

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

## 八、AI 客服工具说明

Agent 可调用以下工具（通过 LLM function-calling 触发）：

| 工具名 | 功能 |
|--------|------|
| `query_order_by_no` | 按订单编号查询订单详情 |
| `query_order_by_id` | 按订单 ID 查询 |
| `query_logistics` | 查询物流状态 |
| `apply_refund` | 申请退款（需已支付或已发货状态） |
| `create_ticket` | 创建客服工单 |

---

## 九、目录结构

```
csms/
├── backend/                    # Spring Boot 后端
│   ├── src/main/java/com/csms/
│   │   ├── agent/              # AgentScope ReAct Agent 集成
│   │   ├── config/             # MyBatisPlus、WebSocket、CORS、AgentScope 配置
│   │   ├── controller/         # REST 控制器
│   │   ├── dto/                # 请求 DTO
│   │   ├── entity/             # MyBatis-Plus 实体
│   │   ├── mapper/             # Mapper 接口
│   │   ├── service/            # Service 接口
│   │   │   └── impl/           # Service 实现
│   │   ├── vo/                 # 响应 VO
│   │   └── ws/                 # WebSocket Handler
│   └── src/main/resources/
│       ├── application.yml     # 应用配置
│       └── sql/init.sql        # 建表 + 示例数据
└── frontend/                   # Vue 3 前端
    ├── src/
    │   ├── api/                # axios 请求封装
    │   ├── layout/             # 管理后台布局
    │   ├── router/             # Vue Router
    │   ├── utils/              # request 拦截器
    │   └── views/
    │       ├── order/          # 订单管理页
    │       ├── ticket/         # 工单管理页
    │       └── chat/           # 会话列表、人工接管、用户端聊天
    ├── package.json
    └── vite.config.js
```
