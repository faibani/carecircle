<script setup>
import { ref } from 'vue'
import { auth } from '../auth'
import PatientDashboard from '../components/PatientDashboard.vue'
import ReadingsTab from '../components/ReadingsTab.vue'
import MealsTab from '../components/MealsTab.vue'
import MedicationsTab from '../components/MedicationsTab.vue'
import SharingTab from '../components/SharingTab.vue'

const tab = ref('dashboard')
const tabs = [
  { id: 'dashboard', label: 'Dashboard' },
  { id: 'readings', label: 'Blood sugar' },
  { id: 'meals', label: 'Meals' },
  { id: 'medications', label: 'Medication' },
  { id: 'sharing', label: 'Sharing & privacy' }
]
</script>

<template>
  <h1>Hello, {{ auth.user.fullName }}</h1>
  <div class="tabs">
    <button v-for="t in tabs" :key="t.id" :class="{ active: tab === t.id }" @click="tab = t.id">
      {{ t.label }}
    </button>
  </div>

  <PatientDashboard v-if="tab === 'dashboard'" />
  <ReadingsTab v-if="tab === 'readings'" />
  <MealsTab v-if="tab === 'meals'" />
  <MedicationsTab v-if="tab === 'medications'" />
  <SharingTab v-if="tab === 'sharing'" />
</template>
