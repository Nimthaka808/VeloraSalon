export type ServiceItem = {
  id: number;
  name: string;
  description: string;
  durationMinutes: number;
  price: number | null;
  active: boolean;
};

export type StaffMember = {
  id: number;
  name: string;
  title: string;
  active: boolean;
};

export type AvailabilitySlot = {
  staffId: number;
  staffName: string;
  startTime: string;
  endTime: string;
};

export type AppointmentStatus =
  | 'BOOKED'
  | 'CONFIRMED'
  | 'IN_PROGRESS'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'NO_SHOW';

export type Appointment = {
  id: number;
  referenceCode: string;
  customerName: string;
  phone: string;
  email: string | null;
  serviceId: number | null;
  serviceName: string;
  servicePrice: number | null;
  durationMinutes: number;
  staffId: number;
  staffName: string;
  appointmentDate: string;
  startTime: string;
  endTime: string;
  status: AppointmentStatus;
  notes: string | null;
  createdAt: string;
};
