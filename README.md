# SmartAG 智慧农业管理系统（后端）

课程实训项目 · 智慧农业管理系统的后端服务，基于 **Spring Boot 3.5 + Java 21** 的多模块 Maven 工程。提供用户认证、大棚与作物生长阶段、传感器数据、告警、农事任务、溯源查询，以及一个支持 OpenAI 兼容接口的流式 AI 助手。

> 前端（Vue 3 + Vite）与传感器模拟器（Python）由课程方提供，未包含在本仓库；本仓库仅包含后端模块与建表脚本。

## 技术栈

| 类别 | 选型 |
|---|---|
| 语言 / 构建 | Java 21，Maven 多模块 |
| 框架 | Spring Boot 3.5.3、Spring Security、Spring Web MVC |
| 持久层 | MyBatis-Plus 3.5.12、MySQL 8 |
| 鉴权 | JWT（jjwt 0.12.6）+ BCrypt 密码加密 + 自定义 `JwtAuthenticationFilter` |
| 中间件 | Redis（Spring Data Redis，JSON 序列化缓存模板）、RabbitMQ（传感器数据异步消费） |
| AI 助手 | OpenAI 兼容 `/chat/completions` 接口，Spring `SseEmitter` 服务端推送 |
| 工具 | Lombok |

## 模块结构

```
SmartAG
├── SmartAG-pojo      # entity / DTO / VO，纯数据模型
├── SmartAG-common    # 通用能力：统一响应 Result、分页 PageResult、异常与全局处理器、
│                     #   Spring Security 配置、JWT 工具与过滤器、BCrypt 工具
├── SmartAG-server    # 启动类、Controller / Service / Mapper、MQ 消费者、
│                     #   定时告警任务、配置类、application.yml
└── sql               # 扩展建表脚本（幂等）
    ├── smartag_extend.sql   # 作物/生长阶段/批次/阈值/农事操作 等 5 张表 + 演示数据
    └── smartag_ai.sql       # AI 会话与消息 2 张表
```

## 功能与接口

| 模块 | 接口（前缀 /api 或按 Controller 映射） | 说明 |
|---|---|---|
| 用户 | `POST /api/user/login`、分页查询、注册、修改、删除 | 登录签发 JWT；密码 BCrypt 存储 |
| 大棚 | 列表、生长阶段查询 | 大棚绑定作物批次，按种植天数推算当前生长阶段 |
| 传感器 | 最新值、近 15 天历史、数据写入 | 数据由 RabbitMQ 消息队列异步消费入库 |
| 告警 | 告警记录查询 | `SensorAlertTask` 定时巡检阈值生成告警 |
| 农事 | 分页、增删改、我的任务、已指派任务 | 支持现场照片上传（`POST /api/common/upload`） |
| 溯源 | `GET /api/traceability/{batchId}` | 按批次号聚合种植与农事记录 |
| AI 助手 | 会话列表、历史消息、删除会话、`POST /api/ai/v1/chat/completions` | SSE 流式问答，OpenAI 兼容格式，`data:[DONE]` 收尾 |

### AI 助手的两种模式

由 `smartag.ai.*` 配置切换，无需改代码：

- **`api-key` 留空（默认）**：本地规则模式。回答基于实时数据库数据（温度、湿度、光照、CO₂、告警、生长阶段）与农业知识区间判断生成，再分片流式推送，不依赖外部服务即可演示。
- **填入任意 OpenAI 兼容服务的 Key**：调用真实大模型流式问答，并把实时传感器数据拼入 system prompt。更换服务只需改 `base-url` 与 `model`。

## 本地运行

前置：JDK 21、Maven、MySQL 8（库 `greenhouse_management`）、Redis、RabbitMQ。

```bash
# 1) 建库并导入脚本：先执行课程提供的基础建表脚本，再执行扩展脚本
mysql -uroot -p greenhouse_management < sql/smartag_extend.sql
mysql -uroot -p greenhouse_management < sql/smartag_ai.sql

# 2) 注入敏感配置（不要写进代码仓库）
export MYSQL_PASSWORD=<你的数据库密码>
export RABBITMQ_PASSWORD=<你的 RabbitMQ 密码>
export JWT_SECRET=<可选，未设置时使用 application.yml 中的演示值>

# 3) 构建并启动
mvn -DskipTests clean package
java -jar SmartAG-server/target/SmartAG-server-0.0.1-SNAPSHOT.jar --server.port=8080
```

默认端口 8080；启动后可用 `POST /api/user/login` 取 JWT 调其余接口。上传的图片落盘到启动目录下的 `uploads/`，由 `WebMvcConfig` 映射为 `/uploads/**` 静态访问（运行期目录，已 gitignore）。

## 开发说明与分工

- 本项目为课程实训项目。**前端与传感器模拟器由课程方提供**，本人负责后端部分。
- 基础登录鉴权（JWT + Spring Security 过滤器链）与用户模块按课程实训手册实现；其后根据前端所需的数据契约，补齐了大棚、农事、溯源、上传、用户管理以及 AI 助手（SSE 流式）等接口，并逐个联调验证。
- 开发过程中使用了 AI 编程工具辅助生成与排查代码；提交的代码均经过本人阅读、修改与接口联调验证，AI 输出不直接采信。
