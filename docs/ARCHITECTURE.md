# ARQUITECTURA DEL SISTEMA (ARCHITECTURE.md)
**Proyecto:** Sistema de Control de Asistencia con Autenticación Biométrica Móvil y Plataforma Web  
**Versión:** 1.0  
**Fecha:** Noviembre 2026  

---

## 1. VISIÓN GENERAL DE LA ARQUITECTURA

El sistema sigue una arquitectura desacoplada y orientada a capas:
- **Cliente Móvil (Android):** Aplicación nativa con arquitectura *Offline-First* basada en Guías de Arquitectura Oficial de Android (MVI / MVVM con Clean Architecture, Jetpack Compose, Room, WorkManager).
- **Cliente Web (Next.js):** Plataforma web administrativa y de autoservicio construida con Next.js (App Router), TypeScript y Tailwind CSS.
- **Backend & Almacenamiento (Supabase):** Motor de base de datos relacional PostgreSQL con políticas de seguridad a nivel de fila (Row Level Security - RLS), autenticación mediante JWT y Edge Functions para operaciones de negocio críticas.

```
+------------------------------------+       +------------------------------------+
|        APP MÓVIL (ANDROID)        |       |         PLATAFORMA WEB            |
|   Kotlin + Jetpack Compose         |       |     Next.js 14+ + TypeScript       |
|                                    |       |                                    |
| [BiometricPrompt] [AndroidKeystore]|       |  [Admin Dashboard] [Supervisores]  |
|          |                 |       |       |  [Gestión Turnos]  [Reportes CSV]  |
|          v                 v       |       |          |                         |
|   [Room Local DB] -> [WorkManager] |       |          |                         |
+------------------+-----------------+       +----------+-------------------------+
                   |                                    |
                   | (HTTPS / REST / Supabase Client)   | (HTTPS / PostgREST / RLS)
                   v                                    v
+---------------------------------------------------------------------------------+
|                               SUPABASE (BACKEND)                                |
|                                                                                 |
|   +--------------------------+                 +----------------------------+   |
|   |      Supabase Auth       |                 |    Supabase Edge Functions |   |
|   | (JWT + Role Based Auth)  |                 | (Validaciones / Sync API)  |   |
|   +-------------+------------+                 +--------------+-------------+   |
|                 |                                             |                 |
|                 +----------------------+----------------------+                 |
|                                        v                                        |
|                          POSTGRESQL CON RLS ESTRICTO                            |
|     [profiles] [devices] [shifts] [attendance_events] [corrections] [audit]     |
+---------------------------------------------------------------------------------+
```

---

## 2. ARQUITECTURA DEL CLIENTE MÓVIL (ANDROID)

### 2.1. Capas Arquitectónicas
1. **Capa de Presentación (UI & ViewModels):**
   - Declarativa con **Jetpack Compose**.
   - `StateFlow` y `SharedFlow` para emisión reactiva de estados inmutables (`AttendanceUiState`).
   - Manejo del flujo de `BiometricPrompt` coordinado en el ciclo de vida de la Activity.
2. **Capa de Dominio (Domain):**
   - Casos de Uso (*Use Cases*): `AuthenticateWithBiometricsUseCase`, `RecordAttendanceUseCase`, `SyncPendingEventsUseCase`, `VerifyDeviceBindingUseCase`.
3. **Capa de Datos (Data):**
   - **Repositorio Unificado (`AttendanceRepository`):** Orquesta la fuente local y remota.
   - **Local DataSource:** DAO de Room (`AttendanceDao`, `DeviceDao`).
   - **Remote DataSource:** Cliente Supabase Kotlin / OkHttp autenticado con el token JWT del empleado.
   - **Background Sync Engine:** `SyncAttendanceWorker` gestionado por `WorkManager`.

