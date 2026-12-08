import request from '@/utils/request'

export const orderApi = {
  list: (params) => request.get('/orders', { params }),
  getById: (id) => request.get(`/orders/${id}`),
  create: (data) => request.post('/orders', data),
  update: (id, data) => request.put(`/orders/${id}`, data),
  delete: (id) => request.delete(`/orders/${id}`),
  transition: (id, status) => request.post(`/orders/${id}/transition`, { status }),
  applyRefund: (id, reason) => request.post(`/orders/${id}/refund`, { reason })
}
