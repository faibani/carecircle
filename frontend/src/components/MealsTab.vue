<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import api, { errorText } from '../api'
import { nowForInput, formatTime } from '../utils'

const meals = ref([])
const description = ref('')
const carbs = ref('')
const time = ref(nowForInput())
const error = ref('')
let timer = null

async function load() {
  try {
    const res = await api.get('/patient/meals')
    meals.value = res.data
  } catch (e) {
    // keep old list
  }
}

async function save() {
  error.value = ''
  try {
    await api.post('/patient/meals', { description: description.value, carbs: carbs.value, time: time.value })
    description.value = ''
    carbs.value = ''
    time.value = nowForInput()
    load()
  } catch (e) {
    error.value = errorText(e)
  }
}

async function remove(id) {
  if (!confirm('Delete this meal?')) return
  await api.delete('/patient/meals/' + id)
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
    <h2>Add a meal</h2>
    <div class="row">
      <div class="field">
        <label>What did you eat?</label>
        <input v-model="description" placeholder="e.g. Rice and chicken" />
      </div>
      <div class="field">
        <label>Carbs (grams)</label>
        <input v-model="carbs" type="number" min="0" />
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
    <h2>Meal history</h2>
    <div v-if="meals.length === 0" class="empty">No meals yet.</div>
    <div v-else class="scroll">
      <table>
        <thead><tr><th>When</th><th>Meal</th><th>Carbs</th><th></th></tr></thead>
        <tbody>
          <tr v-for="m in meals" :key="m.id">
            <td>{{ formatTime(m.mealTime) }}</td>
            <td>{{ m.description }}</td>
            <td>{{ m.carbs }} g</td>
            <td><button class="small danger" @click="remove(m.id)">Delete</button></td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
