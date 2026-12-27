import type { Appointment, AppointmentStatus, AvailabilitySlot, ServiceItem, StaffMember } from './types';

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '';

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    },
  });

  if (!response.ok) {
    const body = await response.json().catch(() => ({ message: 'Request failed' }));
    throw new Error(body.message || `Request failed with status ${response.status}`);
  }

  if (response.status === 204) return undefined as T;
  return response.json();
}

export const api = {
  getServices: () => request<ServiceItem[]>('/api/public/services'),
  getStaff: () => request<StaffMember[]>('/api/public/staff'),
  getAvailability: (serviceId: number, date: string, staffId?: number) => {
    const params = new URLSearchParams({ serviceId: String(serviceId), date });
    if (staffId) params.set('staffId', String(staffId));
    return request<AvailabilitySlot[]>(`/api/public/availability?${params}`);
  },
  createAppointment: (payload: {
    serviceId: number;
    staffId: number;
    appointmentDate: string;
    startTime: string;
    customerName: string;
    email: string;
    notes?: string;
  }) =>
    request<Appointment>('/api/public/appointments', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  lookupAppointment: (reference: string, email: string) => {
    const params = new URLSearchParams({ reference, email });
    return request<Appointment>(`/api/public/appointments/lookup?${params}`);
  },
  cancelAppointment: (reference: string, email: string) =>
    request<Appointment>('/api/public/appointments/cancel', {
      method: 'POST',
      body: JSON.stringify({ reference, email }),
    }),
  adminLogin: (email: string, password: string) =>
    request<{ token: string; name: string; email: string; expiresAt: string }>('/api/auth/admin/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    }),
  adminLogout: (token: string) =>
    request<void>('/api/auth/admin/logout', {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}` },
    }),
  getAdminAppointments: (token: string) =>
    request<Appointment[]>('/api/admin/appointments', {
      headers: { Authorization: `Bearer ${token}` },
    }),
  updateAppointmentStatus: (token: string, id: number, status: AppointmentStatus) =>
    request<Appointment>(`/api/admin/appointments/${id}/status`, {
      method: 'PUT',
      headers: { Authorization: `Bearer ${token}` },
      body: JSON.stringify({ status }),
    }),
  getAdminServices: (token: string) =>
    request<ServiceItem[]>('/api/admin/services', {
      headers: { Authorization: `Bearer ${token}` },
    }),
  createService: (token: string, payload: Omit<ServiceItem, 'id'>) =>
    request<ServiceItem>('/api/admin/services', {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}` },
      body: JSON.stringify(payload),
    }),
  updateService: (token: string, id: number, payload: Omit<ServiceItem, 'id'>) =>
    request<ServiceItem>(`/api/admin/services/${id}`, {
      method: 'PUT',
      headers: { Authorization: `Bearer ${token}` },
      body: JSON.stringify(payload),
    }),
  deleteService: (token: string, id: number) =>
    request<void>(`/api/admin/services/${id}`, {
      method: 'DELETE',
      headers: { Authorization: `Bearer ${token}` },
    }),
  getAdminStaff: (token: string) =>
    request<StaffMember[]>('/api/admin/staff', {
      headers: { Authorization: `Bearer ${token}` },
    }),
  createStaff: (token: string, payload: Omit<StaffMember, 'id'>) =>
    request<StaffMember>('/api/admin/staff', {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}` },
      body: JSON.stringify(payload),
    }),
  updateStaff: (token: string, id: number, payload: Omit<StaffMember, 'id'>) =>
    request<StaffMember>(`/api/admin/staff/${id}`, {
      method: 'PUT',
      headers: { Authorization: `Bearer ${token}` },
      body: JSON.stringify(payload),
    }),
};
