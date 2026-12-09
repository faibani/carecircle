// Current date and time in the format the datetime-local input needs
export function nowForInput() {
  const d = new Date()
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset())
  return d.toISOString().slice(0, 16)
}

// "2026-11-24T08:30:00" -> readable local text
export function formatTime(text) {
  if (!text) return ''
  return new Date(text).toLocaleString([], {
    year: 'numeric', month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit'
  })
}

export function statusLabel(status) {
  if (status === 'HIGH') return 'High'
  if (status === 'LOW') return 'Low'
  if (status === 'IN_RANGE') return 'In range'
  return ''
}

export function statusClass(status) {
  if (status === 'HIGH') return 'badge high'
  if (status === 'LOW') return 'badge low'
  return 'badge ok'
}
