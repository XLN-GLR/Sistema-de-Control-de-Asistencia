# REGISTRO DE DECISIONES DE ARQUITECTURA (DECISIONS.md)
**Proyecto:** Sistema de Control de Asistencia con Autenticación Biométrica Móvil y Plataforma Web  

---

## ADR-001: Estrategia de Autenticación Biométrica por Huella en Android
- **Estado:** Confirmada / Aprobada para Planificación.
- **Contexto:** El proyecto exige huella dactilar como único método biométrico. Sin embargo, Android `BiometricPrompt` es agnóstico a la modalidad y no permite un filtro `.setModalities(FINGERPRINT_ONLY)`. La API previa `FingerprintManager` permitía filtrar huella, pero está formalmente deprecada desde Android 9.0 (API 28) y desaconsejada por Google.
- **Decisión:**  
  1. Utilizar la librería oficial moderna `androidx.biometric.BiometricPrompt`.
  2. Exigir `BIOMETRIC_STRONG` (Class 3), deshabilitando cualquier fallback a PIN/contraseña (`DEVICE_CREDENTIAL`). Esto descarta el 95%+ de desbloqueos faciales en Android (que son 2D / Class 2).
  3. Validar en el onboarding del dispositivo la presencia física de hardware de huella mediante `PackageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)`.
  4. Generar una clave criptográfica asimétrica en `AndroidKeyStore` protegida por autenticación biométrica fuerte (`setUserAuthenticationRequired(true)`).
  5. Documentar que en dispositivos ultra-premium con hardware de escaneo facial 3D (IR estructurado Class 3), la política corporativa exigirá desactivar el reconocimiento facial en los ajustes del sistema operativo para mantener exclusividad de huella.
- **Consecuencias:** Se mantiene compatibilidad total con los estándares modernos de Android, sin utilizar APIs obsoletas propensas a fallas en Android 12+, y se garantiza que solo sensores de alta seguridad autoricen las firmas criptográficas.

---

## ADR-002: Arquitectura Offline-First con Room y WorkManager
- **Estado:** Confirmada.
- **Contexto:** Los empleados deben poder registrar asistencia en sucursales o depósitos donde la cobertura móvil es inestable o nula. No se puede perder ningún registro ni alterar la hora original de captura.
- **Decisión:**  
  1. Toda marcación se almacena de inmediato en la base de datos local SQLite mediante Room con estado `PENDING`.
  2. Cada marcación genera en el cliente un UUID v4 (`client_event_id`).
  3. `WorkManager` gestiona la sincronización asíncrona con política de retroceso exponencial (`BackoffPolicy.EXPONENTIAL`) y restricción de conectividad de red.
  4. La API de Supabase aplica una restricción de unicidad (`UNIQUE`) sobre `client_event_id`, garantizando **idempotencia**: múltiples reintentos de envío no generarán duplicados.
- **Consecuencias:** Resiliencia total ante pérdidas de conexión; la UI responde instantáneamente al usuario sin bloquearse por peticiones de red lentas.

---

## ADR-003: Inmutabilidad de Marcaciones y Trazabilidad de Auditoría
- **Estado:** Confirmada.
- **Contexto:** Se requiere cumplir con normativas laborales y de auditoría. Si un registro original pudiera modificarse directamente, se perdería la validez jurídica de la asistencia.
- **Decisión:**  
  1. La tabla `attendance_events` es de tipo **Append-Only** (solo inserción).
  2. Políticas RLS y triggers deniegan de forma terminante las operaciones `UPDATE` y `DELETE` para todos los usuarios.
  3. Las correcciones administrativas se almacenan en una tabla independiente (`attendance_corrections`), enlazando el evento original, el ID del administrador responsable, el motivo justificado y la fecha efectiva corregida.
- **Consecuencias:** Auditoría transparente y cumplimiento garantizado de la Ley Orgánica de Protección de Datos Personales (LOPDP) de Ecuador.

---

## ADR-004: Stack Tecnológico: Android Nativo (Kotlin/Compose), Next.js y Supabase
- **Estado:** Confirmada.
- **Contexto:** El proyecto busca costo cero inicial de infraestructura, alto rendimiento nativo en Android para interactuar con biometría y Keystore, y facilidad de despliegue web.
- **Decisión:**  
  - Android: Kotlin + Jetpack Compose + Room + WorkManager + AndroidX Biometric.
  - Web: Next.js (App Router) + TypeScript + Tailwind CSS desplegado en Vercel.
  - Backend/BD: PostgreSQL en Supabase con Row Level Security (RLS) y Edge Functions.
- **Consecuencias:** Stack con soporte activo, documentación oficial masiva, costo cero en fase inicial y desacoplamiento limpio entre cliente y servidor.
