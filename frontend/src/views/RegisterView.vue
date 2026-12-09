<script setup>
import { ref } from 'vue'
import api, { errorText } from '../api'

const role = ref('PATIENT')
const fullName = ref('')
const email = ref('')
const password = ref('')
const licenseNumber = ref('')
const error = ref('')
const message = ref('')

const roles = [
  { value: 'PATIENT', label: 'Patient', icon: '🧑' },
  { value: 'DOCTOR', label: 'Doctor', icon: '🩺' },
  { value: 'NURSE', label: 'Nurse', icon: '💉' },
  { value: 'CAREGIVER', label: 'Caregiver', icon: '🤝' }
]

async function register() {
  error.value = ''
  message.value = ''
  try {
    const res = await api.post('/auth/register', {
      fullName: fullName.value,
      email: email.value,
      password: password.value,
      role: role.value,
      licenseNumber: licenseNumber.value
    })
    message.value = res.data.message
    fullName.value = ''
    email.value = ''
    password.value = ''
    licenseNumber.value = ''
  } catch (e) {
    error.value = errorText(e)
  }
}
</script>

<template>
  <div class="auth-box">
    <div class="card">
      <h1>Create an account</h1>
      <label>I am a...</label>
      <div class="role-picker">
        <button v-for="r in roles" :key="r.value" type="button"
                :class="{ active: role === r.value }" @click="role = r.value">
          <span class="icon">{{ r.icon }}</span>{{ r.label }}
        </button>
      </div>

      <div class="field">
        <label>Full name</label>
        <input v-model="fullName" />
      </div>
      <div class="field">
        <label>Email</label>
        <input v-model="email" type="email" />
      </div>
      <div class="field">
        <label>Password (at least 6 characters)</label>
        <input v-model="password" type="password" />
      </div>
      <div v-if="role === 'DOCTOR' || role === 'NURSE'" class="field">
        <label>License number</label>
        <input v-model="licenseNumber" />
        <p class="muted">An administrator checks your license before you can log in.</p>
      </div>

      <div v-if="error" class="error">{{ error }}</div>
      <div v-if="message" class="success">{{ message }}</div>
      <button @click="register">Create account</button>
      <p class="muted">Already have an account? <router-link class="link" to="/login">Log in</router-link></p>
    </div>
  </div>
</template>
