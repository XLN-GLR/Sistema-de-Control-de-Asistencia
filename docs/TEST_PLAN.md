# PLAN DE PRUEBAS Y CALIDAD (TEST_PLAN.md)
**Proyecto:** Sistema de Control de Asistencia con Autenticación Biométrica Móvil y Plataforma Web  
**Versión:** 1.0  
**Fecha:** Noviembre 2026  

---

## 1. OBJETIVO DEL PLAN DE PRUEBAS
Garantizar la estabilidad, precisión horaria, seguridad criptográfica y resiliencia del sistema de control de asistencia, validando rigurosamente que las marcaciones capturadas en dispositivos Android se preserven sin conexión y se reflejen fielmente en la plataforma web.

---

## 2. NIVELES DE PRUEBA

### 2.1. Pruebas Unitarias (Android & Web)
- **Android (JUnit 5 + MockK + Kotlinx-Coroutines-Test):**
  - Lógica de casos de uso (`RecordAttendanceUseCase`).
  - Formateo y validación de marcas de tiempo UTC.
  - Lógica de estados de la base de datos Room (`AttendanceDaoTest` con base de datos en memoria `Room.inMemoryDatabaseBuilder`).
  - Mapeo de DTOs y serialización de modelos de red.
- **Web (Vitest / Jest):**
  - Validaciones de formularios de turnos y tolerancias.
  - Funciones de cálculo de atrasos, horas extraordinarias y descansos.
  - Transformación y exportación de datos a formato CSV para nómina.

### 2.2. Pruebas de Integración y Sincronización Offline
- **WorkManager Testing:**
  - Uso de `WorkManagerTestInitHelper` para simular condiciones de red (`NetworkType.CONNECTED`, `NetworkType.UNMETERED`).
  - Validación del encolamiento con retroceso exponencial (`BackoffPolicy`).
- **Pruebas de Resiliencia Sin Conexión (Offline Scenario Testing):**
  1. Habilitar Modo Avión en el emulador/dispositivo.
  2. Ejecutar marcación biométrica -> Verificar que se inserte en Room con `sync_status = PENDING`.
  3. Cerrar y reiniciar la app -> Verificar que el registro persiste y la UI muestra "1 marcación pendiente".
  4. Desactivar Modo Avión -> Verificar que `WorkManager` dispara la petición HTTP a Supabase.
  5. Verificar que el registro local actualiza su estado a `SYNCED`.
  6. Verificar que la base de datos de Supabase contiene el registro con idéntico `client_event_id`.

### 2.3. Pruebas End-to-End (E2E Web con Playwright)
- Inicio de sesión con perfiles diferenciados (`admin`, `supervisor`, `employee`).
- Creación de un turno con horarios de entrada, salida y tolerancia.
- Visualización en tiempo real de una nueva marcación sincronizada.
- Ejecución de una corrección documentada de asistencia por parte del administrador.
- Descarga y verificación del archivo CSV de asistencia.

### 2.4. Pruebas de Seguridad y Anti-Manipulación
- **Prueba de Idempotencia:** Enviar dos peticiones simultáneas con el mismo `client_event_id`. El backend debe responder exitosamente a ambas sin generar un registro duplicado en la base de datos.
- **Prueba de Manipulación Horaria (Time-Drift):** Simular el envío de un evento con `timestamp_captured` con 2 horas de retraso/adelanto intencional respecto a la hora del servidor. Verificar que el servidor marca el evento con `TIME_DRIFT_ALERT`.
- **Prueba de Privilegios RLS:** Intentar realizar una llamada `DELETE` o `UPDATE` directa a la tabla `attendance_events` utilizando el token de un empleado. La operación debe ser rechazada con código `403 Forbidden` / 0 filas afectadas por RLS.

---

## 3. MATRIZ DE CRITERIOS DE ACEPTACIÓN POR REBANADA (SLICE)

| ID | Escenario de Prueba | Comportamiento Esperado | Criterio de Pase |
|---|---|---|---|
| **TC-01** | Inicio de sesión móvil con credenciales válidas | El token JWT se almacena de forma segura en `EncryptedSharedPreferences`. | Redirección a la pantalla de marcación. |
| **TC-02** | Detección de hardware de huella dactilar | Si el teléfono carece de lector de huella, el onboarding se bloquea. | Mensaje de advertencia claro al usuario. |
| **TC-03** | Marcación con autenticación biométrica exitosa | `BiometricPrompt` valida la huella y genera firma en Keystore. | Marcación registrada y confirmada. |
| **TC-04** | Cancelación o fallo reiterado de huella | Si el usuario cancela el diálogo o usa un dedo no registrado, la marcación no se crea. | Estado local intacto; registro no generado. |
| **TC-05** | Marcación en Modo Avión (Offline) | El evento se almacena en Room con estado `PENDING`. | La interfaz muestra confirmación local. |
| **TC-06** | Recuperación de red y sincronización automática | `WorkManager` envía el lote de pendientes al reconectarse. | El estado pasa a `SYNCED` en el teléfono. |
| **TC-07** | Visualización en el panel administrativo web | La marcación aparece en la tabla del panel de control web. | Datos legibles: empleado, hora y tipo de evento. |
