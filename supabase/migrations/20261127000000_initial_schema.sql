-- ==============================================================================
-- BioAsiste - Migración Inicial de Base de Datos (PostgreSQL en Supabase)
-- Archivo: 20261127000000_initial_schema.sql
-- Propósito: Esquema relacional completo, inmutabilidad y políticas RLS estrictas
-- ==============================================================================

-- 1. Habilitación de extensiones necesarias
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 2. Definición de Tipos Enumerados (ENUMS)
DO $$ BEGIN
    CREATE TYPE user_role AS ENUM ('employee', 'supervisor', 'admin');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

DO $$ BEGIN
    CREATE TYPE attendance_event_type AS ENUM ('CLOCK_IN', 'CLOCK_OUT', 'BREAK_START', 'BREAK_END');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

DO $$ BEGIN
    CREATE TYPE sync_status_server AS ENUM ('CONFIRMED', 'TIME_DRIFT_ALERT', 'FLAGGED');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- ==============================================================================
-- 3. CREACIÓN DE TABLAS PRINCIPALES
-- ==============================================================================

-- 3.1. Perfiles de Usuario (Extensión de auth.users de Supabase)
CREATE TABLE IF NOT EXISTS profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    identification_number VARCHAR(20) UNIQUE NOT NULL, -- Cédula / DNI / ID laboral
    email VARCHAR(255) UNIQUE NOT NULL,
    role user_role NOT NULL DEFAULT 'employee',
    department VARCHAR(100) NOT NULL,
    branch_office VARCHAR(100) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3.2. Dispositivos Móviles Vinculados
CREATE TABLE IF NOT EXISTS devices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    employee_id UUID NOT NULL REFERENCES profiles(id) ON DELETE RESTRICT,
    device_fingerprint_id VARCHAR(255) NOT NULL, -- Identificador único seguro generado por la app
    device_model VARCHAR(100) NOT NULL,
    os_version VARCHAR(50) NOT NULL,
    has_biometric_hardware BOOLEAN NOT NULL DEFAULT TRUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    registered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    revoked_at TIMESTAMPTZ,
    revoked_by UUID REFERENCES profiles(id)
);

-- Índice único condicional: Un empleado solo puede tener un dispositivo activo a la vez
CREATE UNIQUE INDEX IF NOT EXISTS idx_unique_active_device_per_employee 
ON devices (employee_id) 
WHERE is_active = TRUE;

-- 3.3. Turnos Laborales
CREATE TABLE IF NOT EXISTS shifts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    break_duration_minutes INT NOT NULL DEFAULT 60,
    tolerance_minutes INT NOT NULL DEFAULT 15,
    is_overnight BOOLEAN NOT NULL DEFAULT FALSE,
    work_days INT[] NOT NULL DEFAULT '{1,2,3,4,5}', -- 1=Lunes a 5=Viernes
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3.4. Asignación de Turnos a Empleados
CREATE TABLE IF NOT EXISTS employee_shifts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    employee_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    shift_id UUID NOT NULL REFERENCES shifts(id) ON DELETE RESTRICT,
    valid_from DATE NOT NULL DEFAULT CURRENT_DATE,
    valid_until DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3.5. Eventos de Marcación de Asistencia (INMUTABLE / APPEND-ONLY)
CREATE TABLE IF NOT EXISTS attendance_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    client_event_id UUID UNIQUE NOT NULL, -- UUID v4 generado en Android (Garantiza Idempotencia)
    employee_id UUID NOT NULL REFERENCES profiles(id) ON DELETE RESTRICT,
    device_id UUID NOT NULL REFERENCES devices(id) ON DELETE RESTRICT,
    event_type attendance_event_type NOT NULL,
    timestamp_captured TIMESTAMPTZ NOT NULL, -- Hora local grabada por el teléfono
    timestamp_received TIMESTAMPTZ NOT NULL DEFAULT NOW(), -- Hora real del servidor Supabase
    biometric_verified BOOLEAN NOT NULL DEFAULT TRUE,
    biometric_signature TEXT NOT NULL, -- Firma criptográfica generada en Android KeyStore
    sync_status sync_status_server NOT NULL DEFAULT 'CONFIRMED',
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Índices de consulta para optimizar rendimiento en dashboard y reportes
CREATE INDEX IF NOT EXISTS idx_attendance_events_employee_timestamp 
ON attendance_events (employee_id, timestamp_captured DESC);

CREATE INDEX IF NOT EXISTS idx_attendance_events_received 
ON attendance_events (timestamp_received DESC);