### 2.2. Flujo de Marcación y Sincronización Offline
1. El empleado presiona "Registrar Entrada".
2. Se solicita autenticación con huella dactilar (`BiometricPrompt` con `BIOMETRIC_STRONG`).
3. Al autenticarse, Android Keystore firma el payload de la marcación (garantizando autenticidad).
4. Se crea un registro en Room con `client_event_id = UUID.randomUUID()` y `sync_status = PENDING`.
5. Se muestra retroalimentación visual inmediata al empleado ("Marcación registrada localmente").
6. Se encola `SyncAttendanceWorker` en `WorkManager`:
   - Si hay conexión: Se envía a Supabase inmediatamente. Al recibir `201 Created` / confirmación, el registro local pasa a `sync_status = SYNCED`.
   - Si no hay conexión: `WorkManager` retiene la tarea y la ejecuta automáticamente cuando el sistema operativo notifique conectividad estable.

---

## 3. ARQUITECTURA DE LA PLATAFORMA WEB

### 3.1. Estructura y Principios
- **Framework:** Next.js (App Router).
- **Tipado estricto:** TypeScript en todas las interfaces y componentes.
- **Estilos:** Tailwind CSS con una paleta neutra y profesional optimizada para dashboards corporativos.
- **Acceso a Datos:** `@supabase/ssr` para manejo transparente de cookies de sesión seguras (HttpOnly).
- **Seguridad en Navegador:** Todas las consultas respetan las políticas RLS de PostgreSQL de acuerdo al rol del usuario autenticado.

---

## 4. MODELO DE DATOS INICIAL (POSTGRESQL)

