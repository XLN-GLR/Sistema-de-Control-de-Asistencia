// Definición de tipos de base de datos para BioAsiste (TypeScript)

export type UserRole = 'employee' | 'supervisor' | 'admin';
export type AttendanceEventType = 'CLOCK_IN' | 'CLOCK_OUT' | 'BREAK_START' | 'BREAK_END';
export type SyncStatusServer = 'CONFIRMED' | 'TIME_DRIFT_ALERT' | 'FLAGGED';

export interface Profile {
  id: string;
  first_name: string;
  last_name: string;
  identification_number: string;
  email: string;
  role: UserRole;
  department: string;
  branch_office: string;
  is_active: boolean;
  created_at: string;
  updated_at: string;
}

export interface Device {
  id: string;
  employee_id: string;
  device_fingerprint_id: string;
  device_model: string;
  os_version: string;
  has_biometric_hardware: boolean;
  is_active: boolean;
  registered_at: string;
  revoked_at?: string | null;
  revoked_by?: string | null;
}

export interface Shift {
  id: string;
  name: string;
  start_time: string; // "HH:MM:SS"
  end_time: string;
  break_duration_minutes: number;
  tolerance_minutes: number;
  is_overnight: boolean;
  work_days: number[]; // [1, 2, 3, 4, 5]
  created_at: string;
}

export interface EmployeeShift {
  id: string;
  employee_id: string;
  shift_id: string;
  valid_from: string;
  valid_until?: string | null;
  created_at: string;
}

export interface AttendanceEvent {
  id: string;
  client_event_id: string;
  employee_id: string;
  device_id: string;
  event_type: AttendanceEventType;
  timestamp_captured: string;
  timestamp_received: string;
  biometric_verified: boolean;
  biometric_signature: string;
  sync_status: SyncStatusServer;
  notes?: string | null;
  created_at: string;
  // Campos enriquecidos para UI
  profile?: Profile;
  device?: Device;
}

export interface AttendanceCorrection {
  id: string;
  original_event_id?: string | null;
  employee_id: string;
  corrected_by: string;
  correction_type: AttendanceEventType;
  effective_timestamp: string;
  reason: string;
  approved_at: string;
  corrected_by_profile?: Profile;
}

export interface AuditLog {
  id: string;
  user_id?: string | null;
  action: string;
  entity_name: string;
  entity_id: string;
  details: Record<string, unknown>;
  ip_address?: string | null;
  created_at: string;
}
