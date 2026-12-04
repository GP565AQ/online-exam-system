import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', component: () => import('../views/Login.vue'), meta: { public: true } },
  {
    path: '/', component: () => import('../views/Layout.vue'), redirect: '/dashboard',
    children: [
      { path: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '首页' } },
      { path: 'questions', component: () => import('../views/QuestionManage.vue'), meta: { title: '题目管理', roles: ['ADMIN', 'TEACHER'] } },
      { path: 'papers', component: () => import('../views/PaperManage.vue'), meta: { title: '试卷管理', roles: ['ADMIN', 'TEACHER'] } },
      { path: 'exams', component: () => import('../views/ExamList.vue'), meta: { title: '在线考试' } },
      { path: 'exam/:recordId', component: () => import('../views/ExamTaking.vue'), meta: { title: '正在考试' } },
      { path: 'result/:recordId', component: () => import('../views/ExamResult.vue'), meta: { title: '考试成绩' } },
      { path: 'scores', component: () => import('../views/ScoreQuery.vue'), meta: { title: '成绩查询' } },
      { path: 'wrong-questions', component: () => import('../views/WrongQuestion.vue'), meta: { title: '错题本' } },
      { path: 'statistics', component: () => import('../views/Statistics.vue'), meta: { title: '数据统计', roles: ['ADMIN', 'TEACHER'] } },
      { path: 'users', component: () => import('../views/UserManage.vue'), meta: { title: '用户管理', roles: ['ADMIN', 'TEACHER'] } }
    ]
  }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  if (!to.meta.public && !token) return next('/login')
  if (to.meta.roles) {
    const role = localStorage.getItem('role')
    if (!to.meta.roles.includes(role)) return next('/dashboard')
  }
  next()
})

export default router
