import { createRouter, createWebHashHistory } from 'vue-router'
import Layout from '@/layout/index.vue'

const routes = [
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '概览', icon: 'icon-dashboard' }
      },
      {
        path: 'workflows',
        name: 'Workflows',
        component: () => import('@/views/workflow/list.vue'),
        meta: { title: '任务编排', icon: 'icon-graph' }
      },
      {
        path: 'workflows/editor/:id?',
        name: 'WorkflowEditor',
        component: () => import('@/views/workflow/editor.vue'),
        meta: { title: 'DAG编辑器', hidden: true }
      },
      {
        path: 'executions',
        name: 'Executions',
        component: () => import('@/views/execution/list.vue'),
        meta: { title: '执行监控', icon: 'icon-play-circle' }
      },
      {
        path: 'executions/:id',
        name: 'ExecutionDetail',
        component: () => import('@/views/execution/detail.vue'),
        meta: { title: '执行详情', hidden: true }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const title = to.meta?.title
  if (title) {
    document.title = `${title} | 分布式任务编排引擎`
  }
  next()
})

export default router
