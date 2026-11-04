/**
 * 全局类型声明
 *
 * 项目在 main.js 里全量注册了 Element Plus 与 Ant Design Vue，
 * 模板中可以直接使用它们的所有组件。但 vue-tsc 不知道这一点：
 * 未识别的组件会被当作原生 DOM 元素处理，导致具名插槽的作用域推断失效
 * （表现为 "Cannot find name 'comment'" 这类模板误报）。
 *
 * 这里把 element-plus 的全局组件和 antdV 的 PascalCase 别名补进 Vue 的组件类型表。
 */
import type { DefineComponent } from 'vue'

declare module 'vue' {
  export interface GlobalComponents {
    AAvatar: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
    AButton: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
    ACard: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
    AComment: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
    ATooltip: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
    ATree: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
  }
}

export {}
