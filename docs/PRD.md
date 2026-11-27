# DOCUMENTO DE REQUISITOS DEL PRODUCTO (PRD.md)
**Proyecto:** BioAsiste - Sistema de Control de Asistencia con Autenticación Biométrica Móvil y Plataforma Web  
**Nombre Comercial:** BioAsiste  
**Versión:** 1.0 (MVP)  
**Estado:** Aprobado para Planificación  

---

## 1. RESUMEN DEL PROBLEMA Y VISIÓN
### 1.1. Problemática
Pequeñas y medianas empresas (PyMEs) gestionan la asistencia de su personal mediante planillas de papel, hojas de cálculo o relojes biométricos físicos obsoletos. Esto provoca:
- Errores humanos en el registro y consolidación de horas.
- Dificultades para calcular atrasos, horas extras y ausencias justificadas.
- Posible suplantación de identidad entre compañeros ("punching for a friend").
- Costosos gastos en hardware biométrico dedicado de difícil mantenimiento.

### 1.2. Visión del Producto
Proporcionar un sistema integrado y moderno compuesto por:
1. Una **aplicación móvil Android nativa** que permite a los empleados registrar entradas y salidas autorizadas mediante la huella dactilar de su propio teléfono vinculado, con funcionamiento garantizado incluso sin conexión a Internet.
2. Una **plataforma web centralizada** para supervisores y administradores que consolida marcaciones en tiempo real, gestiona turnos, administra correcciones documentadas y exporta información lista para el cálculo de nómina.

---

## 2. USUARIOS Y PERFILES

| Rol | Descripción | Permisos Principales |
|---|---|---|
| **Empleado** | Personal operativo o administrativo que registra asistencia diaria. | Iniciar sesión, vincular dispositivo, registrar Entrada/Salida/Descansos con huella, ver historial personal, ver turnos, solicitar justificaciones. |
| **Supervisor** | Jefe de área o sucursal a cargo de un equipo. | Ver asistencia en tiempo real de su equipo, revisar incidencias/atrasos, autorizar o rechazar justificaciones de su departamento. |
| **Administrador** | Recursos Humanos / Gerencia general. | Control total: altas/bajas de empleados, configuración de turnos y tolerancias, gestión de sucursales, corrección documentada de marcaciones, auditoría y exportación de reportes a CSV. |

---

## 3. ALCANCE DEL MVP (PRODUCTO MÍNIMO VIABLE)

### 3.1. Funcionalidades Incluidas en el MVP (Fase 1 y 2)
1. **Autenticación y Vinculación de Dispositivo:**
   - Inicio de sesión con credenciales individuales (correo/contraseña).
   - Verificación de hardware de huella dactilar (`PackageManager.FEATURE_FINGERPRINT`).
   - Registro y vinculación única del teléfono del empleado (`device_id`, modelo, fecha).
2. **Registro de Asistencia con Huella Dactilar:**
   - Botón de marcación (Entrada / Salida).
   - Invocación de `BiometricPrompt` con `BIOMETRIC_STRONG` obligatorio.
   - Generación de firma criptográfica local mediante `AndroidKeyStore`.
3. **Resiliencia Offline-First:**
   - Persistencia local en SQLite con Room.
   - Generación de UUID único (`client_event_id`) en el teléfono para garantizar idempotencia.
   - Sincronización en segundo plano con WorkManager con retroceso exponencial.
4. **Plataforma Web Administrativa:**
   - Panel de control en tiempo real con marcaciones del día.
   - Módulo de gestión de empleados y asignación de turnos básicos.
   - Módulo de correcciones manuales con auditoría obligatoria (motivo, responsable, fecha).
   - Exportación de asistencia a formato CSV para procesamiento de nómina.

### 3.2. Fuera del Alcance Inicial (Exclusiones Explícitas)
- Hardware externo: Llaveros RFID, tarjetas de proximidad, microcontroladores ESP32/Arduino/Raspberry Pi.
- Métodos biométricos no deseados: Reconocimiento facial, escaneo de iris, fotos selfie de validación.
- Geolocalización invasiva: Monitoreo GPS continuo, geofencing en segundo plano, rastreo de rutas.
- Módulos administrativos no requeridos: Motor completo de liquidación salarial/nómina, facturación electrónica, contabilidad general.
- Plataformas secundarias: Aplicación iOS, soporte para tablets sin sensor de huella.
- Modelo de negocio: Arquitectura Multi-tenant SaaS compleja para múltiples empresas independientes (el MVP es para una empresa con múltiples departamentos/sucursales).

---

## 4. REGLAS DE NEGOCIO FUNDAMENTALES

1. **Inmutabilidad de Marcaciones Originales:**  
   Una vez que una marcación ingresa a la base de datos central, **jamás se modifica ni se elimina físicamente**. Las correcciones se registran como eventos suplementarios en la tabla `attendance_corrections`.
2. **Dispositivo Único por Empleado:**  
   Un empleado solo puede tener un dispositivo activo a la vez para registrar asistencia. Si cambia de teléfono, el administrador debe revocar el dispositivo anterior.
3. **Control de Manipulación Horaria (Anti-Tampering):**  
   Toda marcación almacena la fecha/hora capturada localmente (`timestamp_captured`) y la hora de recepción en el servidor (`timestamp_received`). Si la discrepancia supera los 5 minutos, el sistema la cataloga como `TIME_DRIFT_ALERT`.
4. **Idempotencia:**  
   Si una marcación se reenvía varias veces debido a fallas de red, el servidor rechaza duplicados basándose en el `client_event_id` único sin generar errores en el cliente.
5. **Autenticación Biométrica Estricta:**  
   No se admite ingresar PIN del teléfono en lugar de la huella para las marcaciones laborales. Si el sensor falla reiteradamente, el empleado debe notificar al supervisor para registrar una corrección documentada.

---

## 5. CRITERIOS DE ACEPTACIÓN GLOBALES
- [ ] La app Android se instala y valida que el dispositivo cuenta con lector de huella dactilar.
- [ ] La marcación de entrada requiere de forma obligatoria la autenticación biométrica exitosa.
- [ ] Con el teléfono en Modo Avión, la marcación se guarda localmente en Room y notifica al usuario "Guardado sin conexión".
- [ ] Al reactivar la conexión a Internet, WorkManager sincroniza automáticamente el evento con Supabase.
- [ ] El panel web muestra la nueva marcación en menos de 3 segundos tras la sincronización.
- [ ] Un usuario con rol Empleado no puede acceder a las pantallas de configuración de turnos ni ver marcaciones de otros empleados.
- [ ] El administrador puede exportar el reporte de asistencia en formato `.csv` con filtros de fecha y departamento.
