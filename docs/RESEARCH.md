# INVESTIGACIÓN TÉCNICA Y VIABILIDAD (RESEARCH.md)
**Proyecto:** Sistema de Control de Asistencia con Autenticación Biométrica Móvil y Plataforma Web  
**Fecha:** Noviembre 2026  
**Estado:** Documento de Referencia e Investigación Oficial  

---

## 1. INVESTIGACIÓN BIOMÉTRICA EN ANDROID (HUELLA DACTILAR)

### 1.1. Contexto y Requisito del Proyecto
El proyecto requiere que el **único mecanismo biométrico** para autorizar marcaciones de asistencia sea la **huella dactilar**, descartando de manera estricta el reconocimiento facial, de iris o patrones de cámara.

### 1.2. Evolución de las APIs de Biometría en Android
1. **API 23 a 27 (Android 6.0 Marshmallow a Android 8.1 Oreo):**
   - API: `android.hardware.fingerprints.FingerprintManager` / `FingerprintManagerCompat`.
   - Característica: Estaba ligada estrictamente al hardware de huella dactilar (`hasEnrolledFingerprints()`, `isHardwareDetected()`).
   - Estado actual: **DEPRECADA** oficialmente por Google a partir de Android 9.0 (API 28). No cuenta con soporte moderno, no es compatible con Jetpack Compose de forma nativa, no se actualiza para nuevos estándares criptográficos de Keystore, y Google desaconseja terminantemente su uso en aplicaciones nuevas.

2. **API 28+ (Android 9.0 Pie en adelante y librería `androidx.biometric:biometric`):**
   - API: `androidx.biometric.BiometricPrompt` y `BiometricManager`.
   - Característica: Arquitectura unificada, segura y administrada por el Sistema Operativo.
   - Principio de diseño de Google: **Agnóstica de modalidad** (*Modality-agnostic*). Android no categoriza los sensores por su tipo físico (huella vs. rostro vs. iris), sino por su **nivel de seguridad criptográfica y tasa de error biométrico (Spoof Acceptance Rate - SAR / Imposter Acceptance Rate - IAR)**:
     - **Class 3 (BIOMETRIC_STRONG):** SAR < 7%, requiere hardware dedicado con enclave seguro (TEE / StrongBox). Incluye sensores de huella dactilar de hardware y escaneo facial 3D avanzado por infrarrojos estructurados (p. ej., Google Pixel 4, ciertos dispositivos premium).
     - **Class 2 (BIOMETRIC_WEAK):** SAR entre 7% y 20%. Incluye la inmensa mayoría de reconocimientos faciales 2D basados en la cámara frontal estándar (comunes en teléfonos de gama media y baja).
     - **Class 1 (CONVENIENCE):** SAR > 20%, solo para desbloqueo de pantalla informal.

### 1.3. Limitación Técnica Identificada
> **Limitación Oficial:**  
> `BiometricPrompt.PromptInfo.Builder` **no dispone** de un parámetro para filtrar modalidades individuales como `setAllowedModalities(FINGERPRINT_ONLY)`.  
> Al invocar `.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)`, el sistema Android presentará cualquier sensor biométrico Class 3 enrolado en el teléfono. Si el dispositivo cuenta con lector de huella y además cuenta con desbloqueo facial Class 3 enrolado, el sistema operativo puede desplegar o activar el reconocimiento facial.

### 1.4. Análisis de la Realidad del Parque Móvil
- El 95%+ de los dispositivos Android corporativos y comerciales de gama media/baja (Samsung serie A, Xiaomi Redmi, Motorola serie G) utilizan reconocimiento facial 2D por cámara web, el cual está clasificado como **BIOMETRIC_WEAK** (Class 2).
- Por lo tanto, al configurar estrictamente `BIOMETRIC_STRONG`, **se bloquea automáticamente el reconocimiento facial 2D** en prácticamente todo el parque móvil estándar.
- Solo dispositivos de gama ultra-alta con sensores de hardware 3D (IR) podrían clasificar su rostro como `BIOMETRIC_STRONG`.

### 1.5. Estrategia Técnica Recomendada (Sin hacks ni APIs obsoletas)
Para cumplir con el requisito de autenticación por huella dactilar de forma limpia, robusta y mantenible:

1. **Detección de Hardware de Huella en Onboarding:**
   ```kotlin
   val packageManager = context.packageManager
   val hasFingerprintHardware = packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
   if (!hasFingerprintHardware) {
       // Bloquear registro del dispositivo: no compatible
   }
   ```
2. **Validación de Enrolamiento de Huella:**
   - La aplicación exige que el dispositivo cuente con hardware de huella verificado.
   - Se utiliza `BiometricPrompt` restringido con `BiometricManager.Authenticators.BIOMETRIC_STRONG`.
   - Se desactiva el fallback a PIN, patrón o contraseña del sistema (`DEVICE_CREDENTIAL` queda explícitamente excluido para el registro de marcaciones).
3. **Criptografía Ligada a la Biometría (Android Keystore):**
   - Se genera un par de claves asimétricas (ECDSA o RSA) en el `AndroidKeyStore`.
   - Se configura `setUserAuthenticationRequired(true)` con validez por operación (`AUTH_BIOMETRIC_STRONG`).
   - Cada marcación genera una firma criptográfica autorizada en el enclave de seguridad.
