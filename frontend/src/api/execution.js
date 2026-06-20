import request from './request'

export function triggerExecution(data) {
  return request({ url: '/executions/trigger', method: 'post', data })
}

export function listExecutions(params) {
  return request({ url: '/executions', method: 'get', params })
}

export function getExecutionDetail(id) {
  return request({ url: `/executions/${id}`, method: 'get' })
}

export function getExecutionTasks(id) {
  return request({ url: `/executions/${id}/tasks`, method: 'get' })
}

export function getExecutionLogs(id) {
  return request({ url: `/executions/${id}/logs`, method: 'get' })
}

export function getTaskLogs(taskExecutionId, params) {
  return request({ url: `/executions/task/${taskExecutionId}/logs`, method: 'get', params })
}

export function cancelExecution(id) {
  return request({ url: `/executions/${id}/cancel`, method: 'post' })
}
