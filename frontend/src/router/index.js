import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    component: () => import('@/layout/AdminLayout.vue'),
    redirect: '/orders',
    children: [
      {
        path: 'orders',
        name: 'Orders',
        component: () => import('@/views/order/OrderList.vue'),
        meta: { title: '订单管理' }
      },
      {
        path: 'tickets',
        name: 'Tickets',
        component: () => import('@/views/ticket/TicketList.vue'),
        meta: { title: '工单管理' }
      },
      {
        path: 'chat/sessions',
        name: 'ChatSessions',
        component: () => import('@/views/chat/SessionList.vue'),
        meta: { title: '会话列表' }
      },
      {
        path: 'chat/agent/:sessionId',
        name: 'AgentChat',
        component: () => import('@/views/chat/AgentChat.vue'),
        meta: { title: '人工接管' }
      }
    ]
  },
  // 模拟用户端聊天页（独立路由）
  {
    path: '/user-chat',
    name: 'UserChat',
    component: () => import('@/views/chat/UserChat.vue'),
    meta: { title: '用户聊天' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
