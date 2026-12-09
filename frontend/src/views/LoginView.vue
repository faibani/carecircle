<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import api, { errorText } from '../api'
import { saveLogin, homeFor } from '../auth'

const router = useRouter()
const role = ref('PATIENT')
const email = ref('')
const password = ref('')
const error = ref('')

const roles = [
  { value: 'PATIENT', label: 'Patient', icon: '🧑' },
  { value: 'DOCTOR', label: 'Doctor', icon: '🩺' },
  { value: 'NURSE', label: 'Nurse', icon: '💉' },
  { value: 'CAREGIVER', label: 'Caregiver', icon: '🤝' },
  { value: 'ADMIN', label: 'Admin', icon: '🛠️' }
]

// demo accounts, click one to fill in the form
const demos = [
  { role: 'PATIENT', email: 'patient@demo.com', password: 'demo123' },
  { role: 'DOCTOR', email: 'doctor@demo.com', password: 'demo123' },
  { role: 'NURSE', email: 'nurse@demo.com', password: 'demo123' },
  { role: 'CAREGIVER', email: 'caregiver@demo.com', password: 'demo123' },
  { role: 'ADMIN', email: 'admin@carecircle.com', password: 'admin123' }
]

function useDemo(d) {
  role.value = d.role
  email.value = d.email
  password.value = d.password
}

async function login() {
  error.value = ''
  try {
    const res = await api.post('/auth/login', {
      email: email.value,
      password: password.value,
      role: role.value
    })
    saveLogin(res.data)
    router.push(homeFor(res.data.user.role))
  } catch (e) {
    error.value = errorText(e)
  }
}
</script>

<template>
  <div class="auth-box">
    <div class="card">
      <h1>Log in</h1>
      <label>I am a...</label>
      <div class="role-picker">
        <button v-for="r in roles" :key="r.value" type="button"
                :class="{ active: role === r.value }" @click="role = r.value">
          <span class="icon">{{ r.icon }}</span>{{ r.label }}
        </button>
      </div>

      <div class="field">
        <label>Email</label>
        <input v-model="email" type="email" placeholder="you@example.com" @keyup.enter="login" />
      </div>
      <div class="field">
        <label>Password</label>
        <input v-model="password" type="password" @keyup.enter="login" />
      </div>

      <div v-if="error" class="error">{{ error }}</div>
      <button @click="login">Log in</button>
      <p class="muted">New here? <router-link class="link" to="/register">Create an account</router-link></p>
    </div>

    <div class="card demo-list">
      <h2>Demo accounts</h2>
      <p class="muted">Click one to fill in the form, then press Log in.</p>
      <button v-for="d in demos" :key="d.email" class="small secondary" @click="useDemo(d)">
        {{ d.role.toLowerCase() }}
      </button>
    </div>
  </div>
</template>
