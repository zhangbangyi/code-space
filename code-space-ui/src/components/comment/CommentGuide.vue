<template>
  <div class="user-navigation toc-card glass">
    <h3>目录 · Contents</h3>
    <p v-if="!treeData.length" class="toc-empty">正文暂无小节标题</p>
    <a-tree
      v-else
      v-model:selected-keys="selectedKeys"
      :expanded-keys="expandedKeys"
      :tree-data="treeData"
      @expand="handleExpand"
    >
      <template #title="{ title, key }">
        <span v-if="key === '0-0-1-0'" class="toc-hl">{{ title }}</span>
        <template v-else>{{ title }}</template>
      </template>
    </a-tree>
  </div>
</template>
<script setup lang="ts">
import { inject, ref, watch } from 'vue'
import type { TreeProps } from 'ant-design-vue'
import difference from 'lodash-es/difference'
import { Ref } from 'vue'
import type TreeNode from '@/types/tree'

const expandedKeys = ref<string[]>([])
const selectedKeys = ref<string[]>(['1-0'])
// 动态数据
const treeData = ref<TreeProps['treeData']>([])

const articleContent = inject<Ref<string>>('content')
watch(
  () => articleContent.value,
  (newValue) => {
    // console.log(newValue);
    if (newValue) {
      const html = newValue

      // 核心正则表达式
      const sectionRegex = /<(h[1-4])>([\s\S]*?)<\/\1>([\s\S]*?)(?=(?:<h[1-4]>)|$)/gi

      // 执行匹配
      const matches: TreeNode[] = []
      let stack: TreeNode[] = [] // 维护层级关系栈
      let match
      let indexCounter = 0
      while ((match = sectionRegex.exec(html)) !== null) {
        const level = parseInt(match[1].substring(1))
        const node: TreeNode = {
          title: match[2],
          key: `${level}-${indexCounter++}`, // 生成唯一key
          children: [],
        }
        // 调整栈深度到当前层级-1（h2对应层级2，父级在层级1）
        while (stack.length > level - 1) {
          stack.pop()
        }
        if (stack.length === 0) {
          // 根节点
          matches.push(node)
        } else {
          // 添加到父级的children
          stack[stack.length - 1].children.push(node)
        }

        stack.push(node) // 当前节点成为新的父级
      }

      treeData.value = matches
    }
  },
)
// 处理树节点展开和收起事件
const handleExpand = (keys: string[], { expanded, node }) => {
  // node.parent add from 3.0.0-alpha.10
  const tempKeys = ((node.parent ? node.parent.children : treeData.value) || []).map(({ key }) => key)
  if (expanded) {
    expandedKeys.value = difference(keys, tempKeys).concat(node.key)
  } else {
    expandedKeys.value = keys
  }
}
</script>
<style scoped>
/* ---------- 目录卡（原型 .toc-card） ---------- */
.user-navigation {
  padding: 22px 24px;
  border-radius: var(--radius-md);
}

.user-navigation h3 {
  margin: 0 0 12px;
  font-family: var(--font-mono);
  font-size: 14px;
  font-weight: 500;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: var(--ink-faint);
}

.toc-empty {
  margin: 0;
  font-size: 13px;
  color: var(--ink-faint);
}

.toc-hl {
  color: var(--cyan);
}

/* ant-tree 暗色玻璃化：与 .toc-card a（左侧描边、悬停高亮）对齐 */
.user-navigation :deep(.ant-tree) {
  background: transparent;
  color: var(--ink-dim);
  font-size: 13px;
}

.user-navigation :deep(.ant-tree-node-content-wrapper) {
  color: var(--ink-dim);
  transition: color 0.3s;
}

.user-navigation :deep(.ant-tree-node-content-wrapper:hover) {
  background: rgba(255, 255, 255, 0.08);
  color: var(--cyan);
}

.user-navigation :deep(.ant-tree-node-content-wrapper.ant-tree-node-selected) {
  background: rgba(89, 227, 255, 0.12);
  color: var(--cyan);
}

.user-navigation :deep(.ant-tree-switcher) {
  color: var(--ink-faint);
}

.user-navigation :deep(.ant-tree-indent-unit) {
  width: 14px;
}
</style>
