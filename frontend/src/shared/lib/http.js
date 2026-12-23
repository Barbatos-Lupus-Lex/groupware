import axios from 'axios'
import { queryClient } from '@/app/queryClient.js'

export const meKey = ['me']

const GENERIC_MESSAGE = '요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.';
const NETWORK_MESSAGE = '서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.'
const LOGIN_CHECK_MESSAGES = {
  UNAUTHORIZED: '로그인이 만료되어 처리하지 못했습니다. 로그인한 뒤 다시 시도해 주세요.',
  CSRF_TOKEN_INVALID: '요청을 처리하지 못했습니다. 다시 시도해 주세요.',
}

export class ApiError extends Error {
  constructor(status, code, message, cause) {
    super(message, {cause});
    this.name = 'ApiError'
    this.status = status
    this.code = code
  }
}

export const http = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

function checkLoginAgain(failedUrl) {
  const loggedInBefore = queryClient.getQueryData(meKey) !== undefined
  if (loggedInBefore && failedUrl !== '/me') {
    queryClient.invalidateQueries({ queryKey: meKey })
  }
}

function toApiError(error) {
  if (!error.response) {
    return new ApiError(0, null, NETWORK_MESSAGE, error)
  }

  const {status, data} = error.response

  if (data && typeof data.code === 'string') {
    const message = LOGIN_CHECK_MESSAGES[data.code] ?? data.detail ?? GENERIC_MESSAGE
    return new ApiError(status, data.code, message, error)
  }
  return new ApiError(status, null, GENERIC_MESSAGE, error)

}

http.interceptors.response.use(
  (response) => response,
  (error) => {
    const apiError = toApiError(error)

    if (LOGIN_CHECK_MESSAGES[apiError.code]) {
      checkLoginAgain(error.config.url)
    }
    return Promise.reject(apiError)
  }
)
