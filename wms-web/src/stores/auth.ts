import { defineStore } from 'pinia'
import request from '@/utils/request'

interface AuthState {
  token: string
  refreshToken: string
  username: string
  realName: string
  roles: string[]
  permissions: string[]
}

export const useAuthStore = defineStore('auth', {
  state: (): AuthState => ({
    token: localStorage.getItem('token') || '',
    refreshToken: localStorage.getItem('refreshToken') || '',
    username: localStorage.getItem('username') || '',
    realName: localStorage.getItem('realName') || '',
    roles: JSON.parse(localStorage.getItem('roles') || '[]'),
    permissions: JSON.parse(localStorage.getItem('permissions') || '[]'),
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
  },

  actions: {
    async login(username: string, password: string) {
      const data: any = await request.post('/api/auth/login', { username, password })
      this.token = data.token
      this.refreshToken = data.refreshToken
      this.username = data.username
      this.realName = data.realName
      this.roles = data.roles || []
      this.permissions = data.permissions || []

      localStorage.setItem('token', data.token)
      localStorage.setItem('refreshToken', data.refreshToken)
      localStorage.setItem('username', data.username)
      localStorage.setItem('realName', data.realName)
      localStorage.setItem('roles', JSON.stringify(data.roles || []))
      localStorage.setItem('permissions', JSON.stringify(data.permissions || []))

      return data
    },

    logout() {
      this.token = ''
      this.refreshToken = ''
      this.username = ''
      this.realName = ''
      this.roles = []
      this.permissions = []

      localStorage.removeItem('token')
      localStorage.removeItem('refreshToken')
      localStorage.removeItem('username')
      localStorage.removeItem('realName')
      localStorage.removeItem('roles')
      localStorage.removeItem('permissions')
    },
  },
})
