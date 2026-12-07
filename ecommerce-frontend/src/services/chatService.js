import api from './api';
export const chatService = {
  send: (messages) => api.post('/chat', { messages }).then((r) => r.data),
};