```sql
-- 1. Tabla de Perfiles de Usuario (Extiende auth.users)
CREATE TYPE user_role AS ENUM ('employee', 'supervisor', 'admin');

CREATE TABLE profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    identification_number VARCHAR(20) UNIQUE NOT NULL, -- Cédula o ID laboral
    email VARCHAR(255) UNIQUE NOT NULL,
    role user_role NOT NULL DEFAULT 'employee',
    department VARCHAR(100) NOT NULL,
    branch_office VARCHAR(100) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Dispositivos Móviles Vinculados
CREATE TABLE devices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    employee_id UUID NOT NULL REFERENCES profiles(id) ON DELETE RESTRICT,
    device_fingerprint_id VARCHAR(255) NOT NULL, -- Identificador único seguro de hardware
    device_model VARCHAR(100) NOT NULL,
    os_version VARCHAR(50) NOT NULL,
    has_biometric_hardware BOOLEAN NOT NULL DEFAULT TRUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    registered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    revoked_at TIMESTAMPTZ,
    revoked_by UUID REFERENCES profiles(id),
    CONSTRAINT unique_active_device_per_employee UNIQUE (employee_id, is_active)
);

-- 3. Turnos Laborales
CREATE TABLE shifts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    break_duration_minutes INT NOT NULL DEFAULT 60,
    tolerance_minutes INT NOT NULL DEFAULT 15,
    is_overnight BOOLEAN NOT NULL DEFAULT FALSE,
    work_days INT[] NOT NULL, -- Días de la semana [1,2,3,4,5] (Lunes a Viernes)
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 4. Asignación de Turnos a Empleados
CREATE TABLE employee_shifts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    employee_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    shift_id UUID NOT NULL REFERENCES shifts(id) ON DELETE RESTRICT,
    valid_from DATE NOT NULL,
    valid_until DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 5. Eventos de Marcación de Asistencia (INMUTABLE - APPEND ONLY)
CREATE TYPE attendance_event_type AS ENUM ('CLOCK_IN', 'CLOCK_OUT', 'BREAK_START', 'BREAK_END');
CREATE TYPE sync_status_server AS ENUM ('CONFIRMED', 'TIME_DRIFT_ALERT', 'FLAGGED');

CREATE TABLE attendance_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    client_event_id UUID UNIQUE NOT NULL, -- Generado en el teléfono para idempotencia
    employee_id UUID NOT NULL REFERENCES profiles(id) ON DELETE RESTRICT,
    device_id UUID NOT NULL REFERENCES devices(id) ON DELETE RESTRICT,
    event_type attendance_event_type NOT NULL,
    timestamp_captured TIMESTAMPTZ NOT NULL, -- Hora local grabada por el teléfono
    timestamp_received TIMESTAMPTZ NOT NULL DEFAULT NOW(), -- Hora real del servidor
    biometric_verified BOOLEAN NOT NULL DEFAULT TRUE,
    biometric_signature TEXT NOT NULL, -- Firma criptográfica generada en Keystore
    sync_status sync_status_server NOT NULL DEFAULT 'CONFIRMED',
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. Correcciones Administrativas de Asistencia (AUDITORÍA COMPLETA)
CREATE TABLE attendance_corrections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    original_event_id UUID REFERENCES attendance_events(id),
    employee_id UUID NOT NULL REFERENCES profiles(id),
    corrected_by UUID NOT NULL REFERENCES profiles(id), -- Admin o Supervisor responsable
    correction_type attendance_event_type NOT NULL,
    effective_timestamp TIMESTAMPTZ NOT NULL,
    reason TEXT NOT NULL,
    approved_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. Historial de Auditoría del Sistema
CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES profiles(id),
    action VARCHAR(100) NOT NULL,
    entity_name VARCHAR(100) NOT NULL,
    entity_id VARCHAR(100) NOT NULL,
    details JSONB NOT NULL,
    ip_address INET,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

---

## 5. ESTRUCTURA DE CARPETAS DEL PROYECTO

```
giler-proyecto-17/
├── docs/                      # Documentación obligatoria viva del proyecto
│   ├── PRD.md
│   ├── ARCHITECTURE.md
│   ├── DESIGN.md
│   ├── TEST_PLAN.md
│   ├── SECURITY.md
│   ├── DECISIONS.md
│   ├── MEMORY.md
│   ├── RESEARCH.md
│   └── PROMPT_TEMPLATE.md
├── AGENTS.md                  # Reglas maestras persistentes de Antigravity
├── TASKS.md                   # Plan de tareas secuencial y granular
├── README.md                  # Presentación general del proyecto
├── .env.example               # Variables de entorno seguras
├── .gitignore                 # Configuración de exclusión Git
│
├── android/                   # Aplicación Nativa Android (Kotlin / Compose)
│   ├── app/
│   │   ├── src/
│   │   │   ├── main/
│   │   │   │   ├── java/com/asistencia/app/
│   │   │   │   │   ├── data/          # Room DB, Entidades, DAOs, Supabase Client
│   │   │   │   │   ├── domain/        # Modelos de negocio y Casos de Uso
│   │   │   │   │   ├── presentation/  # Jetpack Compose Screens, ViewModels, Theme
│   │   │   │   │   ├── security/      # AndroidKeyStore, BiometricHelper
│   │   │   │   │   └── workers/       # WorkManager SyncAttendanceWorker
│   │   │   │   └── AndroidManifest.xml
│   │   │   └── test/                  # Pruebas unitarias Android
│   │   └── build.gradle.kts
│   └── build.gradle.kts
│
├── web/                       # Plataforma Web Administrativa (Next.js 14+)
│   ├── src/
│   │   ├── app/               # Next.js App Router (login, dashboard, turnos, reportes)
│   │   ├── components/        # Componentes UI reutilizables (tablas, botones, modales)
│   │   ├── lib/               # Cliente Supabase, utilitarios de fecha y CSV
│   │   └── types/             # Definiciones de TypeScript
│   ├── package.json
│   ├── tailwind.config.ts
│   └── tsconfig.json
│
└── supabase/                  # Migraciones de Base de Datos y Edge Functions
    ├── migrations/            # Scripts SQL de esquemas, RLS y triggers
    └── functions/             # Supabase Edge Functions (Deno / TypeScript)
```
