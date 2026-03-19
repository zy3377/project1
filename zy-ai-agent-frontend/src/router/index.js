import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('../views/Home.vue'),
    meta: {
      title: '首页 - AI超级智能体应用平台',
      description: 'AI智能体应用平台提供AI编程问答助手、AI超级智能体和企业智能文档助手服务，满足您的各种AI对话需求'
    }
  },
  {
    path: '/super-agent',
    name: 'SuperAgent',
    component: () => import('../views/SuperAgent.vue'),
    meta: {
      title: 'AI超级智能体 - AI超级智能体应用平台',
      description: 'AI超级智能体是智能体应用平台的全能助手，能解答各类专业问题，提供精准建议和解决方案'
    }
  },
  {
    path: '/document-assistant',
    name: 'DocumentAssistant',
    component: () => import('../views/DocumentAssistant.vue'),
    meta: {
      title: '企业智能文档助手 - AI超级智能体应用平台',
      description: '企业智能文档助手是超级智能体应用平台的专业文档查询助手，帮您快速检索和总结企业文档'
    }
  },
  {
    path: '/document-manager',
    name: 'DocumentManager',
    component: () => import('../views/DocumentManager.vue'),
    meta: {
      title: '文档管理 - 超级智能体应用平台',
      description: '文档管理是智能体应用平台的文档上传和管理功能，支持文档上传、下载、删除等操作'
    }
  },
  {
    path: '/programming-qa',
    name: 'ProgrammingQa',
    component: () => import('../views/ProgrammingQa.vue'),
    meta: {
      title: '编程问答助手 - 超级智能体应用平台',
      description: '编程问答助手是智能体应用平台的专业编程咨询工具，帮你解答各类编程基础问题'
    }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  if (to.meta.title) {
    document.title = to.meta.title
  }
  next()
})

export default router
