# ESTADO VIVO DEL PROYECTO (MEMORY.md)
**Proyecto:** BioAsiste - Sistema de Control de Asistencia con Autenticación Biométrica Móvil y Plataforma Web  
**Nombre Comercial:** BioAsiste  
**Última Actualización:** 2026-11-27  

---

## 1. ESTADO ACTUAL
- **Fase Actual:** Fase 1 - Configuración Base de Proyectos (Setup).
- **Estado Global:** TASK-001 completada exitosamente. Esquema SQL base con 7 tablas, inmutabilidad y políticas RLS creado y validado en `supabase/migrations/20261127000000_initial_schema.sql`.
- **Próximo Paso:** TASK-002: Inicialización de la aplicación móvil Android (Estructura base Kotlin, Jetpack Compose, configuración de Gradle con dependencias de Room, Biometric, Keystore, WorkManager y Supabase).

---

## 2. HITOS COMPLETADOS
- [x] Inspección y validación del espacio de trabajo (sin archivos previos que puedan perderse).
- [x] Investigación oficial sobre la limitación de modalidad de `BiometricPrompt` en Android y solución arquitectónica adoptada (ADR-001).
- [x] Elaboración de PRD, Arquitectura, Sistema de Diseño, Plan de Pruebas y Políticas de Seguridad.
- [x] Definición del modelo de datos PostgreSQL con políticas de inmutabilidad y auditoría.
- [x] Redacción de reglas maestras de Antigravity en `AGENTS.md`.
- [x] Desglose granular del plan de tareas en `TASKS.md` enfocado en la primera rebanada vertical.
- [x] Creación del repositorio remoto en GitHub: `https://github.com/XLN-GLR/Sistema-de-Control-de-Asistencia` y sincronización de los 14 documentos iniciales.
- [x] Adopción del nombre comercial **BioAsiste** en toda la documentación oficial.
- [x] **TASK-001:** Creación y validación del script de migración SQL `20261127000000_initial_schema.sql` con 7 tablas, triggers de inmutabilidad (*Append-Only*), detección de *Time Drift* y políticas RLS estrictas.

---

## 3. DECISIONES CONFIRMADAS
1. **Biometría:** Utilizar `androidx.biometric.BiometricPrompt` con `BIOMETRIC_STRONG` obligatorio y verificación previa de hardware de huella (`PackageManager.FEATURE_FINGERPRINT`). Descartar APIs deprecadas.
2. **Sincronización:** Modelo *Offline-First* con Room DB, `WorkManager` con retroceso exponencial e idempotencia basada en UUIDs generados por el cliente.
3. **Inmutabilidad:** Las marcaciones originales en `attendance_events` son de solo inserción (Append-Only); las correcciones se gestionan en `attendance_corrections`.
4. **Backend:** Supabase PostgreSQL con RLS estricto; claves `service_role` restringidas al servidor.

---

## 4. PROBLEMAS CONOCIDOS Y MONITOREADOS
- **Dispositivos con Desbloqueo Facial 3D:** Los dispositivos de gama alta que cuenten con sensores biométricos de hardware Class 3 (ej. Pixel 4) compartirán la categoría `BIOMETRIC_STRONG`. Se mitiga mediante la verificación de presencia de hardware de huella y directriz corporativa de enrolamiento.
- **Desfase Horario (Time Drift):** Empleados que manipulen manualmente la hora del teléfono para falsear entradas. Se mitiga mediante la doble marca de tiempo (`timestamp_captured` vs `timestamp_received`) y generación de alerta `TIME_DRIFT_ALERT` en el servidor si la diferencia supera 5 minutos.
