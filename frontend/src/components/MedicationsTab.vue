<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import api, { errorText } from '../api'
import { nowForInput, formatTime } from '../utils'

const medications = ref([])
const name = ref('')
const dose = ref('')
const time = ref(nowForInput())
const error = ref('')
let timer = null

async function load() {
  try {
    const res = await api.get('/patient/medications')
    medications.value = res.data
  } catch (e) {
    // keep old list
  }
}

async function save() {
  error.value = ''
  try {
    await api.post('/patient/medications', { name: name.value, dose: dose.value, time: time.value })
    name.value = ''
    dose.value = ''
    time.value = nowForInput()
    load()
  } catch (e) {
    error.value = errorText(e)
  }
}

async function remove(id) {
  if (!confirm('Delete this entry?')) return
  await api.delete('/patient/medications/' + id)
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
    <h2>Log medication taken</h2>
    <div class="row">
      <div class="field">
        <label>Medication</label>
        <input v-model="name" placeholder="e.g. Metformin" />
      </div>
      <div class="field">
        <label>Dose</label>
        <input v-model="dose" placeholder="e.g. 500 mg" />
      </div>
      <div class="field">
        <label>Date and time</label>
        <input v-model="time" type="datetime-local" />
      </div>
      <div class="field" style="flex: 0"><button @click="save">Save</button></div>
    </div>
    <div v-if="error" class="error">{{ error }}</div>
  </div>

  <div class="card">
    <h2>Medication history</h2>
    <div v-if="medications.length === 0" class="empty">Nothing logged yet.</div>
    <div v-else class="scroll">
      <table>
        <thead><tr><th>When</th><th>Medication</th><th>Dose</th><th></th></tr></thead>
        <tbody>
          <tr v-for="m in medications" :key="m.id">
            <td>{{ formatTime(m.takenTime) }}</td>
            <td>{{ m.name }}</td>
            <td>{{ m.dose }}</td>
            <td><button class="small danger" @click="remove(m.id)">Delete</button></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
