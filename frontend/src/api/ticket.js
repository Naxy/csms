import request from '@/utils/request'

export const ticketApi = {
  list: (params) => request.get('/tickets', { params }),
  getById: (id) => request.get(`/tickets/${id}`),
  create: (data) => request.post('/tickets', data),
  assign: (id, agentId, agentName) => request.post(`/tickets/${id}/assign`, { agentId, agentName }),
  resolve: (id, resolution) => request.post(`/tickets/${id}/resolve`, { resolution }),
  close: (id) => request.post(`/tickets/${id}/close`),
  updateStatus: (id, status) => request.put(`/tickets/${id}/status`, { status })
}
