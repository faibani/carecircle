<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import api, { errorText } from '../api'
import { nowForInput, formatTime, statusLabel, statusClass } from '../utils'

const readings = ref([])
const glucose = ref('')
const time = ref(nowForInput())
const note = ref('')
const error = ref('')
let timer = null

async function load() {
  try {
    const res = await api.get('/patient/readings')
    readings.value = res.data
  } catch (e) {
    // keep old list
  }
}

async function save() {
  error.value = ''
  try {
    await api.post('/patient/readings', { glucose: glucose.value, time: time.value, note: note.value })
    glucose.value = ''
    note.value = ''
    time.value = nowForInput()
    load()
  } catch (e) {
    error.value = errorText(e)
  }
}

async function remove(id) {
  if (!confirm('Delete this reading?')) return
  await api.delete('/patient/readings/' + id)
  load()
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
    <h2>Add a blood sugar reading</h2>
    <div class="row">
      <div class="field">
        <label>Blood sugar (mmol/L)</label>
        <input v-model="glucose" type="number" step="0.1" placeholder="e.g. 6.5" />
      </div>
      <div class="field">
        <label>Date and time</label>
        <input v-model="time" type="datetime-local" />
      </div>
      <div class="field">
        <label>Note (optional)</label>
        <input v-model="note" placeholder="e.g. before breakfast" />
      </div>
      <div class="field" style="flex: 0"><button @click="save">Save</button></div>
    </div>
    <div v-if="error" class="error">{{ error }}</div>
  </div>

  <div class="card">
    <h2>History (newest first)</h2>
    <div v-if="readings.length === 0" class="empty">No readings yet.</div>
    <div v-else class="scroll">
      <table>
        <thead><tr><th>When</th><th>mmol/L</th><th>Status</th><th>Note</th><th></th></tr></thead>
        <tbody>
          <tr v-for="r in readings" :key="r.id">
            <td>{{ formatTime(r.readingTime) }}</td>
            <td>{{ r.glucose }}</td>
            <td><span :class="statusClass(r.status)">{{ statusLabel(r.status) }}</span></td>
            <td>{{ r.note }}</td>
            <td><button class="small danger" @click="remove(r.id)">Delete</button></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
