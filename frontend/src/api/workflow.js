import request from './request'

export function listWorkflows(params) {
  return request({ url: '/workflows', method: 'get', params })
}

export function getWorkflowDetail(id) {
  return request({ url: `/workflows/${id}`, method: 'get' })
}

export function saveWorkflow(data) {
  if (data.id) {
    return request({ url: `/workflows/${data.id}`, method: 'put', data })
  }
  return request({ url: '/workflows', method: 'post', data })
}

export function deleteWorkflow(id) {
  return request({ url: `/workflows/${id}`, method: 'delete' })
}

export function publishWorkflow(id) {
  return request({ url: `/workflows/${id}/publish`, method: 'post' })
}
