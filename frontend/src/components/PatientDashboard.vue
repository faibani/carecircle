<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import api from '../api'
import { formatTime, statusLabel, statusClass } from '../utils'

const data = ref(null)
const history = ref([])
let timer = null

async function load() {
  try {
    const res = await api.get('/patient/dashboard')
    data.value = res.data
    const planRes = await api.get('/patient/plan')
    history.value = planRes.data.history
  } catch (e) {
    // keep showing the old data
  }
}

function carbPercent() {
  if (!data.value || !data.value.carbLimit) return 0
  return Math.min(100, (data.value.carbsToday / data.value.carbLimit) * 100)
}

onMounted(function () {
  load()
  timer = setInterval(load, 10000)   // refresh every 10 seconds
})
onUnmounted(function () {
  clearInterval(timer)
})
</script>

<template>
  <div v-if="data">
    <div class="grid">
      <div class="card">
        <div class="muted">Latest reading</div>
        <div v-if="data.latest">
          <div class="big">{{ data.latest.glucose }} <span class="muted">mmol/L</span></div>
          <span :class="statusClass(data.latest.status)">{{ statusLabel(data.latest.status) }}</span>
          <div class="muted">{{ formatTime(data.latest.readingTime) }}</div>
        </div>
        <div v-else class="empty">No readings yet</div>
      </div>

      <div class="card">
        <div class="muted">Today's readings</div>
        <div class="big">{{ data.inRangeToday }} / {{ data.readingsToday }}</div>
        <div class="muted">in range ({{ data.low }} - {{ data.high }} mmol/L)</div>
      </div>

      <div class="card">
        <div class="muted">Today's carbs</div>
        <div class="big">{{ data.carbsToday }} g</div>
        <div v-if="data.carbLimit">
          <div class="bar"><div :class="{ over: data.carbsToday > data.carbLimit }" :style="{ width: carbPercent() + '%' }"></div></div>
          <div class="muted">limit {{ data.carbLimit }} g</div>
        </div>
        <div v-else class="muted">No carb limit set yet</div>
      </div>
    </div>

    <div class="card" style="margin-top: 16px">
      <h2>My care plan</h2>
      <div v-if="data.plan">
        <p>
          <b>Target blood sugar:</b> {{ data.plan.targetLow }} - {{ data.plan.targetHigh }} mmol/L<br />
          <b>Daily carb limit:</b> {{ data.plan.dailyCarbLimit }} g
        </p>
        <p v-if="data.plan.notes"><b>Notes:</b> {{ data.plan.notes }}</p>
        <p class="muted">Set by {{ data.plan.doctorName }} on {{ formatTime(data.plan.createdAt) }}</p>
      </div>
      <div v-else class="empty">
        No plan yet. Share your records with a doctor (Sharing &amp; privacy tab) and they can write one for you.
        Until then the app uses a default range of {{ data.low }} - {{ data.high }} mmol/L.
      </div>
    </div>

    <div class="card" v-if="data.summary && data.summary.count > 0">
      <h2>Last 30 days</h2>
      <div class="grid">
        <div><div class="muted">Readings</div><div class="big">{{ data.summary.count }}</div></div>
        <div><div class="muted">Average</div><div class="big">{{ data.summary.average }}</div></div>
        <div><div class="muted">Lowest / Highest</div><div class="big">{{ data.summary.min }} / {{ data.summary.max }}</div></div>
        <div><div class="muted">In range</div><div class="big">{{ data.summary.inRangePercent }}%</div></div>
      </div>
    </div>

    <div class="card" v-if="history.length > 1">
      <h2>Plan history</h2>
      <div class="scroll">
        <table>
          <thead><tr><th>Date</th><th>Doctor</th><th>Range</th><th>Carb limit</th><th>Notes</th></tr></thead>
          <tbody>
            <tr v-for="p in history" :key="p.id">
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
  </div>
  <div v-else class="empty">Loading...</div>
</template>
