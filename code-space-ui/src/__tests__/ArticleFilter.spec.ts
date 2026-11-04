import { describe, expect, it } from 'vitest'
import {
  countOwnUnpublished,
  filterByStatus,
  isDraft,
  isPublished,
  matchesKeyword,
  selectVisibleArticles,
  statusTagType,
} from '@/utils/articleFilter'
import type { Article } from '@/api/article'

const article = (over: Partial<Article> = {}): Article => ({
  id: 1,
  title: '标题',
  summary: '摘要',
  authorName: '作者',
  userId: 1,
  status: '已发布',
  ...over,
})

describe('articleFilter', () => {
  it('只保留已发布文章，不暴露他人草稿', () => {
    const list = [
      article({ id: 1, status: '已发布' }),
      article({ id: 2, status: '草稿' }),
      article({ id: 3, status: '已删除' }),
      article({ id: 4, status: '未审核' }),
    ]
    expect(selectVisibleArticles(list).map((a) => a.id)).toEqual([1])
  })

  it('关键词同时匹配标题、摘要、作者与标签，且大小写不敏感', () => {
    const list = [
      article({ id: 1, title: 'React 入门' }),
      article({ id: 2, summary: '关于 useHook 的实践' }),
      article({ id: 3, authorName: '阿义有问题' }),
      article({ id: 4, tags: ['TypeScript'] }),
      article({ id: 5, title: '无关内容' }),
    ]
    expect(selectVisibleArticles(list, 'react').map((a) => a.id)).toEqual([1])
    expect(selectVisibleArticles(list, 'usehook').map((a) => a.id)).toEqual([2])
    expect(selectVisibleArticles(list, '阿义').map((a) => a.id)).toEqual([3])
    expect(selectVisibleArticles(list, 'typescript').map((a) => a.id)).toEqual([4])
    expect(selectVisibleArticles(list, '不存在')).toEqual([])
  })

  it('空关键词返回全部公开文章', () => {
    const list = [article({ id: 1 }), article({ id: 2 })]
    expect(selectVisibleArticles(list, '').map((a) => a.id)).toEqual([1, 2])
    expect(selectVisibleArticles(list, '   ').map((a) => a.id)).toEqual([1, 2])
  })

  it('筛选时不会把草稿纳入关键词结果', () => {
    const list = [
      article({ id: 1, status: '已发布', title: 'react' }),
      article({ id: 2, status: '草稿', title: 'react' }),
    ]
    expect(selectVisibleArticles(list, 'react').map((a) => a.id)).toEqual([1])
  })

  it('matchesKeyword 对缺字段的文章安全', () => {
    expect(matchesKeyword({ id: 1 }, '任意')).toBe(false)
    expect(matchesKeyword({ id: 1 }, '')).toBe(true)
  })

  it('只统计当前登录用户自己的未公开文章', () => {
    const list = [
      article({ id: 1, userId: 7, status: '草稿' }),
      article({ id: 2, userId: 7, status: '已删除' }),
      article({ id: 3, userId: 8, status: '草稿' }),
      article({ id: 4, userId: 7, status: '已发布' }),
    ]
    expect(countOwnUnpublished(list, 7)).toBe(2)
    expect(countOwnUnpublished(list, 8)).toBe(1)
    expect(countOwnUnpublished(list, null)).toBe(0)
    expect(countOwnUnpublished(list)).toBe(0)
  })

  it('isPublished / isDraft 只认同对应状态', () => {
    expect(isPublished(article({ status: '已发布' }))).toBe(true)
    expect(isPublished(article({ status: '草稿' }))).toBe(false)
    expect(isDraft(article({ status: '草稿' }))).toBe(true)
    expect(isDraft(article({ status: '已发布' }))).toBe(false)
    expect(isDraft(article({ status: '已删除' }))).toBe(false)
  })

  it('filterByStatus 支持全部/草稿/已发布三档', () => {
    const list = [
      article({ id: 1, status: '已发布' }),
      article({ id: 2, status: '草稿' }),
      article({ id: 3, status: '已删除' }),
    ]
    expect(filterByStatus(list, 'all').map((a) => a.id)).toEqual([1, 2, 3])
    expect(filterByStatus(list, 'published').map((a) => a.id)).toEqual([1])
    expect(filterByStatus(list, 'draft').map((a) => a.id)).toEqual([2])
    // 默认档位为全部
    expect(filterByStatus(list).map((a) => a.id)).toEqual([1, 2, 3])
  })

  it('statusTagType 把状态中文名映射到标签样式', () => {
    expect(statusTagType('已发布')).toBe('success')
    expect(statusTagType('草稿')).toBe('warning')
    expect(statusTagType('已删除')).toBe('danger')
    expect(statusTagType('未审核')).toBe('info')
    expect(statusTagType(undefined)).toBe('info')
  })
})
