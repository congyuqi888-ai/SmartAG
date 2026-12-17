const BASE_URL = ''

export async function authFetch(url, options = {}) {
  const token = localStorage.getItem('token')

  const headers = {
    ...(options.headers || {}),
    'Content-Type': 'application/json'
  }

  // 和 axios 拦截器保持一致；本项目后端 JwtAuthenticationFilter 只认
  // Authorization: Bearer <token>，因此这里两种都带上，避免 AI 接口 401
  if (token) {
    headers.token = token
    headers.Authorization = `Bearer ${token}`
  }

  const response = await fetch(BASE_URL + url, {
    ...options,
    headers
  })

  // 统一处理 401（模拟 axios 响应拦截器）
  if (response.status === 401) {
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    window.dispatchEvent(new Event('auth-expired'))
    throw new Error('未登录或登录已过期')
  }

  return response
}
