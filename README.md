# CodeSpace · AI 智能问答社区

CodeSpace 是一个基于 **Vue 3 + Spring Boot 3** 的前后端分离项目，围绕技术文章分享、社区互动和 AI 编程问答展开。项目包含文章浏览与创作、评论回复、点赞收藏、个人中心、站内消息和实时聊天室，并在后端集成 Spring AI Alibaba 与通义千问，为编程助手功能提供接口基础。

适合用于学习全栈开发、梳理社区业务流程，以及探索 AI 能力在内容社区中的接入方式。

> **当前进度**：社区业务已有前后端实现；后端 AI 接口已集成，默认关闭；前端 AI 文章助手页面目前使用本地模拟问答。页面中的文章索引数量、参考来源和图片提问属于演示交互，尚未接入真实文章检索或多模态推理。

## 项目特色

- **内容创作与交流**：从文章发布、草稿管理到评论、点赞、收藏，覆盖常见社区使用场景。
- **AI 接口基础**：通过 Spring AI Alibaba 接入 DashScope，提供普通回答、流式回答及带会话标识的对话接口。
- **身份与权限控制**：采用 Spring Security、JWT 和 BCrypt，结合接口权限与文章归属校验处理访问边界。
- **消息与实时互动**：提供站内通知、未读计数，以及基于 WebSocket 的聊天室。
- **模块化开发**：后端按公共能力、数据模型和业务接口拆分；前端按业务域组织接口、页面和组件。
- **工程检查**：前端配置 ESLint、Prettier、类型检查、Vitest 和生产构建命令。

## 功能概览

| 模块        | 功能说明                                                     |
| ----------- | ------------------------------------------------------------ |
| 用户账户    | 注册、登录、令牌刷新、登录状态管理                           |
| 文章社区    | 公开文章列表、文章详情、分类与标签筛选、本周精选、推荐阅读   |
| 文章创作    | 富文本编辑、代码高亮、文章发布与修改、草稿管理、删除文章     |
| 社区互动    | 评论与回复、文章点赞与取消点赞、收藏与取消收藏               |
| 个人中心    | 个人资料、头像修改、动态概览、我的文章、收藏、评论和消息入口 |
| 站内消息    | 评论、回复、点赞、收藏等通知，未读计数、标记已读、删除消息   |
| 实时聊天室  | 登录后建立 WebSocket 连接，广播聊天消息、显示加入和离开通知  |
| AI 后端     | 通义千问调用、流式响应、基于 MySQL 的对话记忆配置            |
| AI 前端演示 | 快捷提问、模拟回答、参考文章卡片、图片预览、回答评价         |
| 缓存监控    | 面向管理员的缓存信息查看页面与接口                           |

AI 前端演示与真实模型接口目前独立，启用后端 AI 开关后仍需完成页面接口对接。

## 界面预览

以下为仓库中已有的界面截图，供了解页面布局；实际界面以当前代码为准。

### 社区首页

![CodeSpace 社区首页](code-space-ui/src/assets/images/home.png)

### 文章发布

![CodeSpace 文章发布页面](code-space-ui/src/assets/images/publish.png)

### 个人资料

![CodeSpace 个人资料页面](code-space-ui/src/assets/images/profile.png)

## 技术栈

### 前端

| 技术                         | 用途                               |
| ---------------------------- | ---------------------------------- |
| Vue 3.5、Vue Router 4        | 页面开发与路由管理                 |
| Vite 6                       | 开发服务与生产构建                 |
| Pinia 3                      | 用户状态与消息状态管理             |
| JavaScript、TypeScript       | 业务开发与逐步类型化               |
| Element Plus、Ant Design Vue | 界面组件                           |
| Axios                        | 统一 HTTP 请求、身份令牌注入与刷新 |
| Quill、highlight.js          | 富文本编辑与代码高亮               |
| ECharts                      | 数据可视化                         |
| Vitest、Vue Test Utils       | 单元测试与组件测试                 |
| ESLint、Prettier、vue-tsc    | 代码规范、格式与类型检查           |

### 后端

