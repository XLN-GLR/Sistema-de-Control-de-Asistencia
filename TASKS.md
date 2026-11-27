# PLAN MAESTRO DE TAREAS (TASKS.md)
**Proyecto:** Sistema de Control de Asistencia con Autenticación Biométrica Móvil y Plataforma Web  

Convenciones de estado:
- `[ ]` Pendiente
- `[/]` En progreso
- `[x]` Completada
- `[-]` Descartada / Fuera de alcance

---

## FASE 0: INVESTIGACIÓN, ARQUITECTURA Y DEFINICIÓN (Completada)
- [x] **TASK-000:** Inspección del workspace, investigación biométrica en Android, definición de PRD, arquitectura, diseño, seguridad, matriz de decisiones y reglas persistentes en AGENTS.md.

---

## FASE 1: CONFIGURACIÓN BASE DE PROYECTOS (SETUP)
- [x] **TASK-001:** Inicialización del proyecto backend en Supabase (Esquema SQL inicial: tablas `profiles`, `devices`, `shifts`, `attendance_events`, `attendance_corrections`, `audit_logs` con RLS habilitado).
- [x] **TASK-002:** Inicialización de la aplicación móvil Android (Estructura base Kotlin, Jetpack Compose, configuración de Gradle con dependencias de Room, Biometric, Keystore, WorkManager y Supabase).
- [x] **TASK-003:** Inicialización del panel web Next.js (TypeScript, Tailwind CSS, integración de `@supabase/ssr` y componentes de autenticación básica).

---

## FASE 2: PRIMERA REBANADA VERTICAL (VERTICAL SLICE 1: REGISTRO DE ENTRADA CON HUELLA Y SINCRONIZACIÓN)
*Objetivo de la rebanada:* Demostrar el flujo completo funcional: Inicio de sesión del empleado -> Vinculación y verificación de hardware de huella -> Marcación de Entrada con huella dactilar -> Guardado local en Room -> Sincronización automática con WorkManager -> Visualización en tiempo real en el panel web administrativo.

- [x] **TASK-004 (Android - Auth & Device):** Pantalla de inicio de sesión del empleado en Android con Supabase Auth y registro seguro del dispositivo (`devices`).
- [ ] **TASK-005 (Android - Biometric & Keystore):** Módulo de seguridad biométrica en Android (`BiometricHelper` + `AndroidKeyStore`) para autenticación obligatoria `BIOMETRIC_STRONG` y generación de firma digital.
- [ ] **TASK-006 (Android - Room DB):** Implementación de la base de datos local SQLite con Room (`AttendanceEventEntity`, `AttendanceDao`) para almacenamiento inmutable offline con `sync_status`.
- [ ] **TASK-007 (Android - UI Marcación):** Pantalla de marcación de Entrada en Jetpack Compose conectada a Room y al componente biométrico, con retroalimentación visual de estado offline/online.
- [ ] **TASK-008 (Android - WorkManager Sync):** Worker en segundo plano (`SyncAttendanceWorker`) para sincronización idempotente hacia Supabase con retroceso exponencial.
- [ ] **TASK-009 (Web - Dashboard Admin):** Pantalla administrativa de monitoreo en Next.js para visualizar en tiempo real la marcación ingresada desde el teléfono.
- [ ] **TASK-010 (Pruebas de la Rebanada 1):** Prueba integral de la rebanada vertical: Modo avión -> Marcación con huella -> Reactivación de red -> Sincronización -> Verificación en Web.

---

## FASE 3: FUNCIONALIDADES COMPLETAS DEL MVP (ASISTENCIA Y TURNOS)
- [ ] **TASK-011:** Soporte de marcaciones completas en Android: Salida, Inicio de descanso y Fin de descanso.
- [ ] **TASK-012:** Historial personal de marcaciones y estado de turnos en la aplicación Android.
- [ ] **TASK-013:** Módulo web para administración de empleados (altas, bajas, asignación de turnos y vinculación de sucursales).
- [ ] **TASK-014:** Módulo web para configuración de turnos laborales (horarios, tolerancias, días y turnos nocturnos).
- [ ] **TASK-015:** Detección de inconsistencias horarias (`TIME_DRIFT_ALERT`) y cálculo básico de horas trabajadas y atrasos.
- [ ] **TASK-016:** Módulo web de administración de dispositivos (aprobación y revocación de teléfonos autorizados).

---

## FASE 4: AUDITORÍA, CORRECCIONES Y REPORTES
- [ ] **TASK-017:** Módulo de correcciones manuales documentadas en la web (ingreso de corrección con responsable, motivo y fecha sin alterar el registro original).
- [ ] **TASK-018:** Visualización del historial de auditoría del sistema para administradores.
- [ ] **TASK-019:** Generación y exportación de reportes de asistencia en formato CSV (filtrado por fecha, departamento y empleado).
- [ ] **TASK-020:** Flujo básico de solicitudes de justificación de ausencias/atrasos desde la app móvil y aprobación por supervisores.

---

## FASE 5: SEGURIDAD, TESTING Y DESPLIEGUE (PREVIEW & QA)
- [ ] **TASK-021:** Suite de pruebas unitarias e instrumentadas en Android (Room DAO, ViewModel, WorkManager).
- [ ] **TASK-022:** Pruebas E2E con Playwright en la plataforma web (login admin, visualización, corrección, exportación).
- [ ] **TASK-023:** Auditoría de seguridad: revisión estricta de RLS, verificación de no exposición de secretos y análisis estático.
- [ ] **TASK-024:** Despliegue en entorno Preview (Vercel para Web, Supabase entorno de desarrollo) y validación final de QA.
