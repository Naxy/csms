import request from '@/utils/request'

export const chatApi = {
  listSessions: (params) => request.get('/chat/sessions', { params }),
  getSession: (sessionId) => request.get(`/chat/sessions/${sessionId}`),
  getMessages: (sessionId) => request.get(`/chat/sessions/${sessionId}/messages`),
  takeOver: (sessionId, agentId, agentName) =>
    request.post(`/chat/sessions/${sessionId}/take-over`, { agentId, agentName }),
  releaseToAI: (sessionId) => request.post(`/chat/sessions/${sessionId}/release`),
  closeSession: (sessionId) => request.post(`/chat/sessions/${sessionId}/close`),
  markRead: (sessionId) => request.post(`/chat/sessions/${sessionId}/read`)
}
