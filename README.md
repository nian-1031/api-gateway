# AI Gateway

基于 Spring Boot + Vue 3 的多租户 AI API 网关平台，统一代理 OpenAI / Claude / Gemini / DeepSeek / Ollama 等主流 AI 服务商接口。

## 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 后端框架 | Spring Boot | 3.5.2 |
| 安全框架 | Spring Security + Session | - |
| ORM | Spring Data JPA + Hibernate | - |
| 数据库迁移 | Flyway | - |
| 生产数据库 | MySQL | 8.0+ |
| 开发数据库 | H2 (内存模式) | - |
| 缓存 / Session | Redis | 6.0+ |
| 前端框架 | Vue 3 (Composition API) | 3.5 |
| 构建工具 | Vite | 6.0 |
| 类型系统 | TypeScript | 5.6 |
| UI 组件库 | Naive UI | 2.41 |
| 状态管理 | Pinia | 2.3 |
| 路由 | Vue Router | 4.5 |
| 图表 | ECharts | 6.1 |
| HTTP 客户端 | Axios | 1.7 |
| 图标 | Ionicons 5 | - |
| 部署 | Docker Compose | - |

## 功能清单

### 用户系统

- **注册 / 登录** — 用户名 + 密码 + 图形验证码，支持 Enter 快捷提交
- **两步验证 (2FA)** — 基于 TOTP 协议，支持 Google Authenticator / Authy 等应用
- **OAuth 登录** — 内置 GitHub OAuth，支持自定义 OAuth Provider（OIDC 通用协议）
- **系统初始化** — 首次启动引导创建 Root 管理员账号
- **角色体系** — Root（超级管理员）/ Admin（管理员）/ User（普通用户）三级权限

### API 密钥管理

- **Token CRUD** — 创建 / 编辑 / 删除 API 密钥（`sk-` 格式，48 位随机字符串）
- **配额控制** — 每个 Token 独立配额，支持无限额度
- **模型限制** — 按 Token 限制可访问的模型列表
- **IP 白名单** — 按 Token 限制允许的来源 IP
- **过期时间** — 支持永久有效或自定义过期时间

### 渠道管理

- **多服务商适配** — OpenAI / Claude / Gemini / DeepSeek / Ollama 5 种 Adaptor
- **渠道负载均衡** — 按优先级 + 权重排序选择上游渠道
- **故障自动转移** — 单渠道失败自动尝试下一个候选渠道
- **自动封禁恢复** — 连续 3 次失败自动禁用，2 分钟冷却后健康检测自动恢复
- **模型绑定** — 渠道可配置支持的模型列表，请求按模型匹配渠道
- **请求转换** — 自动将 OpenAI 格式请求转换为各服务商原生格式（Claude Messages API 等）

### AI 调试 (Playground)

- **在线测试** — 选择模型、输入 API Key，直接在页面测试 AI 对话
- **流式输出** — 支持 SSE 流式响应，打字机效果实时显示
- **对话历史** — 当前会话内保留完整多轮对话
- **快捷示例** — 预设提示词模板，一键填入

### 用量与计费

- **实时扣费** — 请求完成后自动解析 Token 用量，按模型定价计算费用
- **定价引擎** — 支持按模型配置 prompt/completion 差异化定价，默认价回退
- **请求日志** — 完整记录每次 API 调用的模型、Token 消耗、耗时、费用
- **配额追踪** — Token / 用户 / 渠道三级配额统计

### 兑换与邀请

- **兑换码** — 管理员批量生成，用户输入兑换码获取额度
- **邀请返利** — 用户专属邀请链接，被邀请人注册后双方获得奖励

### 订阅系统

- **订阅套餐** — 管理员配置按月/年/永久套餐
- **用户订阅** — 用户可选购套餐，按周期自动重置额度

### 钱包与充值

- **充值记录** — 完整的充值流水记录
- **支付集成** — 预留 Stripe / 支付宝 / 微信支付回调接口

### 管理后台

- **仪表盘** — 系统概览、用量统计
- **用户管理** — 用户列表、状态管理（启用/禁用）、角色分配
- **模型元数据** — 模型显示名称、图标、描述、定价管理
- **系统设置** — Key-Value 配置项管理（仅 Root）
- **签到系统** — 每日签到赠送额度

