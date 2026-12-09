<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import api, { errorText } from '../api'
import { auth, roleNames } from '../auth'
import { formatTime } from '../utils'

const users = ref([])
const error = ref('')
let timer = null

async function load() {
  try {
    users.value = (await api.get('/admin/users')).data
  } catch (e) {
    error.value = errorText(e)
  }
}

async function verify(user) {
  await api.post('/admin/users/' + user.id + '/verify')
  load()
}

async function toggleActive(user) {
  error.value = ''
  try {
    await api.post('/admin/users/' + user.id + '/toggle-active')
    load()
  } catch (e) {
    error.value = errorText(e)
  }
}

onMounted(function () {
  load()
  timer = setInterval(load, 10000)
})
onUnmounted(function () {
  clearInterval(timer)
})
</script>

<template>
  <h1>Administration</h1>
  <p class="muted">Verify doctors and nurses before they can log in, and switch accounts on or off.</p>
  <div v-if="error" class="error">{{ error }}</div>

  <div class="card">
    <h2>All accounts ({{ users.length }})</h2>
    <div class="scroll">
      <table>
        <thead>
          <tr><th>Name</th><th>Email</th><th>Role</th><th>License</th><th>Created</th><th>Status</th><th></th></tr>
        </thead>
        <tbody>
          <tr v-for="u in users" :key="u.id">
            <td>{{ u.fullName }}</td>
            <td>{{ u.email }}</td>
            <td>{{ roleNames[u.role] }}</td>
            <td>{{ u.licenseNumber }}</td>
            <td>{{ formatTime(u.createdAt) }}</td>
            <td>
              <span v-if="!u.verified" class="badge low">Needs verification</span>
              <span v-else-if="!u.active" class="badge gray">Deactivated</span>
              <span v-else class="badge ok">Active</span>
            </td>
            <td>
              <button v-if="!u.verified" class="small good" @click="verify(u)">Verify</button>
              <button v-if="u.id !== auth.user.id" class="small secondary" @click="toggleActive(u)">
                {{ u.active ? 'Deactivate' : 'Activate' }}
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
