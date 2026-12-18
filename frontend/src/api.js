const BASE = '/api';

async function request(path, options = {}) {
  const res = await fetch(`${BASE}${path}`, {
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
    ...options,
  });
  if (!res.ok) {
    let msg = `Request failed (${res.status})`;
    try {
      const err = await res.json();
      if (err?.message) msg = err.message;
    } catch {
      // ignore json parse failure
    }
    throw new Error(msg);
  }
  const text = await res.text();
  return text ? JSON.parse(text) : null;
}

export const api = {
  // Rosters
  listRosters: () => request('/rosters'),
  getRoster: (id) => request(`/rosters/${id}`),
  getRosterByMonth: (year, month) => request(`/rosters/by-month?year=${year}&month=${month}`),
  getOverview: (id) => request(`/rosters/${id}/overview`),
  generateRoster: (year, month, preserveOverrides = true) =>
    request('/rosters/generate', {
      method: 'POST',
      body: JSON.stringify({ year, month, preserveOverrides }),
    }),
  revalidateRoster: (id) => request(`/rosters/${id}/revalidate`, { method: 'POST' }),
  publishRoster: (id) => request(`/rosters/${id}/publish`, { method: 'POST' }),
  updateRosterEntry: (rosterId, payload) =>
    request(`/rosters/${rosterId}/entries`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  applyBackup: (rosterId, payload) =>
    request(`/rosters/${rosterId}/apply-backup`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  exportCsvUrl: (rosterId) => `${BASE}/rosters/${rosterId}/export/csv`,

  // Leaves & Change Impact
  listLeaves: () => request('/leaves'),
  simulateLeave: (employeeId, startDate, endDate, rosterId) =>
    request(
      `/leaves/simulate-impact?employeeId=${employeeId}&startDate=${startDate}&endDate=${endDate}${rosterId ? `&rosterId=${rosterId}` : ''}`
    ),
  createLeave: (payload) =>
    request('/leaves', { method: 'POST', body: JSON.stringify(payload) }),
  updateLeaveStatus: (id, status) =>
    request(`/leaves/${id}/status?status=${status}`, { method: 'PATCH' }),
  deleteLeave: (id) => request(`/leaves/${id}`, { method: 'DELETE' }),

  // Master Data
  listPods: () => request('/pods'),
  createPod: (payload) => request('/pods', { method: 'POST', body: JSON.stringify(payload) }),
  updatePod: (id, payload) => request(`/pods/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),

  listEmployees: () => request('/employees'),
  createEmployee: (payload) => request('/employees', { method: 'POST', body: JSON.stringify(payload) }),
  updateEmployee: (id, payload) => request(`/employees/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  deleteEmployee: (id) => request(`/employees/${id}`, { method: 'DELETE' }),

  listProcesses: () => request('/processes'),
  createProcess: (payload) => request('/processes', { method: 'POST', body: JSON.stringify(payload) }),

  listBrands: () => request('/brands'),
  createBrand: (payload) => request('/brands', { method: 'POST', body: JSON.stringify(payload) }),
  updateBrand: (id, payload) => request(`/brands/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),

  listRules: () => request('/rules'),
  saveRule: (payload) => request('/rules', { method: 'POST', body: JSON.stringify(payload) }),
  deleteRule: (id) => request(`/rules/${id}`, { method: 'DELETE' }),

  listAssignments: () => request('/assignments'),
  saveAssignment: (payload) => request('/assignments', { method: 'POST', body: JSON.stringify(payload) }),
  deleteAssignment: (id) => request(`/assignments/${id}`, { method: 'DELETE' }),

  listHolidays: () => request('/holidays'),
  createHoliday: (payload) => request('/holidays', { method: 'POST', body: JSON.stringify(payload) }),
  deleteHoliday: (id) => request(`/holidays/${id}`, { method: 'DELETE' }),
};
