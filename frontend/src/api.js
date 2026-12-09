import axios from 'axios'
import { auth, clearLogin } from './auth'

// All calls go to /api (Vite passes them to Spring Boot)
const api = axios.create({ baseURL: '/api' })

// add the login token to every request
api.interceptors.request.use(function (config) {
  if (auth.token) {
    config.headers.Authorization = 'Bearer ' + auth.token
  }
  return config
})

// if the server says "not logged in", go back to the login page
api.interceptors.response.use(
  function (response) {
    return response
  },
  function (error) {
    if (error.response && error.response.status === 401 && auth.token) {
      clearLogin()
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

// Turns an error into a message we can show on screen
export function errorText(error) {
  if (error.response && error.response.data && error.response.data.message) {
    return error.response.data.message
  }
  return 'Could not reach the server. Is the backend running?'
}

export default api
