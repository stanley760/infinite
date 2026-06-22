import { get, post } from './request'

export interface LoginParam {
  username: string
  password: string
}

export interface AuthSession {
  username: string
  password: string
}

export const authApi = {
  /** Check if current session is valid */
  check() {
    return post<AuthSession>('/auth/check')
  },

  /** Login with username and password */
  login(params: LoginParam) {
    return post<AuthSession>('/auth/login', null, params)
  },

  /** Logout current session */
  logout() {
    return post('/auth/logout')
  },
}