| 技术                         | 用途                         |
| ---------------------------- | ---------------------------- |
| Java 17、Spring Boot 3.4.3   | 应用基础与 REST API          |
| Spring Security、JWT、BCrypt | 身份认证、权限控制与密码哈希 |
| MyBatis-Plus、MySQL          | 数据访问与关系型数据存储     |
| AutoTable                    | 根据实体维护开发环境表结构   |
| Redis                        | 缓存相关能力与监控           |
| MinIO                        | 图片与头像存储               |
| WebSocket                    | 实时聊天室                   |
| Spring AI Alibaba、DashScope | 通义千问模型接入             |
| Spring AOP                   | 操作日志与文章归属校验       |
| Springdoc / OpenAPI          | 接口文档配置                 |

项目还包含 MongoDB 依赖与连接配置；当前 AI 对话记忆使用 MySQL，文章检索增强问答尚未完成。

## 目录结构

```text
.
├── README.md                         # 项目总览
├── code-space/                       # Spring Boot 后端
│   ├── common/                       # 公共工具、异常、JWT、Redis、MinIO
│   ├── model/                        # 实体、枚举与数据模型
│   ├── web/                          # 业务接口、服务、AI、WebSocket、权限控制
│   │   └── src/main/resources/
│   │       └── application.yml       # 后端配置与环境变量入口
│   ├── scripts/                      # 辅助脚本
│   ├── .env.example                  # 后端环境变量示例
│   └── pom.xml                       # Maven 聚合配置
└── code-space-ui/                    # Vue 前端
    ├── src/
    │   ├── api/                      # 按业务域拆分的接口调用
    │   ├── assets/                   # 图标、图片与全局样式
    │   ├── components/               # 文章、评论、编辑器等组件
    │   ├── layouts/                  # 页面布局
    │   ├── router/                   # 路由与登录访问控制
    │   ├── stores/                   # Pinia 状态管理
    │   ├── types/                    # 类型定义
    │   ├── utils/                    # 请求封装与工具函数
    │   ├── views/                    # 业务页面
    │   └── __tests__/                # 前端测试
    ├── db/blog_db.sql                # 历史数据库导出，非当前完整初始化脚本
    ├── docs/ENGINEERING.md           # 前端工程约定
    ├── scripts/                      # 校验与浏览器检查脚本
    ├── .env.example                  # 前端环境变量示例
    └── package.json
```

## 本地运行

以下步骤默认将两个项目目录放在同一父目录下，命令中的相对路径以本文目录结构为准。

### 1. 准备环境

| 环境或服务        | 说明                                  |
| ----------------- | ------------------------------------- |
| JDK               | 17                                    |
| Maven             | 建议 3.9+，需本地安装                 |
| Node.js           | 建议 22 LTS，配合 npm 使用            |
| MySQL             | 建议 8.0+，用于社区业务和 AI 对话记忆 |
| Redis             | 默认连接 `127.0.0.1:6379`             |
| MinIO             | 使用图片上传与头像功能时需要          |
| DashScope API Key | 调用真实 AI 模型时需要                |

应用中还配置了 MongoDB，默认地址为 `mongodb://127.0.0.1:27017/zhangyi`；可按本地环境调整。

### 2. 创建数据库

在 MySQL 客户端中执行：

```sql
CREATE DATABASE IF NOT EXISTS blogdb_test
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

开发配置默认启用 AutoTable，并使用 `update` 模式按实体维护表结构。首次启动需确保数据库账号具备相应建表、改表权限。空库启动后不包含演示文章，可自行注册账号并创建内容。

`code-space-ui/db/blog_db.sql` 是历史导出，字段与当前实体存在差异，且包含 `DROP TABLE` 语句，不应直接作为当前版本的完整初始化脚本。

### 3. 配置后端

进入后端目录，复制配置示例：

```powershell
cd code-space
Copy-Item .env.example .env
```

Linux / macOS 可使用 `cp .env.example .env`。

编辑 `.env`，按本地环境填写以下配置：

| 环境变量                                                   | 说明                                                |
| ---------------------------------------------------------- | --------------------------------------------------- |
| `SPRING_DATASOURCE_URL`                                    | MySQL JDBC 地址，数据库名需与上一步一致             |
| `SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD` | 数据库账号和密码                                    |
| `SPRING_DATA_REDIS_HOST`、`SPRING_DATA_REDIS_PORT`         | Redis 地址和端口                                    |
| `BLOG_JWT_SECRET`                                          | 自定义 JWT 签名密钥，至少 32 字节                   |
| `MINIO_ENDPOINT`                                           | MinIO S3 API 地址，当前默认 `http://127.0.0.1:9100` |
| `MINIO_ACCESS_KEY`、`MINIO_SECRET_KEY`                     | MinIO 访问凭证                                      |
| `APP_CORS_ALLOWED_ORIGINS`                                 | 允许访问后端的前端 Origin，多个地址用英文逗号分隔   |
| `APP_AI_ENABLED`                                           | AI 接口开关，默认 `false`                           |
| `DASHSCOPE_API_KEY`、`DASHSCOPE_MODEL`                     | 模型密钥和模型名称，默认模型为 `qwen-max`           |
| `APP_WEBSOCKET_ENABLED`                                    | 聊天室开关，默认 `false`                            |
| `APP_VERIFY_DATABASE_ON_STARTUP`                           | 是否在启动时执行数据库连通性检查                    |

