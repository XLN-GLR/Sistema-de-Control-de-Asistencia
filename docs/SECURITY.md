# POLÍTICAS DE SEGURIDAD Y PRIVACIDAD (SECURITY.md)
**Proyecto:** Sistema de Control de Asistencia con Autenticación Biométrica Móvil y Plataforma Web  
**Versión:** 1.0  
**Fecha:** Noviembre 2026  

---

## 1. PRINCIPIOS FUNDAMENTALES DE SEGURIDAD

1. **Privacidad Biométrica Absoluta (Zero Biometric Transmission):**
   - El sistema **NUNCA** captura, serializa, transmite ni almacena imágenes, escaneos ni vectores matemáticos de huellas dactilares.
   - El reconocimiento biométrico es ejecutado de manera 100% aislada por el hardware especializado del dispositivo móvil (Trusted Execution Environment - TEE o enclave StrongBox) a través de la API oficial `BiometricPrompt`.
   - La aplicación únicamente recibe un token booleano de éxito/fracaso y una firma criptográfica autorizada.

2. **Defensa en Profundidad (Defense in Depth):**
   - El cliente móvil nunca confía en el entorno (dispositivo con posible root, hora alterada, conectividad interceptada).
   - El servidor nunca confía en el cliente móvil; cada evento es validado contra políticas de vinculación de dispositivos, integridad horaria y privilegios de usuario.

---

## 2. SEGURIDAD EN EL DISPOSITIVO ANDROID

### 2.1. Criptografía con Android KeyStore
- Para cada empleado vinculado se genera un par de claves asimétricas (ECDSA con curva P-256) dentro del `AndroidKeyStore`.
- Parámetros de la clave:
  - `KeyProperties.PURPOSE_SIGN`: La clave privada solo puede firmar datos.
  - `setUserAuthenticationRequired(true)`: La clave permanece bloqueada por hardware hasta que el usuario supera con éxito el prompt biométrico (`BIOMETRIC_STRONG`).
  - `setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)`: La autorización expira inmediatamente tras la operación atómica (timeout de 0 segundos).
- Cada marcación incluye un hash firmado (`biometric_signature`). El backend puede verificar que la firma proviene del par de claves público registrado para ese dispositivo.

### 2.2. Almacenamiento Seguro Local
- Los tokens de sesión (JWT) y las claves de configuración se almacenan en `EncryptedSharedPreferences` (respaldadas por la librería `androidx.security:security-crypto`).
- La base de datos local SQLite (Room) reside en el directorio privado de la aplicación (`data/data/com.asistencia.app/databases/`), inaccesible para otras aplicaciones en condiciones estándar del SO.

---

## 3. SEGURIDAD DEL BACKEND Y POLÍTICAS RLS (SUPABASE)

### 3.1. Gestión de Credenciales y Claves
- **`ANON_KEY`:** Pública por diseño. Solo permite operaciones que estén explícitamente autorizadas por las políticas RLS.
- **`SERVICE_ROLE_KEY`:** Clave con privilegios totales de superusuario. **PROHIBIDO** incluirla en el código de la app Android o en el código cliente del navegador web. Solo se utilizará en scripts de migración y Supabase Edge Functions con acceso restringido.

### 3.2. Políticas Row Level Security (RLS) Detalladas
Todas las tablas de PostgreSQL tienen RLS habilitado de manera estricta (`ALTER TABLE <tabla> ENABLE ROW LEVEL SECURITY;`):

1. **Tabla `attendance_events`:**
   - **SELECT:**
     - Empleados: `auth.uid() = employee_id` (solo leen sus propias marcaciones).
     - Supervisores: Lectura permitida si el empleado pertenece al departamento a cargo.
     - Administradores: Lectura completa.
   - **INSERT:**
     - Permitido para usuarios autenticados donde `auth.uid() = employee_id` y el `device_id` esté activo y vinculado a ese empleado.
   - **UPDATE / DELETE:**
     - **DENEGADO PARA TODOS LOS ROLES (Inmutabilidad).** Ningún rol, ni siquiera el administrador, puede modificar o borrar una marcación original.

2. **Tabla `devices`:**
   - **SELECT:** El empleado puede ver sus propios dispositivos; administradores ven todos.
   - **INSERT:** Mediante Edge Function autorizada tras validación de credenciales.
   - **UPDATE (Revocación):** Exclusivo para administradores.

---

## 4. AUDITORÍA Y TRAZABILIDAD

- **Inmutabilidad y Correcciones:** Si una marcación fue errónea (por ejemplo, el empleado olvidó marcar salida), el administrador genera un registro en `attendance_corrections` con:
  - ID del evento original vinculado.
  - ID del administrador que autoriza la corrección.
  - Marca de tiempo corregida.
  - Motivo de negocio textual detallado.
- **Logs de Auditoría Automáticos (`audit_logs`):** Triggers en PostgreSQL registran automáticamente cambios en roles de usuario, creación de turnos y revocación de dispositivos móviles.

---

## 5. CUMPLIMIENTO LEGAL (ECUADOR - LOPDP)
- Cumplimiento de los principios de lealtad, transparencia y minimización de datos (Art. 10 LOPDP).
- La empresa debe mantener un documento de política interna informando a los trabajadores que el sistema utiliza la biometría local de su dispositivo para autorizar marcaciones laborales sin almacenar sus datos biométricos en servidores de la compañía.
