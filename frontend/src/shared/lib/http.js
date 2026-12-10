import axios from 'axios'
import {queryClient} from "@/app/queryClient.js";
import {router} from "@/app/router.js";

const GENERIC_MESSAGE = '요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.';
const NETWORK_MESSAGE = '서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.'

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

function handleUnauthorized() {
  queryClient.clear()
  if (router.state.location.pathname !== '/login') {
    queryClient.clear()
    router.navigate('/login', {replace: true})
  }
}

function toApiError(error) {
  if (!error.response) {
    return new ApiError(0, null, NETWORK_MESSAGE, error)
  }

  const {status, data} = error.response

  if (data && typeof data.code === 'string') {
    return new ApiError(status, data.code, data.detail ?? GENERIC_MESSAGE, error)
  }
  return new ApiError(status, null, GENERIC_MESSAGE, error)

}

http.interceptors.response.use(
  (response) => response,
  (error) => {
    const apiError = toApiError(error)

    if (apiError.code === 'UNAUTHORIZED') {
      handleUnauthorized()
    }
    return Promise.reject(apiError)
  }
)