## 数据库表结构

| 表名 | 说明 | 核心字段 |
|------|------|---------|
| `users` | 多租户用户 | username, password(bcrypt), role(0/1/2), quota, group, oauth 绑定 |
| `tokens` | API 密钥 | key(sk-xxx), user_id, remain_quota, expired_at, model_limits, allow_ips |
| `channels` | 上游渠道 | type(1/14/24/43/4), key, base_url, models, weight, priority |
| `logs` | 请求日志 | user_id, model_name, prompt_tokens, completion_tokens, quota, channel_id |
| `options` | 系统配置 | key-value 键值对存储 |
| `redemptions` | 兑换码 | key, quota, status, used_user_id |
| `top_ups` | 充值记录 | user_id, amount, money, trade_no, payment_method |
| `subscription_plans` | 订阅套餐 | name, price, quota, duration, reset_period |
| `user_subscriptions` | 用户订阅 | user_id, plan_id, status, start/end time |
| `model_metadata` | 模型元数据 | name, display_name, icon, prompt/completion price |
| `checkins` | 签到记录 | user_id, checkin_at, quota |
| `custom_oauth_providers` | 自定义 OAuth | slug, client_id/secret, endpoints, field mappings |
| `tasks` | 异步任务 | user_id, task_type(mj/suno/video), platform, status |

## API 路由

### 中继接口（API Key 认证）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/v1/chat/completions` | Chat Completions 代理，支持 stream 参数 |
| POST | `/v1/completions` | 同 chat/completions（别名） |
| GET | `/v1/models` | 聚合各渠道可用模型列表 |

### 管理接口（Session 认证）

| 前缀 | 认证 | 用途 |
|------|------|------|
| `/api/setup`, `/api/status`, `/api/user/register`, `/api/user/login` | 无 | 公共接口 |
| `/api/user/self`, `/api/token`, `/api/log` | Session (用户) | 用户自服务 |
| `/api/channel`, `/api/user/`, `/api/redemption` | Session (管理员) | 管理接口 |
| `/api/option` | Session (Root) | 系统配置 |
| `/api/user/logout`, `/api/captcha` | 无 | 工具接口 |
| `/api/oauth/**` | 无 | OAuth 登录回调 |
| `/api/stripe/webhook`, `/api/user/epay/notify` | 签名验证 | 支付回调 |

### 请求处理流程

```
POST /v1/chat/completions
  → TokenAuthFilter（验证 Bearer sk-xxx）
  → RateLimitService（令牌桶限流）
  → 模型限制 + IP 白名单检查
  → ChannelService（按模型匹配 → 优先级排序 → 权重排序）
  → Adaptor（转换请求体 + 设置请求头 + 构建 URL）
  → RestTemplate（发送到上游 AI 服务）
  → 解析响应 → 计算费用 → 扣减配额 → 写入日志
  → 返回用户
```

## 快速开始

### 环境要求

- **JDK 17+**
- **Maven 3.8+**（或使用 `mvnw`）
- **Node.js 18+**
- **MySQL 8.0**（生产环境）
- **Redis 6.0+**（生产环境）

### 开发环境（H2 内存数据库，无需 MySQL/Redis）

```bash
# 1. 启动后端（默认端口 3000）
cd api-gateway
mvn compile spring-boot:run

# 2. 启动前端（默认端口 5173）
cd frontend
npm install
npm run dev
```

访问 `http://localhost:5173` 即可进入应用。

- 首次访问会进入 `/setup` 初始化页面，创建 Root 管理员账号
- 初始化后自动跳转 `/login`，输入账号密码登录
- H2 控制台: `http://localhost:3000/h2-console`

### 生产环境（MySQL + Redis）

```bash
# 1. 准备 MySQL 数据库
mysql -u root -p -e "CREATE DATABASE gateway CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

# 2. 准备 Redis
redis-server

# 3. 配置环境变量
export MYSQL_USER=root
export MYSQL_PASSWORD=your_password
export REDIS_HOST=localhost
export REDIS_PORT=6379
export SESSION_SECRET=$(openssl rand -hex 32)

# 4. 启动后端（prod profile）
mvn compile spring-boot:run -Dspring-boot.run.profiles=prod

# 5. 构建并部署前端
cd frontend
npm run build
# 将 dist/ 目录部署到 Nginx 或其他静态服务器
```