-- 3.6. Correcciones Administrativas de Asistencia (Auditoría completa)
CREATE TABLE IF NOT EXISTS attendance_corrections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    original_event_id UUID REFERENCES attendance_events(id) ON DELETE RESTRICT,
    employee_id UUID NOT NULL REFERENCES profiles(id) ON DELETE RESTRICT,
    corrected_by UUID NOT NULL REFERENCES profiles(id) ON DELETE RESTRICT,
    correction_type attendance_event_type NOT NULL,
    effective_timestamp TIMESTAMPTZ NOT NULL,
    reason TEXT NOT NULL,
    approved_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3.7. Historial de Auditoría General del Sistema
CREATE TABLE IF NOT EXISTS audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES profiles(id) ON DELETE SET NULL,
    action VARCHAR(100) NOT NULL,
    entity_name VARCHAR(100) NOT NULL,
    entity_id VARCHAR(100) NOT NULL,
    details JSONB NOT NULL,
    ip_address INET,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ==============================================================================
-- 4. FUNCIONES AUXILIARES Y TRIGGERS DE SEGURIDAD
-- ==============================================================================

-- 4.1. Actualización automática de updated_at en perfiles
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_profiles_updated_at ON profiles;
CREATE TRIGGER trg_profiles_updated_at
BEFORE UPDATE ON profiles
FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- 4.2. INMUTABILIDAD ESTRICTA: Bloqueo de UPDATE y DELETE en attendance_events
CREATE OR REPLACE FUNCTION prevent_attendance_events_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Operación denegada: Los eventos de asistencia en BioAsiste son inmutables (Append-Only). Toda rectificación debe registrarse en attendance_corrections.';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_prevent_attendance_events_mutation ON attendance_events;
CREATE TRIGGER trg_prevent_attendance_events_mutation
BEFORE UPDATE OR DELETE ON attendance_events
FOR EACH ROW EXECUTE FUNCTION prevent_attendance_events_mutation();

-- 4.3. CONTROL ANTI-MANIPULACIÓN: Detección automática de Time Drift (Desfase horario)
CREATE OR REPLACE FUNCTION check_attendance_time_drift()
RETURNS TRIGGER AS $$
DECLARE
    drift_seconds NUMERIC;
BEGIN
    -- Calcula la diferencia absoluta en segundos entre el teléfono y el servidor
    drift_seconds := ABS(EXTRACT(EPOCH FROM (NEW.timestamp_received - NEW.timestamp_captured)));
    
    -- Si la diferencia supera 300 segundos (5 minutos), marcar con alerta de auditoría
    IF drift_seconds > 300 THEN
        NEW.sync_status := 'TIME_DRIFT_ALERT';
    END IF;
    
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_check_attendance_time_drift ON attendance_events;
CREATE TRIGGER trg_check_attendance_time_drift
BEFORE INSERT ON attendance_events
FOR EACH ROW EXECUTE FUNCTION check_attendance_time_drift();

-- ==============================================================================
-- 5. FUNCIONES DE ROLES PARA ROW LEVEL SECURITY (RLS)
-- ==============================================================================

-- Función segura para obtener el rol del usuario autenticado actual
CREATE OR REPLACE FUNCTION get_current_user_role()
RETURNS user_role AS $$
    SELECT role FROM profiles WHERE id = auth.uid();
$$ LANGUAGE sql STABLE SECURITY DEFINER;

-- Función segura para obtener el departamento del usuario autenticado actual
CREATE OR REPLACE FUNCTION get_current_user_department()
RETURNS VARCHAR AS $$
    SELECT department FROM profiles WHERE id = auth.uid();
$$ LANGUAGE sql STABLE SECURITY DEFINER;

-- ==============================================================================
-- 6. HABILITACIÓN DE ROW LEVEL SECURITY (RLS) EN TODAS LAS TABLAS
-- ==============================================================================

ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE devices ENABLE ROW LEVEL SECURITY;
ALTER TABLE shifts ENABLE ROW LEVEL SECURITY;
ALTER TABLE employee_shifts ENABLE ROW LEVEL SECURITY;
ALTER TABLE attendance_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE attendance_corrections ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_logs ENABLE ROW LEVEL SECURITY;

-- ==============================================================================
-- 7. POLÍTICAS RLS ESPECÍFICAS
-- ==============================================================================

-- --- 7.1. Políticas para PROFILES ---
CREATE POLICY "profiles_select_policy" ON profiles
FOR SELECT USING (
    id = auth.uid() 
    OR get_current_user_role() = 'admin'
    OR (get_current_user_role() = 'supervisor' AND department = get_current_user_department())
);

