# 前端工程化说明

## 目录约定

```
src/
├── api/          接口层：按业务域拆分，组件不得直接调用 utils/request
├── assets/       静态资源（icons / images）
├── components/   可复用组件
├── layouts/      布局组件（DefaultLayout / NavHeader）
├── router/       路由
├── stores/       Pinia 状态
├── types/        全局类型
├── utils/        工具（request 为唯一 HTTP 入口）
├── views/        页面：按业务域分子目录
└── __tests__/    单元测试
```

## 可用命令

| 命令                   | 作用                                         |
| ---------------------- | -------------------------------------------- |
| `npm run dev`          | 本地开发                                     |
| `npm run build`        | 生产构建                                     |
| `npm run lint`         | ESLint 检查                                  |
| `npm run lint:fix`     | ESLint 自动修复                              |
| `npm run format`       | Prettier 格式化                              |
| `npm run format:check` | 格式一致性校验（CI 用）                      |
| `npm run type-check`   | 类型检查（vue-tsc）                          |
| `npm run test:unit`    | 单元测试                                     |
| `npm run verify`       | 一键执行：格式 → lint → 类型 → 测试 → 构建   |
| `.\scripts\verify.ps1` | 同上（分步输出，可 `-SkipBuild` 等跳过单步） |

## 真实浏览器冒烟

`jsdom` 不执行 CORS，**跨域问题只有真实浏览器才暴露**——曾出现过"接口用 curl 一切正常、
浏览器里整页空白"的情况，根因就是后端 CORS 白名单只放行了 `localhost:3001`，
而浏览器用 `127.0.0.1:3001` 访问时属于不同 Origin。

用真实 Chrome（CDP）跑一遍关键页面：

```bash
node scripts/browser-smoke.mjs                 # 直连后端 9090
node scripts/browser-smoke.mjs 9091            # 把后端请求改写到 9091（可不重启当前后端验证配置）
node scripts/browser-smoke.mjs 9091 http://localhost:3001
```

会输出文章列表/详情页的渲染结果与控制台错误（含 CORS 判定），并因改写发生在浏览器网络层，
所以 **CORS 结果依然真实**。

后端 CORS 白名单务必同时覆盖 `localhost`、`127.0.0.1`、`[::1]` 三种写法，
配置见 `LogHome/.env` 的 `APP_CORS_ALLOWED_ORIGINS`。

### 布局稳定性（切换不抖动）

创作中心各子视图高度差异很大（实测 474 ~ 1477px），若内容区高度随子视图变化，
切换菜单时页脚与滚动位置会被整块顶动，看起来就是"抖动"。
把内容区锁成固定高度、改成内部滚动后，用下面的脚本量化验证
（CLS 用浏览器原生 `LayoutShift` 观察器，并注入签名 token 进入创作中心）：

```bash
node scripts/cls-check.mjs              # 侧边菜单 + 状态筛选切换时的 CLS 与高度变化
node scripts/narrow-check.mjs 375 720   # 指定视口，检查是否出现"页面 + 内容区"双层滚动
node scripts/geometry-check.mjs 1440 900 # 输出各段落真实几何尺寸，用于校准高度公式
```

改动创作中心页头 / 概览卡片高度后，需用 `geometry-check` 重新取值，
并同步 `UserCenter.vue` 中 `.workspace-content` 高度公式的固定开销。

## CI 接入

流水线内容与本地 `npm run verify` 完全一致，避免"本地过、CI 挂"：

```
npm ci → format:check → lint → type-check → test:unit → build
```

- **GitHub Actions**：模板已就位，见 `.github/workflows/ci.yml`（仓库迁移到 GitHub 后无需改动即生效）。
- **当前仓库托管在 Gitee**：用 Gitee 自带的流水线 / Gitee Go，在构建步骤执行 `npm ci && npm run verify` 即可。
- **其他平台**（Jenkins / GitLab CI / 阿里云效）同理，只需执行 `npm run verify`。

校验逻辑收敛在 npm script 里，因此不需要为每个平台维护多份检查配置。

## 分层约定

**接口调用**：一律走 `src/api/*`，不要在组件里直接 `import request` 或拼 URL。

```js
// 推荐
import { getProfile } from '@/api/user'
const res = await getProfile()

// 禁止：URL 散落在组件中，改接口时要全仓搜索
import request from '@/utils/request'
const res = await request.get('/userInfo/selectUserInfo')
```

新增接口时，在对应业务域模块里加一个语义化函数，并写明后端契约（如 content-type 要求）。

**测试**：组件测试只在 `src/api/*` 边界打桩，不 mock HTTP 细节——这样后端换 URL 不会连带改测试。

## 类型化推进路线

`tsconfig.json` 目前是阶段一配置：`allowJs + checkJs` 已开启，能查出真实错误，但未开 `strict`。

| 阶段 | 目标                                                       | 状态   |
| ---- | ---------------------------------------------------------- | ------ |
| 一   | `allowJs + checkJs` 接入，`npm run type-check` 可用并进 CI | 已完成 |
| 二   | `api/` `stores/` `utils/` 迁为 `.ts` 并开 `strict`         | 待办   |
| 三   | 全量 `<script setup lang="ts">`，打开完整 `strict`         | 待办   |

推进时注意：每收紧一项（如 `noImplicitAny`），先修完报错再合入，避免长期挂着一堆类型豁免。

## 样式与格式

- ESLint：`eslint.config.js`（flat config），Vue + TS 解析器
- Prettier：`.prettierrc.json`（无分号、单引号、120 列）
- EditorConfig：`.editorconfig`（统一缩进与行尾）

三者不要重复配置同一件事：格式类规则交给 Prettier，`eslint-config-prettier` 已关闭冲突的 ESLint 规则。
