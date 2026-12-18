import { apiClient } from './apiClient';

export const authService = {
  login: (payload) => apiClient.post('/auth/login', payload).then((r) => r.data),
  register: (payload) => apiClient.post('/auth/register', payload).then((r) => r.data),
  logout: (refreshToken) => apiClient.post('/auth/logout', { refreshToken }),
};

export const userService = {
  getMe: () => apiClient.get('/users/me').then((r) => r.data),
  list: (params) => apiClient.get('/users', { params }).then((r) => r.data),
  create: (payload) => apiClient.post('/users', payload).then((r) => r.data),
  updateStatus: (id, active) => apiClient.patch(`/users/${id}/status`, { active }).then((r) => r.data),
};

export const collectionService = {
  list: (params) => apiClient.get('/collection-points', { params }).then((r) => r.data),
  create: (payload) => apiClient.post('/collection-points', payload).then((r) => r.data),
  assignManager: (id, managerId) =>
    apiClient.patch(`/collection-points/${id}/manager`, { managerId }).then((r) => r.data),
  updateStatus: (id, active) =>
    apiClient.patch(`/collection-points/${id}/status`, { active }).then((r) => r.data),
};

export const donationService = {
  list: (params) => apiClient.get('/donations', { params }).then((r) => r.data),
  create: (payload) => apiClient.post('/donations', payload).then((r) => r.data),
};

export const inventoryService = {
  listCategories: () => apiClient.get('/item-categories').then((r) => r.data),
  listStocks: (params) => apiClient.get('/inventory', { params }).then((r) => r.data),
  listEvents: (stockId, params) => apiClient.get(`/inventory/${stockId}/events`, { params }).then((r) => r.data),
  markDamaged: (stockId, payload) =>
    apiClient.post(`/inventory/${stockId}/mark-damaged`, payload).then((r) => r.data),
};

export const shelterService = {
  list: (params) => apiClient.get('/shelters', { params }).then((r) => r.data),
  create: (payload) => apiClient.post('/shelters', payload).then((r) => r.data),
  assignManager: (id, managerId) =>
    apiClient.patch(`/shelters/${id}/manager`, { managerId }).then((r) => r.data),
  updateStatus: (id, active) =>
    apiClient.patch(`/shelters/${id}/status`, { active }).then((r) => r.data),
};

export const requestService = {
  list: (params) => apiClient.get('/shelter-requests', { params }).then((r) => r.data),
  create: (payload) => apiClient.post('/shelter-requests', payload).then((r) => r.data),
  cancel: (id) => apiClient.post(`/shelter-requests/${id}/cancel`).then((r) => r.data),
};

export const matchingService = {
  findCandidates: (requestId, maxDistanceKm = 50) =>
    apiClient
      .get(`/matching/requests/${requestId}/candidates`, { params: { maxDistanceKm } })
      .then((r) => r.data),
};

export const allocationService = {
  autoAllocate: (requestId, maxDistanceKm = 50) =>
    apiClient
      .post(`/allocations/requests/${requestId}/auto-allocate`, null, { params: { maxDistanceKm } })
      .then((r) => r.data),
  cancel: (allocationId) => apiClient.post(`/allocations/${allocationId}/cancel`).then((r) => r.data),
  list: (params) => apiClient.get('/allocations', { params }).then((r) => r.data),
};

export const deliveryService = {
  list: (params) => apiClient.get('/deliveries', { params }).then((r) => r.data),
  claim: (taskId) => apiClient.post(`/deliveries/${taskId}/claim`).then((r) => r.data),
  unclaim: (taskId) => apiClient.post(`/deliveries/${taskId}/unclaim`).then((r) => r.data),
  fail: (taskId, confirmationNotes) =>
    apiClient.post(`/deliveries/${taskId}/fail`, { confirmationNotes }).then((r) => r.data),
  pickup: (taskId) => apiClient.post(`/deliveries/${taskId}/pickup`).then((r) => r.data),
  inTransit: (taskId) => apiClient.post(`/deliveries/${taskId}/in-transit`).then((r) => r.data),
  deliver: (taskId) => apiClient.post(`/deliveries/${taskId}/deliver`).then((r) => r.data),
  confirm: (taskId, confirmationNotes) =>
    apiClient.post(`/deliveries/${taskId}/confirm`, { confirmationNotes }).then((r) => r.data),
};

export const notificationService = {
  list: (params) => apiClient.get('/notifications', { params }).then((r) => r.data),
  unreadCount: () => apiClient.get('/notifications/unread-count').then((r) => r.data),
  markRead: (id) => apiClient.patch(`/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => apiClient.post('/notifications/read-all'),
};

export const adminService = {
  getOverview: () => apiClient.get('/admin/overview').then((r) => r.data),
};
