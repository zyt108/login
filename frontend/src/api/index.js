import request from './request'

export const authApi = {
  register: (data) => request.post('/auth/register', data),
  login: (data) => request.post('/auth/login', data),
  me: () => request.get('/auth/me'),
  updateProfile: (data) => request.put('/auth/me', data),
  changePassword: (data) => request.put('/auth/password', data),
  forgotPassword: (data) => request.post('/auth/forgot-password', data),
  resetPassword: (data) => request.post('/auth/reset-password', data)
}

export const merchantApi = {
  register: (data) => request.post('/merchants/register', data),
  login: (data) => request.post('/merchants/login', data),
  me: () => request.get('/merchants/me'),
  orders: (params) => request.get('/merchants/orders', { params }),
  orderDetail: (id) => request.get(`/merchants/orders/${id}`),
  orderLogistics: (id) => request.get(`/merchants/orders/${id}/logistics`),
  shipOrder: (id, data) => request.post(`/merchants/orders/${id}/ship`, data),
  exportOrders: async (params) => {
    const { default: axios } = await import('axios')
    const { useAuthStore } = await import('../stores/auth')
    const auth = useAuthStore()
    const response = await axios.get('/api/v1/merchants/orders/export', {
      params,
      responseType: 'blob',
      headers: auth.token ? { Authorization: `Bearer ${auth.token}` } : {}
    })
    return response.data
  },
  stats: () => request.get('/merchants/stats'),
  afterSales: (params) => request.get('/merchants/after-sales', { params }),
  processAfterSale: (id, status, reply) => request.put(`/merchants/after-sales/${id}`, null, { params: { status, reply } }),
  products: (params) => request.get('/merchants/products', { params }),
  createProduct: (data) => request.post('/merchants/products', data),
  updateProduct: (id, data) => request.put(`/merchants/products/${id}`, data),
  removeProduct: (id) => request.delete(`/merchants/products/${id}`),
  adminList: (params) => request.get('/merchants/admin', { params }),
  approve: (id) => request.put(`/merchants/admin/${id}/approve`),
  reject: (id, reason) => request.put(`/merchants/admin/${id}/reject`, null, { params: { reason } })
}

export const categoryApi = {
  list: () => request.get('/categories'),
  detail: (id) => request.get(`/categories/${id}`),
  create: (data) => request.post('/categories', data),
  update: (id, data) => request.put(`/categories/${id}`, data),
  remove: (id) => request.delete(`/categories/${id}`)
}

export const productApi = {
  list: (params) => request.get('/products', { params }),
  detail: (id) => request.get(`/products/${id}`),
  search: (params) => request.get('/products/search', { params }),
  create: (data) => request.post('/products', data),
  update: (id, data) => request.put(`/products/${id}`, data),
  remove: (id) => request.delete(`/products/${id}`)
}

export const cartApi = {
  get: () => request.get('/cart'),
  add: (data) => request.post('/cart/items', data),
  update: (itemId, data) => request.put(`/cart/items/${itemId}`, data),
  remove: (itemId) => request.delete(`/cart/items/${itemId}`),
  clear: () => request.delete('/cart')
}

export const orderApi = {
  list: (params) => request.get('/orders', { params }),
  adminList: (params) => request.get('/orders/admin', { params }),
  adminDetail: (id) => request.get(`/orders/admin/${id}`),
  detail: (id) => request.get(`/orders/${id}`),
  create: (data) => request.post('/orders', data),
  pay: (id, data) => request.post(`/orders/${id}/pay`, data),
  confirmPay: (id, data) => request.post(`/orders/${id}/pay/confirm`, data),
  paymentCallback: (data) => request.post('/payments/callback', data),
  wechatSimulateNotify: (transactionId) => request.post('/payments/wechat/simulate-notify', {
    transactionId,
    signature: 'simulated-signature'
  }),
  ship: (id, data) => request.post(`/orders/${id}/ship`, data),
  logistics: (id) => request.get(`/orders/${id}/logistics`),
  adminLogistics: (id) => request.get(`/orders/admin/${id}/logistics`),
  cancel: (id) => request.post(`/orders/${id}/cancel`),
  confirm: (id) => request.post(`/orders/${id}/confirm`),
  exportAdmin: async (params) => {
    const { default: axios } = await import('axios')
    const { useAuthStore } = await import('../stores/auth')
    const auth = useAuthStore()
    const response = await axios.get('/api/v1/orders/admin/export', {
      params,
      responseType: 'blob',
      headers: auth.token ? { Authorization: `Bearer ${auth.token}` } : {}
    })
    return response.data
  }
}

export const addressApi = {
  list: () => request.get('/addresses'),
  detail: (id) => request.get(`/addresses/${id}`),
  default: () => request.get('/addresses/default'),
  create: (data) => request.post('/addresses', data),
  update: (id, data) => request.put(`/addresses/${id}`, data),
  remove: (id) => request.delete(`/addresses/${id}`)
}

export const bannerApi = {
  list: (all = false) => request.get('/banners', { params: { all } }),
  detail: (id) => request.get(`/banners/${id}`),
  create: (data) => request.post('/banners', data),
  update: (id, data) => request.put(`/banners/${id}`, data),
  remove: (id) => request.delete(`/banners/${id}`)
}

export const couponApi = {
  list: (params) => request.get('/coupons', { params: { ...params, all: params?.all || false } }),
  available: () => request.get('/coupons/available'),
  my: () => request.get('/coupons/my'),
  claim: (id) => request.post(`/coupons/${id}/claim`),
  detail: (id) => request.get(`/coupons/${id}`),
  create: (data) => request.post('/coupons', data),
  update: (id, data) => request.put(`/coupons/${id}`, data),
  remove: (id) => request.delete(`/coupons/${id}`)
}

export const reviewApi = {
  productReviews: (productId, params) => request.get(`/reviews/product/${productId}`, { params }),
  userReviews: (params) => request.get('/reviews/user', { params }),
  create: (data) => request.post('/reviews', data),
  remove: (id) => request.delete(`/reviews/${id}`)
}

export const afterSaleApi = {
  userList: (params) => request.get('/after-sales/user', { params }),
  adminList: (params) => request.get('/after-sales/admin', { params }),
  detail: (id) => request.get(`/after-sales/${id}`),
  create: (data) => request.post('/after-sales', data),
  process: (id, status, reply) => request.put(`/after-sales/admin/${id}`, null, { params: { status, reply } })
}

export const notificationApi = {
  list: (params) => request.get('/notifications', { params }),
  unreadCount: () => request.get('/notifications/unread-count'),
  markRead: (id) => request.put(`/notifications/${id}/read`),
  markAllRead: () => request.put('/notifications/read-all')
}

export const adminApi = {
  stats: () => request.get('/admin/stats'),
  users: (params) => request.get('/admin/users', { params }),
  disableUser: (id) => request.put(`/admin/users/${id}/disable`),
  enableUser: (id) => request.put(`/admin/users/${id}/enable`)
}

export const uploadApi = {
  image: async (file) => {
    const formData = new FormData()
    formData.append('file', file)
    const { default: axios } = await import('axios')
    const { useAuthStore } = await import('../stores/auth')
    const auth = useAuthStore()
    const response = await axios.post('/api/v1/uploads', formData, {
      headers: auth.token ? { Authorization: `Bearer ${auth.token}` } : {}
    })
    const body = response.data
    if (body && body.code && body.code !== 200 && body.code !== 201) {
      throw new Error(body.message || '上传失败')
    }
    return body
  }
}
