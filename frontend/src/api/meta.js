import request from './request'

export function getTaskTypes() {
  return request({ url: '/meta/task-types', method: 'get' })
}
