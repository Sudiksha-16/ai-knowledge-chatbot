import axios from 'axios';

const baseURL = import.meta.env.VITE_API_BASE_URL || '';

const http = axios.create({
  baseURL,
  timeout: 45000,
  headers: {
    'Content-Type': 'application/json'
  }
});

export function extractApiError(error) {
  if (error.response) {
    const status = error.response.status;
    const data = error.response.data;
    const serverMessage = data && data.message ? data.message : null;
    if (status === 429) {
      return serverMessage || 'Rate limit exceeded. Please wait before sending more requests.';
    }
    if (status === 403) {
      return serverMessage || 'Your daily AI usage budget has been reached.';
    }
    if (status === 400) {
      return serverMessage || 'Invalid request. Please check your message.';
    }
    if (status === 404) {
      return serverMessage || 'Requested conversation was not found.';
    }
    if (status === 502 || status === 503) {
      return serverMessage || 'The AI service is currently unavailable. Please try again shortly.';
    }
    return serverMessage || `Server error (${status}).`;
  }
  if (error.request) {
    return 'Network error: Unable to reach the backend server.';
  }
  return error.message || 'An unexpected error occurred.';
}

export const apiClient = {
  async getHealth() {
    const { data } = await http.get('/api/health');
    return data;
  },

  async listConversations() {
    const { data } = await http.get('/api/conversations');
    return data;
  },

  async createConversation() {
    const { data } = await http.post('/api/conversations');
    return data;
  },

  async getConversation(conversationId) {
    const { data } = await http.get(`/api/conversations/${conversationId}`);
    return data;
  },

  async deleteConversation(conversationId) {
    const { data } = await http.delete(`/api/conversations/${conversationId}`);
    return data;
  },

  async sendMessage({ conversationId, message, mode }) {
    const payload = { message, mode };
    if (conversationId) {
      payload.conversationId = conversationId;
    }
    const { data } = await http.post('/api/chat', payload);
    return data;
  },

  async getUsage() {
    const { data } = await http.get('/api/usage');
    return data;
  },

  async runExperimentComparison() {
    const { data } = await http.post('/api/experiments/compare');
    return data;
  }
};
