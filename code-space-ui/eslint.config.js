import js from '@eslint/js'
import pluginVue from 'eslint-plugin-vue'
import tsParser from '@typescript-eslint/parser'
import prettier from 'eslint-config-prettier'
import globals from 'globals'

// ESLint 9+ 扁平配置（flat config）
//
// 约定：
// - 存量问题先以 warn 暴露，避免一次性把 CI 打红；规则分阶段提升为 error
// - 组件名是 PascalCase 还是 kebab-case 都能通过（模板里两种写法混用是现状）
// - 末尾的 prettier 配置用于关闭与 Prettier 冲突的格式类规则

const commonRules = {
  // 调试语句统一走 warn：CI 用 --max-warnings 控制卡口强度
  'no-console': ['warn', { allow: ['warn', 'error'] }],
  // 未使用变量：允许 _ 前缀显式忽略
  'no-unused-vars': ['warn', { argsIgnorePattern: '^_', varsIgnorePattern: '^_', caughtErrors: 'none' }],
  // 空 catch 是刻意的降级策略（页面自己展示错误态），允许但要求有注释说明
  'no-empty': ['warn', { allowEmptyCatch: true }],
}

export default [
  { ignores: ['dist/**', 'node_modules/**', 'coverage/**', 'public/**', '*.min.js'] },

  js.configs.recommended,

  // 构建脚本 / 配置文件 / 本地脚本（Node 环境）
  {
    files: ['*.js', '*.mjs', '*.cjs', 'scripts/**/*.{js,mjs,cjs}'],
    languageOptions: {
      ecmaVersion: 'latest',
      sourceType: 'module',
      // Node 18+ 自带 fetch / WebSocket，脚本里会用到
      globals: { ...globals.node, fetch: 'readonly', WebSocket: 'readonly' },
    },
    rules: commonRules,
  },

  // 源码：浏览器环境（JavaScript）
  {
    files: ['src/**/*.js'],
    languageOptions: {
      ecmaVersion: 'latest',
      sourceType: 'module',
      globals: { ...globals.browser },
    },
    rules: commonRules,
  },

  // 源码：TypeScript（需要 TS 解析器，默认 espree 无法解析 interface / 类型标注）
  {
    files: ['src/**/*.ts'],
    languageOptions: {
      ecmaVersion: 'latest',
      sourceType: 'module',
      parser: tsParser,
      globals: { ...globals.browser },
    },
    rules: commonRules,
  },

  // Vue 单文件组件。用 vue-eslint-parser 解析，<script lang="ts"> 交给 TS 解析器
  ...pluginVue.configs['flat/recommended'],
  {
    files: ['src/**/*.vue'],
    languageOptions: {
      ecmaVersion: 'latest',
      sourceType: 'module',
      globals: { ...globals.browser },
      parserOptions: {
        parser: tsParser,
        ecmaVersion: 'latest',
        sourceType: 'module',
      },
    },
    rules: {
      ...commonRules,
      // 组件文件名与模板标签统一放行两种风格，先不强制改名
      'vue/multi-word-component-names': 'off',
      'vue/component-name-in-template-casing': 'off',
      // 允许单行属性超出默认长度（中文注释/属性较多，交给 Prettier 排版）
      'vue/max-attributes-per-line': 'off',
      'vue/singleline-html-element-content-newline': 'off',
      'vue/html-self-closing': 'off',
      'vue/attributes-order': 'warn',
      'vue/no-v-html': 'warn',
      // 允许空模板（部分占位组件）
      'vue/no-empty-component-block': 'warn',
    },
  },

  // 必须放在最后：关闭所有与 Prettier 冲突的格式规则
  prettier,
]
