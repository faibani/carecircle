<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import api, { errorText } from '../api'
import { auth, roleNames } from '../auth'
import { formatTime, statusLabel, statusClass } from '../utils'

const invites = ref([])
const patients = ref([])
const alerts = ref([])
const error = ref('')
let timer = null

async function load() {
  try {
    invites.value = (await api.get('/care/invites')).data
    patients.value = (await api.get('/care/patients')).data
    alerts.value = (await api.get('/care/alerts')).data
  } catch (e) {
    // keep old data
  }
}

async function answer(invite, action) {
  error.value = ''
  try {
    await api.post('/care/invites/' + invite.id + '/' + action)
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
  <h1>Welcome, {{ auth.user.fullName }} ({{ roleNames[auth.user.role] }})</h1>
  <div v-if="error" class="error">{{ error }}</div>

  <div class="card" v-if="invites.length > 0">
    <h2>Invites waiting for you</h2>
    <div v-for="i in invites" :key="i.id" class="row" style="margin-bottom: 10px">
      <div style="flex: 1">
        <b>{{ i.patientName }}</b> wants to share their records with you.
        <div class="muted">
          Would allow:
          <span v-if="i.canSeeReadings">readings </span>
          <span v-if="i.canSeeMeals">meals </span>
          <span v-if="i.canSeeMedication">medication</span>
        </div>
      </div>
      <button class="good small" @click="answer(i, 'accept')">Accept</button>
      <button class="secondary small" @click="answer(i, 'decline')">Decline</button>
    </div>
  </div>

  <div class="card" v-if="auth.user.role === 'CAREGIVER'">
    <h2>Alerts</h2>
    <div v-if="alerts.length === 0" class="empty">No alerts. You are told when a reading is outside the range.</div>
    <div v-for="a in alerts" :key="a.id" class="alert-item">
      {{ a.message }}
      <div class="muted">{{ formatTime(a.createdAt) }} - email {{ a.emailSent ? 'sent' : 'not sent (see console)' }}</div>
    </div>
  </div>

  <div class="card">
    <h2>My patients</h2>
    <div v-if="patients.length === 0" class="empty">
      No patients yet. A patient has to invite you using your email, and you accept the invite above.
    </div>
    <div class="scroll" v-else>
      <table>
        <thead><tr><th>Patient</th><th>Latest reading</th><th>Can see</th><th></th></tr></thead>
        <tbody>
          <tr v-for="p in patients" :key="p.patientId">
            <td><b>{{ p.patientName }}</b></td>
            <td>
              <span v-if="p.latest">
                {{ p.latest.glucose }} mmol/L
                <span :class="statusClass(p.latest.status)">{{ statusLabel(p.latest.status) }}</span>
                <div class="muted">{{ formatTime(p.latest.readingTime) }}</div>
              </span>
              <span v-else class="muted">{{ p.canSeeReadings ? 'No readings yet' : 'Not shared' }}</span>
            </td>
            <td class="muted">
              <span v-if="p.canSeeReadings">readings </span>
              <span v-if="p.canSeeMeals">meals </span>
              <span v-if="p.canSeeMedication">medication</span>
            </td>
            <td><router-link class="link" :to="'/care/patient/' + p.patientId">Open</router-link></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