4. **Política de Dispositivo Corporativo / Vinculación:**
   - Durante la vinculación inicial del empleado con su teléfono, la plataforma valida las características del dispositivo.
   - En la política interna y manual de uso se establece: "El dispositivo debe registrarse con autenticación por huella dactilar. En dispositivos con reconocimiento facial 3D, dicho método debe desactivarse en los ajustes del sistema para este perfil".
5. **Decisión:** No recurrir a la API obsoleta `FingerprintManager` porque introduce vulnerabilidades de compatibilidad en Android 12, 13, 14 y 15+, no interactúa con Compose de forma segura y será rechazada en revisiones modernas de Google Play.

---

## 2. INVESTIGACIÓN DE LA ARQUITECTURA OFFLINE-FIRST (ANDROID)

### 2.1. Componentes Clave
1. **Android Room Database (SQLite ORM):**
   - Almacenamiento local seguro de eventos de marcación.
   - Campo `sync_status` con valores: `PENDING`, `SYNCED`, `FAILED`.
   - Clave primaria local: `client_event_id` (UUID v4 generado localmente al momento del clic/evento biométrico). Esto garantiza **idempotencia total** al llegar al servidor.
2. **Android WorkManager:**
   - Estándar recomendado por Google para tareas en segundo plano diferibles y garantizadas.
   - Restricciones: `NetworkType.CONNECTED`.
   - Política de reintentos: Retroceso exponencial (`BackoffPolicy.EXPONENTIAL`), evitando saturar el servidor o drenar la batería.
   - Ejecución garantizada incluso si el usuario cierra la aplicación o reinicia el teléfono móvil.
3. **Prevención de Alteración Horaria (Time Drift):**
   - El empleado no debe poder burlar el horario cambiando la hora de su teléfono en ajustes.
   - La aplicación registra:
     - `timestamp_captured`: Fecha/hora local UTC generada al momento de la marcación.
     - `elapsed_realtime`: Tiempo desde el arranque del dispositivo (`SystemClock.elapsedRealtime()`), el cual no se ve afectado por cambios manuales en el reloj del sistema.
   - El servidor registra:
     - `timestamp_received`: Fecha/hora del servidor en el momento exacto en que ingresa la petición HTTP.
   - Regla de auditoría: Si `|timestamp_received - timestamp_captured| > 5 minutos`, el registro se marca con bandera `TIME_DRIFT_ALERT` para revisión administrativa en el panel web.

---

## 3. INVESTIGACIÓN DEL BACKEND (SUPABASE & POSTGRESQL)

### 3.1. Capacidades y Ajuste a Requerimientos
1. **PostgreSQL con Row Level Security (RLS):**
   - Proporciona seguridad granular a nivel de fila.
   - Permite que los empleados solo lean sus propios registros (`auth.uid() = employee_id`).
   - Regla Append-Only: Las políticas RLS y los triggers de base de datos impiden `UPDATE` y `DELETE` sobre la tabla `attendance_events`. Cualquier cambio debe ser una fila nueva en `attendance_corrections`.
2. **Supabase Auth:**
   - Autenticación segura mediante correo/contraseña o identificador corporativo.
   - Emisión de JWT estándar con claims de rol (`employee`, `supervisor`, `admin`).
3. **Supabase Edge Functions (Deno / TypeScript):**
   - Lógica de negocio crítica que no debe delegarse al cliente móvil ni exponerse directamente:
     - Validación de token de dispositivo vinculado.
     - Detección de drift horario.
     - Ingesta por lotes (batch sync) idempotente.

### 3.2. Viabilidad y Costos
- **Supabase Free Tier:**
  - Base de datos de 500 MB (suficiente para cientos de miles de registros de texto/asistencia).
  - 50,000 usuarios activos mensuales.
  - 500,000 invocaciones de Edge Functions al mes.
  - Costo inicial: **$0 USD**.
- **Vercel Free Tier:**
  - Despliegue de Next.js sin costo para proyectos no comerciales o prototipos iniciales.
  - Costo inicial: **$0 USD**.

---

## 4. INVESTIGACIÓN LEGAL: PROTECCIÓN DE DATOS PERSONALES (ECUADOR)

### 4.1. Marco Jurídico
- **Ley Orgánica de Protección de Datos Personales (LOPDP) de Ecuador (Registro Oficial Suplemento 459 de 26-may.-2021).**
- El Artículo 25 clasifica los datos biométricos orientados a identificar de manera unívoca a una persona como **categoría especial de datos (datos sensibles)**.

### 4.2. Cumplimiento por Diseño (Privacy by Design)
1. **No almacenamiento centralizado de biometría:**
   - El sistema **NUNCA** captura, transporta, almacena ni procesa imágenes o plantillas de huellas dactilares en el servidor ni en la base de datos de Supabase.
   - La huella dactilar reside exclusivamente en el enclave seguro del teléfono del trabajador (Android Keystore / TEE).
2. **Consentimiento Informado y Finalidad Laboral:**
   - El empleador debe contar con una cláusula de autorización de tratamiento de datos personales para control de jornada laboral (Art. 7 y 8 LOPDP).
3. **Trazabilidad y Auditoría:**
   - Toda corrección manual de una marcación debe registrar el ID del administrador responsable, el motivo de negocio y la marca de tiempo (Art. 52 LOPDP).
