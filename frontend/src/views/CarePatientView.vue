<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import api, { errorText } from '../api'
import { auth } from '../auth'
import { formatTime, statusLabel, statusClass } from '../utils'

const route = useRoute()
const patientId = route.params.id
const data = ref(null)
const error = ref('')
const planError = ref('')
const planMessage = ref('')
let timer = null

// plan form
const targetLow = ref('')
const targetHigh = ref('')
const dailyCarbLimit = ref('')
const notes = ref('')
let formFilled = false

async function load() {
  try {
    const res = await api.get('/care/patients/' + patientId)
    data.value = res.data
    error.value = ''
    // fill the form with the current plan only the first time (so refresh does not erase typing)
    if (!formFilled) {
      formFilled = true
      if (res.data.plan) {
        targetLow.value = res.data.plan.targetLow
        targetHigh.value = res.data.plan.targetHigh
        dailyCarbLimit.value = res.data.plan.dailyCarbLimit
        notes.value = res.data.plan.notes
      } else {
        targetLow.value = 4
        targetHigh.value = 8
        dailyCarbLimit.value = 180
      }
    }
  } catch (e) {
    error.value = errorText(e)
  }
}

async function savePlan() {
  planError.value = ''
  planMessage.value = ''
  try {
    await api.post('/care/patients/' + patientId + '/plan', {
      targetLow: targetLow.value,
      targetHigh: targetHigh.value,
      dailyCarbLimit: dailyCarbLimit.value,
      notes: notes.value
    })
    planMessage.value = 'Plan saved. The patient can see it now.'
    load()
  } catch (e) {
    planError.value = errorText(e)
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
  <router-link class="link" to="/care">&larr; Back to my patients</router-link>

  <div v-if="error" class="error" style="margin-top: 12px">{{ error }}</div>

  <div v-if="data">
    <h1 style="margin-top: 12px">{{ data.patientName }}</h1>
    <p class="muted">
      Shared with you:
      <span class="badge" :class="data.canSeeReadings ? 'ok' : 'gray'">Readings</span>
      <span class="badge" :class="data.canSeeMeals ? 'ok' : 'gray'">Meals</span>
      <span class="badge" :class="data.canSeeMedication ? 'ok' : 'gray'">Medication</span>
    </p>

    <div class="card" v-if="data.summary && data.summary.count > 0">
      <h2>30-day summary</h2>
      <div class="grid">
        <div><div class="muted">Readings</div><div class="big">{{ data.summary.count }}</div></div>
        <div><div class="muted">Average</div><div class="big">{{ data.summary.average }}</div></div>
        <div><div class="muted">Lowest / Highest</div><div class="big">{{ data.summary.min }} / {{ data.summary.max }}</div></div>
        <div><div class="muted">In range</div><div class="big">{{ data.summary.inRangePercent }}%</div></div>
        <div><div class="muted">High / Low readings</div><div class="big">{{ data.summary.highCount }} / {{ data.summary.lowCount }}</div></div>
        <div v-if="data.summary.avgDailyCarbs"><div class="muted">Avg daily carbs</div><div class="big">{{ data.summary.avgDailyCarbs }} g</div></div>
      </div>
    </div>

    <div class="card">
      <h2>Care plan</h2>
      <div v-if="data.plan">
        <p>
          <b>Target:</b> {{ data.plan.targetLow }} - {{ data.plan.targetHigh }} mmol/L &nbsp;|&nbsp;
          <b>Daily carbs:</b> {{ data.plan.dailyCarbLimit }} g
        </p>
        <p v-if="data.plan.notes">{{ data.plan.notes }}</p>
        <p class="muted">Set by {{ data.plan.doctorName }} on {{ formatTime(data.plan.createdAt) }}</p>
      </div>
      <div v-else class="empty">No plan has been written yet.</div>

      <div v-if="auth.user.role === 'DOCTOR'" style="margin-top: 12px; border-top: 1px solid #e2e8f0; padding-top: 12px">
        <h2>{{ data.plan ? 'Edit plan (the old one is kept in history)' : 'Write a plan' }}</h2>
        <div class="row">
          <div class="field"><label>Lowest target (mmol/L)</label><input v-model="targetLow" type="number" step="0.1" /></div>
          <div class="field"><label>Highest target (mmol/L)</label><input v-model="targetHigh" type="number" step="0.1" /></div>
          <div class="field"><label>Daily carb limit (g)</label><input v-model="dailyCarbLimit" type="number" /></div>
        </div>
        <div class="field"><label>Health and diet notes</label><textarea v-model="notes"></textarea></div>
        <button @click="savePlan">Save plan</button>
        <div v-if="planError" class="error">{{ planError }}</div>
        <div v-if="planMessage" class="success">{{ planMessage }}</div>
      </div>
      <p v-else class="muted">Only doctors can write or change plans.</p>
    </div>

    <div class="card" v-if="data.planHistory.length > 1">
      <h2>Plan history</h2>
      <div class="scroll">
        <table>
          <thead><tr><th>Date</th><th>Doctor</th><th>Range</th><th>Carb limit</th><th>Notes</th></tr></thead>
          <tbody>
            <tr v-for="p in data.planHistory" :key="p.id">
              <td>{{ formatTime(p.createdAt) }}</td>
              <td>{{ p.doctorName }}</td>
              <td>{{ p.targetLow }} - {{ p.targetHigh }}</td>
              <td>{{ p.dailyCarbLimit }} g</td>
              <td>{{ p.notes }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div class="card">
      <h2>Blood sugar readings</h2>
      <div v-if="!data.canSeeReadings" class="empty">The patient has not shared readings with you.</div>
      <div v-else-if="data.readings.length === 0" class="empty">No readings yet.</div>
      <div v-else class="scroll">
        <table>
          <thead><tr><th>When</th><th>mmol/L</th><th>Status</th><th>Note</th></tr></thead>
          <tbody>
            <tr v-for="r in data.readings" :key="r.id">
              <td>{{ formatTime(r.readingTime) }}</td>
              <td>{{ r.glucose }}</td>
              <td><span :class="statusClass(r.status)">{{ statusLabel(r.status) }}</span></td>
              <td>{{ r.note }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div class="card">
      <h2>Meals</h2>
      <div v-if="!data.canSeeMeals" class="empty">The patient has not shared meals with you.</div>
      <div v-else-if="data.meals.length === 0" class="empty">No meals yet.</div>
      <div v-else class="scroll">
        <table>
          <thead><tr><th>When</th><th>Meal</th><th>Carbs</th></tr></thead>
          <tbody>
            <tr v-for="m in data.meals" :key="m.id">
              <td>{{ formatTime(m.mealTime) }}</td>
              <td>{{ m.description }}</td>
              <td>{{ m.carbs }} g</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <div class="card">
      <h2>Medication</h2>
      <div v-if="!data.canSeeMedication" class="empty">The patient has not shared medication with you.</div>
      <div v-else-if="data.medications.length === 0" class="empty">Nothing logged yet.</div>
      <div v-else class="scroll">
        <table>
          <thead><tr><th>When</th><th>Medication</th><th>Dose</th></tr></thead>
          <tbody>
            <tr v-for="m in data.medications" :key="m.id">
              <td>{{ formatTime(m.takenTime) }}</td>
              <td>{{ m.name }}</td>
              <td>{{ m.dose }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>
