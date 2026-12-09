import { createRouter, createWebHistory } from 'vue-router'
import { auth, homeFor } from './auth'
import LoginView from './views/LoginView.vue'
import RegisterView from './views/RegisterView.vue'
import PatientView from './views/PatientView.vue'
import CareHomeView from './views/CareHomeView.vue'
import CarePatientView from './views/CarePatientView.vue'
import AdminView from './views/AdminView.vue'

const careRoles = ['DOCTOR', 'NURSE', 'CAREGIVER']

const routes = [
  { path: '/', redirect: '/login' },
  { path: '/login', component: LoginView },
  { path: '/register', component: RegisterView },
  { path: '/patient', component: PatientView, meta: { roles: ['PATIENT'] } },
  { path: '/care', component: CareHomeView, meta: { roles: careRoles } },
  { path: '/care/patient/:id', component: CarePatientView, meta: { roles: careRoles } },
  { path: '/admin', component: AdminView, meta: { roles: ['ADMIN'] } },
  { path: '/:pathMatch(.*)*', redirect: '/login' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// Pages with meta.roles need a login and the right role
router.beforeEach(function (to) {
  const allowed = to.meta.roles
  if (!allowed) return true
  if (!auth.user) return '/login'
  if (!allowed.includes(auth.user.role)) return homeFor(auth.user.role)
  return true
})

export default router
