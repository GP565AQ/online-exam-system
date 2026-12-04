import request from '../utils/request'

export const authApi = {
  login: data => request.post('/auth/login', data),
  register: data => request.post('/auth/register', data),
  users: () => request.get('/auth/users'),
  createUser: data => request.post('/auth/users', data),
  updateUser: data => request.put('/auth/users', data),
  updateAttemptLimit: (id, limit) => request.put(`/auth/users/${id}/attempt-limit`, null, { params: { limit } })
}
export const questionApi = {
  page: params => request.get('/questions', { params }),
  detail: id => request.get(`/questions/${id}`),
  create: data => request.post('/questions', data),
  update: data => request.put('/questions', data),
  remove: id => request.delete(`/questions/${id}`),
  import: file => {
    const fd = new FormData(); fd.append('file', file)
    return request.post('/questions/import', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
  },
  categories: () => request.get('/questions/categories'),
  createCategory: params => request.post('/questions/categories', null, { params })
}
export const paperApi = {
  page: params => request.get('/papers', { params }),
  detail: id => request.get(`/papers/${id}`),
  create: data => request.post('/papers', data),
  remove: id => request.delete(`/papers/${id}`),
  status: (id, status) => request.put(`/papers/${id}/status`, null, { params: { status } }),
  questions: id => request.get(`/papers/${id}/questions`)
}
export const examApi = {
  start: paperId => request.post(`/exams/start/${paperId}`),
  attempts: paperId => request.get(`/exams/attempts/${paperId}`),
  saveAnswer: (recordId, data) => request.post(`/exams/${recordId}/answer`, data),
  submit: data => request.post('/exams/submit', data),
  result: recordId => request.get(`/exams/${recordId}/result`),
  records: () => request.get('/exams/records')
}
export const wrongQuestionApi = {
  page: params => request.get('/wrong-questions', { params }),
  summary: studentId => request.get('/wrong-questions/summary', { params: { studentId } })
}
export const statsApi = {
  overview: () => request.get('/statistics/overview'),
  records: params => request.get('/statistics/records', { params })
}
