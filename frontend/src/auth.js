import { reactive } from 'vue'

// Who is logged in. Saved in localStorage so a page refresh keeps you logged in.
export const auth = reactive({
  token: localStorage.getItem('token') || '',
  user: JSON.parse(localStorage.getItem('user') || 'null')
})

export function saveLogin(data) {
  auth.token = data.token
  auth.user = data.user
  localStorage.setItem('token', data.token)
  localStorage.setItem('user', JSON.stringify(data.user))
}

export function clearLogin() {
  auth.token = ''
  auth.user = null
  localStorage.removeItem('token')
  localStorage.removeItem('user')
}

// The first page each role sees after logging in
export function homeFor(role) {
  if (role === 'PATIENT') return '/patient'
  if (role === 'ADMIN') return '/admin'
  return '/care'
}

export const roleNames = {
  PATIENT: 'Patient',
  DOCTOR: 'Doctor',
  NURSE: 'Nurse',
  CAREGIVER: 'Caregiver',
  ADMIN: 'Admin'
}
