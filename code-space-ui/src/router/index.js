import { createRouter, createWebHashHistory } from 'vue-router'

const router = createRouter({
  history: createWebHashHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      redirect: '/layout/articleHome',
    },
    {
      path: '/userLogin',
      name: 'UserLogin',
      component: () => import('@/views/login/UserLogin.vue'),
    },
    {
      path: '/layout',
      name: 'Layout',
      redirect: '/layout/articleHome',
      component: () => import('@/layouts/DefaultLayout.vue'),
      children: [
        {
          path: 'articleHome',
          name: 'ArticleHome',
          component: () => import('@/views/article/ArticleHome.vue'),
        },
        {
          // 全部用户的公开文章（公开可访问，无需登录）
          path: 'articles',
          name: 'ArticleList',
          component: () => import('@/views/article/ArticleList.vue'),
        },
        {
          path: 'articlePublish',
          name: 'ArticlePublish',
          component: () => import('@/views/article/ArticlePublish.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: '/article/:articleId',
          name: 'ArticleDetail',
          component: () => import('@/views/article/ArticleDetail.vue'),
        },
        {
          path: '/user/userInfoDetaile',
          name: 'UserInfoDetaile',
          component: () => import('@/views/user/Profile.vue'),
          meta: { requiresAuth: true },
          children: [
            {
              path: '/user/userIntroduce',
              name: 'UserIntroduce',
              component: () => import('@/views/user/UserIntroduce.vue'),
              meta: { requiresAuth: true },
            },
          ],
        },
        {
          path: 'message',
          name: 'Message',
          component: () => import('@/views/user/UserMessage.vue'),
          meta: { title: '聊天室', requiresAuth: true },
        },
        {
          path: 'customerService',
          name: 'CustomerService',
          component: () => import('@/views/customerService/CustomerChat.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: 'monitor/cache',
          name: 'CacheMonitor',
          component: () => import('@/views/monitor/CacheMonitor.vue'),
          meta: { title: '缓存监控', requiresAuth: true, roles: ['admin'] },
        },
        {
          // 绝对路径子路由：URL 仍是 /userCenter，但换进 DefaultLayout 外壳，
          // 与其他导航页共用 app-main + 页脚 + 入场动画，切页时外层不会突变。
          path: '/userCenter',
          name: 'UserCenter',
          component: () => import('@/views/user/UserCenter.vue'),
          // 默认落在"动态概览"，直接打开 /userCenter 不再显示空内容区
          redirect: { name: 'UserActivities' },
          meta: { requiresAuth: true },
          children: [
            {
              path: 'activities',
              name: 'UserActivities',
              component: () => import('@/views/user/UserActivities.vue'),
              meta: { requiresAuth: true },
            },
            {
              path: 'articles',
              name: 'UserArticles',
              component: () => import('@/views/user/UserArticles.vue'),
              meta: { requiresAuth: true },
            },
            {
              path: 'collections',
              name: 'UserCollections',
              component: () => import('@/views/user/UserCollections.vue'),
              meta: { requiresAuth: true },
            },
            {
              path: 'comments',
              name: 'UserComments',
              component: () => import('@/views/user/UserComments.vue'),
              meta: { requiresAuth: true },
            },
            {
              path: 'messages',
              name: 'UserMessages',
              component: () => import('@/views/user/UserMessages.vue'),
              meta: { requiresAuth: true },
            },
          ],
        },
      ],
    },
  ],
})

router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('authorization')
  const requiresAuth = to.matched.some((record) => record.meta?.requiresAuth)

  if (!token && requiresAuth) {
    next({
      path: '/userLogin',
      query: { redirect: to.fullPath },
    })
    return
  }

  if (token && to.path === '/userLogin') {
    next('/layout/articleHome')
    return
  }

  next()
})

export default router
