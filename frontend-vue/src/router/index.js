import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import { getSession } from '../services/session'

const routes = [
  {
    path: '/',
    name: 'home',
    component: HomeView,
    meta: { title: 'InsightFlow CTI — Inteligência de dados a partir das suas planilhas' },
  },
  {
    path: '/login',
    name: 'login',
    // carregada sob demanda: mantém o bundle da landing enxuto
    component: () => import('../views/LoginView.vue'),
    meta: { title: 'Entrar — InsightFlow CTI' },
  },
  {
    path: '/demo',
    name: 'demo',
    component: () => import('../views/DemoView.vue'),
    meta: { title: 'Demonstração — InsightFlow CTI' },
  },
  {
    path: '/cadastro',
    name: 'cadastro',
    component: () => import('../views/CadastroView.vue'),
    meta: { title: 'Solicitar conta — InsightFlow CTI' },
  },
  {
    path: '/upload',
    name: 'upload',
    // painel carregado sob demanda: a landing nao paga o custo do Chart.js
    component: () => import('../views/UploadView.vue'),
    meta: { title: 'Enviar planilha — InsightFlow CTI' },
  },
  {
    path: '/dashboard',
    name: 'dashboard',
    component: () => import('../views/DashboardView.vue'),
    meta: { title: 'Dashboard — InsightFlow CTI' },
  },
  {
    path: '/relatorios',
    name: 'relatorios',
    component: () => import('../views/RelatoriosView.vue'),
    meta: { title: 'Relatórios — InsightFlow CTI' },
  },
  {
    path: '/usuarios',
    name: 'usuarios',
    component: () => import('../views/UsuariosView.vue'),
    meta: { title: 'Usuários — InsightFlow CTI', perfil: 'ADMIN' },
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/',
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth', top: 88 }
    return { top: 0 }
  },
})

router.afterEach((to) => {
  document.title = to.meta?.title ?? 'InsightFlow CTI'
})

router.beforeEach((to) => {
  const session = getSession()
  if (['upload', 'dashboard', 'relatorios', 'usuarios'].includes(to.name) && !session) {
    return { name: 'login' }
  }
  // Rota com perfil exigido (meta.perfil): o consultor volta para o dashboard.
  // Isso só esconde a tela; a API recusa com 403 de qualquer forma.
  if (to.meta.perfil && session?.perfil !== to.meta.perfil) {
    return { name: 'dashboard' }
  }
})

export default router
