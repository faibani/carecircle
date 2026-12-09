<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import api, { errorText } from '../api'
import { formatTime, } from '../utils'
import { roleNames } from '../auth'

const shares = ref([])
const views = ref([])
const email = ref('')
const canSeeReadings = ref(true)
const canSeeMeals = ref(true)
const canSeeMedication = ref(true)
const error = ref('')
const message = ref('')
let timer = null

async function load() {
  try {
    const res = await api.get('/patient/shares')
    shares.value = res.data
    const viewRes = await api.get('/patient/views')
    views.value = viewRes.data
  } catch (e) {
    // keep old data
  }
}

async function invite() {
  error.value = ''
  message.value = ''
  try {
    await api.post('/patient/shares', {
      email: email.value,
      canSeeReadings: canSeeReadings.value,
      canSeeMeals: canSeeMeals.value,
      canSeeMedication: canSeeMedication.value
    })
    message.value = 'Invite sent. It stays pending until they accept.'
    email.value = ''
    load()
  } catch (e) {
    error.value = errorText(e)
  }
}

// called when a checkbox in the table is clicked
async function savePermissions(share) {
  try {
    await api.put('/patient/shares/' + share.id, {
      canSeeReadings: share.canSeeReadings,
      canSeeMeals: share.canSeeMeals,
      canSeeMedication: share.canSeeMedication
    })
  } catch (e) {
    error.value = errorText(e)
    load()
  }
}

async function revoke(share) {
  if (!confirm('Take back access for ' + share.inviteeEmail + '?')) return
  await api.post('/patient/shares/' + share.id + '/revoke')
  load()
}

function statusText(status) {
  if (status === 'PENDING') return 'Pending'
  if (status === 'ACCEPTED') return 'Active'
  if (status === 'DECLINED') return 'Declined'
  return 'Revoked'
}

function statusBadge(status) {
  if (status === 'ACCEPTED') return 'badge ok'
  if (status === 'PENDING') return 'badge low'
  return 'badge gray'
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
  <div class="card">
    <h2>Invite a doctor, nurse or caregiver</h2>
    <p class="muted">They need a CareCircle account with the same email. Choose what they are allowed to see.</p>
    <div class="field">
      <label>Their email</label>
      <input v-model="email" type="email" placeholder="doctor@example.com" />
    </div>
    <div class="checks">
      <label><input type="checkbox" v-model="canSeeReadings" /> Blood sugar readings</label>
      <label><input type="checkbox" v-model="canSeeMeals" /> Meals</label>
      <label><input type="checkbox" v-model="canSeeMedication" /> Medication</label>
    </div>
    <button @click="invite">Send invite</button>
    <div v-if="error" class="error">{{ error }}</div>
    <div v-if="message" class="success">{{ message }}</div>
  </div>

  <div class="card">
    <h2>People with access</h2>
    <div v-if="shares.length === 0" class="empty">You have not invited anyone yet.</div>
    <div v-else class="scroll">
      <table>
        <thead>
          <tr><th>Person</th><th>Status</th><th>Readings</th><th>Meals</th><th>Medication</th><th></th></tr>
        </thead>
        <tbody>
          <tr v-for="s in shares" :key="s.id">
            <td>
              {{ s.inviteeName || s.inviteeEmail }}
              <div class="muted">{{ s.inviteeRole ? roleNames[s.inviteeRole] : s.inviteeEmail }}</div>
            </td>
            <td><span :class="statusBadge(s.status)">{{ statusText(s.status) }}</span></td>
            <td><input type="checkbox" v-model="s.canSeeReadings" :disabled="s.status === 'REVOKED' || s.status === 'DECLINED'" @change="savePermissions(s)" /></td>
            <td><input type="checkbox" v-model="s.canSeeMeals" :disabled="s.status === 'REVOKED' || s.status === 'DECLINED'" @change="savePermissions(s)" /></td>
            <td><input type="checkbox" v-model="s.canSeeMedication" :disabled="s.status === 'REVOKED' || s.status === 'DECLINED'" @change="savePermissions(s)" /></td>
            <td>
              <button v-if="s.status === 'PENDING' || s.status === 'ACCEPTED'" class="small danger" @click="revoke(s)">
                {{ s.status === 'PENDING' ? 'Cancel' : 'Revoke' }}
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>

  <div class="card">
    <h2>Who viewed my records</h2>
    <div v-if="views.length === 0" class="empty">Nobody has opened your records yet.</div>
    <div v-else class="scroll">
      <table>
        <thead><tr><th>Person</th><th>Role</th><th>When</th></tr></thead>
        <tbody>
          <tr v-for="v in views" :key="v.id">
            <td>{{ v.viewerName }}</td>
            <td>{{ roleNames[v.viewerRole] }}</td>
            <td>{{ formatTime(v.viewedAt) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
