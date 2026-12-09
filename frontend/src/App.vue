<script setup>
import { useRouter } from 'vue-router'
import api from './api'
import { auth, clearLogin, roleNames } from './auth'

const router = useRouter()

async function logout() {
  try {
    await api.post('/auth/logout')
  } catch (e) {
    // ignore, we log out on this side anyway
  }
  clearLogin()
  router.push('/login')
}
</script>

<template>
  <header class="topbar">
    <div class="brand">💙 CareCircle</div>
    <div v-if="auth.user" class="who">
      <span>{{ auth.user.fullName }}</span>
      <span class="role-tag">{{ roleNames[auth.user.role] }}</span>
      <button class="small secondary" @click="logout">Log out</button>
    </div>
  </header>
  <main class="page">
    <router-view />
  </main>
  <footer class="footer">
    CareCircle tracks and shares health data. It does not diagnose conditions or replace medical advice.
  </footer>
</template>