CREATE POLICY "profiles_insert_admin_only" ON profiles
FOR INSERT WITH CHECK (
    get_current_user_role() = 'admin'
);

CREATE POLICY "profiles_update_policy" ON profiles
FOR UPDATE USING (
    id = auth.uid() OR get_current_user_role() = 'admin'
) WITH CHECK (
    -- Los empleados solo pueden actualizar datos de contacto, no su rol ni departamento
    CASE 
        WHEN get_current_user_role() = 'admin' THEN TRUE
        ELSE (role = (SELECT role FROM profiles WHERE id = auth.uid()) AND department = (SELECT department FROM profiles WHERE id = auth.uid()))
    END
);

-- --- 7.2. Políticas para DEVICES ---
CREATE POLICY "devices_select_policy" ON devices
FOR SELECT USING (
    employee_id = auth.uid()
    OR get_current_user_role() = 'admin'
    OR (get_current_user_role() = 'supervisor' AND (SELECT department FROM profiles WHERE id = devices.employee_id) = get_current_user_department())
);

CREATE POLICY "devices_insert_policy" ON devices
FOR INSERT WITH CHECK (
    employee_id = auth.uid() OR get_current_user_role() = 'admin'
);

CREATE POLICY "devices_update_admin_only" ON devices
FOR UPDATE USING (
    get_current_user_role() = 'admin'
);

-- --- 7.3. Políticas para SHIFTS y EMPLOYEE_SHIFTS ---
CREATE POLICY "shifts_select_authenticated" ON shifts
FOR SELECT TO authenticated USING (TRUE);

CREATE POLICY "shifts_all_admin_only" ON shifts
FOR ALL USING (get_current_user_role() = 'admin');

CREATE POLICY "employee_shifts_select_policy" ON employee_shifts
FOR SELECT USING (
    employee_id = auth.uid()
    OR get_current_user_role() = 'admin'
    OR (get_current_user_role() = 'supervisor' AND (SELECT department FROM profiles WHERE id = employee_shifts.employee_id) = get_current_user_department())
);

CREATE POLICY "employee_shifts_all_admin_only" ON employee_shifts
FOR ALL USING (get_current_user_role() = 'admin');

-- --- 7.4. Políticas para ATTENDANCE_EVENTS (Inmutable) ---
CREATE POLICY "attendance_events_select_policy" ON attendance_events
FOR SELECT USING (
    employee_id = auth.uid()
    OR get_current_user_role() = 'admin'
    OR (get_current_user_role() = 'supervisor' AND (SELECT department FROM profiles WHERE id = attendance_events.employee_id) = get_current_user_department())
);

CREATE POLICY "attendance_events_insert_policy" ON attendance_events
FOR INSERT WITH CHECK (
    -- El empleado solo puede insertar marcaciones a su propio nombre
    employee_id = auth.uid()
    -- Y el dispositivo debe estar activo y vinculado al empleado
    AND EXISTS (
        SELECT 1 FROM devices 
        WHERE devices.id = attendance_events.device_id 
        AND devices.employee_id = auth.uid() 
        AND devices.is_active = TRUE
    )
);

-- No se definen políticas de UPDATE ni DELETE para attendance_events.
-- El comportamiento por defecto de RLS es DENEGAR toda operación sin política explícita.
-- Adicionalmente, el trigger trg_prevent_attendance_events_mutation aborta la transacción.

-- --- 7.5. Políticas para ATTENDANCE_CORRECTIONS ---
CREATE POLICY "attendance_corrections_select_policy" ON attendance_corrections
FOR SELECT USING (
    employee_id = auth.uid()
    OR get_current_user_role() = 'admin'
    OR (get_current_user_role() = 'supervisor' AND (SELECT department FROM profiles WHERE id = attendance_corrections.employee_id) = get_current_user_department())
);

CREATE POLICY "attendance_corrections_insert_policy" ON attendance_corrections
FOR INSERT WITH CHECK (
    (get_current_user_role() IN ('admin', 'supervisor'))
    AND corrected_by = auth.uid()
);

-- --- 7.6. Políticas para AUDIT_LOGS ---
CREATE POLICY "audit_logs_select_admin_only" ON audit_logs
FOR SELECT USING (
    get_current_user_role() = 'admin'
);

CREATE POLICY "audit_logs_insert_authenticated" ON audit_logs
FOR INSERT TO authenticated WITH CHECK (TRUE);