MinIO 地址应指向 S3 API 端口。图片上传还需配置对应存储桶的访问权限；代码中使用 `avatar-bucket` 与 `temporary-files`。

### 4. 启动后端

在 `code-space` 目录安装模块依赖，再进入 `web` 启动应用：

```sh
mvn clean install -DskipTests
cd web
mvn spring-boot:run "-Dspring-boot.run.arguments=--spring.config.import=optional:file:../.env[.properties]"
```

启动命令显式加载上一级目录的 `.env`，避免工作目录变化导致配置未读取。后端默认地址为 `http://localhost:9090`。

也可以在 IDE 中运行 `com.zby.WebApplication`，将运行工作目录设置为 `code-space`，由现有配置加载该目录下的 `.env`。

### 5. 启动前端

新开一个终端，从项目总目录进入前端：

```powershell
cd code-space-ui
Copy-Item .env.example .env.local
npm ci
npm run dev
```

Linux / macOS 将复制命令替换为 `cp .env.example .env.local`。

前端配置示例：

```dotenv
VITE_API_BASE_URL=http://localhost:9090
```

浏览器访问 `http://localhost:3001`。开发服务器固定使用 `3001` 端口；若该端口已被占用，需要先释放端口，或同步调整 Vite 配置和后端 CORS 白名单。

若使用 `http://127.0.0.1:3001` 访问，应将它加入 `.env` 中的 `APP_CORS_ALLOWED_ORIGINS`；复制的配置示例可能仅包含 `localhost` 地址。

### 6. 按需开启 AI 与聊天室

在后端 `.env` 中设置并重启后端：

```dotenv
APP_AI_ENABLED=true
DASHSCOPE_API_KEY=your-dashscope-api-key
DASHSCOPE_MODEL=qwen-max
APP_WEBSOCKET_ENABLED=true
```

- 真实 AI 调用需要有效密钥、网络连接及可用模型额度。
- AI 接口受登录鉴权保护，调用时需携带项目登录令牌。
- 当前前端 AI 页面仍为演示，需另行对接后端接口。
- 聊天室需先登录，前端会根据后端 API 地址推导 WebSocket 地址。

## 常用开发命令

在 `code-space-ui` 目录执行：

| 命令                         | 作用                                     |
| ---------------------------- | ---------------------------------------- |
| `npm run dev`                | 启动前端开发服务                         |
| `npm run build`              | 构建前端产物到 `dist/`                   |
| `npm run preview`            | 本地预览构建产物                         |
| `npm run lint`               | 执行 ESLint 检查                         |
| `npm run format:check`       | 检查代码格式                             |
| `npm run type-check`         | 执行 Vue / TypeScript 类型检查           |
| `npm run test:unit -- --run` | 执行一次前端单元测试                     |
| `npm run verify`             | 依次执行格式、lint、类型、测试和构建检查 |

更多前端约定见 [前端工程化说明](code-space-ui/docs/ENGINEERING.md)。

## 后续完善方向

- 将 AI 页面连接到真实模型接口，处理加载、流式输出和错误状态。
- 增加文章检索与检索增强生成（RAG），让参考来源对应真实文章。
- 将演示索引数量、参考文章和问答内容替换为实际数据。
- 提供与当前实体一致的数据库初始化或迁移脚本。
- 完善部署说明、配置示例和关键业务的自动化验证。

## 参与贡献

欢迎通过 Issue 反馈问题、提出建议，或通过 Pull Request 改进代码。反馈问题时，请附上复现步骤、相关日志和运行环境；提交前端改动前可运行 `npm run verify`。

上传仓库时请保留 `.env.example` 供他人配置，不要提交本地 `.env`、模型密钥或真实服务凭证。