### Docker Compose 部署

```yaml
version: '3.8'
services:
  mysql:
    image: mysql:8.0
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: gateway
    ports:
      - "3306:3306"
    volumes:
      - mysql_data:/var/lib/mysql

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"

  backend:
    build: .
    ports:
      - "3000:3000"
    environment:
      SPRING_PROFILES_ACTIVE: prod
      MYSQL_USER: root
      MYSQL_PASSWORD: root
      REDIS_HOST: redis
      SESSION_SECRET: change-me-to-a-random-string
    depends_on:
      - mysql
      - redis

  frontend:
    build: ./frontend
    ports:
      - "80:80"
    depends_on:
      - backend

volumes:
  mysql_data:
```

## 项目结构

```
api-gateway/
├── pom.xml
├── src/main/java/com/gateway/
│   ├── GatewayApplication.java          # Spring Boot 入口
│   ├── config/                          # SecurityConfig, WebConfig
│   ├── security/                        # SessionAuthFilter, TokenAuthFilter
│   ├── controller/
│   │   ├── api/                         # /api/* 管理接口（15 个 Controller）
│   │   └── relay/                       # /v1/* 中继接口
│   ├── service/                         # 业务逻辑（11 个 Service）
│   ├── relay/adaptor/
│   │   ├── Adaptor.java                 # 核心适配器接口
│   │   ├── openai/OpenAiAdaptor.java
│   │   ├── claude/ClaudeAdaptor.java
│   │   ├── gemini/GeminiAdaptor.java
│   │   ├── deepseek/DeepSeekAdaptor.java
│   │   └── ollama/OllamaAdaptor.java
│   ├── entity/                          # JPA Entity
│   ├── repository/                      # JPA Repository
│   └── dto/request/, response/          # 请求/响应 DTO
├── src/main/resources/
│   ├── application.yml                  # 公共配置
│   ├── application-dev.yml              # 开发环境（H2）
│   ├── application-prod.yml             # 生产环境（MySQL + Redis）
│   └── db/migration/                    # Flyway SQL 迁移脚本
└── frontend/                            # Vue 3 前端项目
    └── src/
        ├── views/                       # 页面组件（25 个页面）
        │   ├── admin/                   # 管理后台页面
        │   ├── channels/                # 渠道管理
        │   ├── dashboard/               # 仪表盘
        │   ├── logs/                    # 请求日志
        │   ├── playground/              # AI 调试
        │   ├── profile/                 # 个人信息 / 邀请
        │   ├── public/                  # 公开页面（登录/注册/初始化等）
        │   ├── subscription/            # 订阅管理
        │   ├── system/                  # 系统设置
        │   ├── tokens/                  # API 密钥管理
        │   ├── users/                   # 用户管理
        │   └── wallet/                  # 钱包 / 充值
        ├── components/                  # 公共组件
        ├── stores/                      # Pinia 状态管理
        ├── api/                         # Axios 封装
        ├── router/                      # Vue Router（含权限守卫）
        └── composables/                 # 组合式函数
```

## 渠道类型对照表

| 类型 ID | 服务商 | Adaptor |
|---------|--------|---------|
| 1 | OpenAI / 兼容接口 | OpenAiAdaptor |
| 4 | Ollama | OllamaAdaptor |
| 14 | Claude (Anthropic) | ClaudeAdaptor |
| 24 | Gemini (Google) | GeminiAdaptor |
| 43 | DeepSeek | DeepSeekAdaptor |

## 环境变量

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `MYSQL_USER` | root | 数据库用户名 |
| `MYSQL_PASSWORD` | root | 数据库密码 |
| `REDIS_HOST` | localhost | Redis 主机 |
| `REDIS_PORT` | 6379 | Redis 端口 |
| `SESSION_SECRET` | - | Session 加密密钥（生产必填） |

## 许可

MIT License
