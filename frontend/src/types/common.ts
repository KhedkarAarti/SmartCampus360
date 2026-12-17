export interface ApiError {
  status: number
  message: string
  path?: string
  timestamp?: string
  fieldErrors?: Record<string, string>
}

export interface PageResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  size: number
  number: number
  first: boolean
  last: boolean
}

export interface ActuatorHealthResponse {
  status: string
  components?: Record<
    string,
    {
      status: string
      details?: Record<string, unknown>
    }
  >
}
