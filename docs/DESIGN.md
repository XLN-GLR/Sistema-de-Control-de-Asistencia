# SISTEMA DE DISEÑO (DESIGN.md)
**Proyecto:** Sistema de Control de Asistencia con Autenticación Biométrica Móvil y Plataforma Web  
**Versión:** 1.0  
**Enfoque:** Funcional, sobrio, profesional, accesible y de alta legibilidad.  

---

## 1. PRINCIPIOS DE DISEÑO
1. **Claridad Inmediata:** La marcación de asistencia debe ser una acción sin fricción. El empleado debe saber en menos de 2 segundos si su entrada/salida fue registrada con éxito o si se encuentra pendiente de sincronización.
2. **Jerarquía Visual Sobria:** Uso de una paleta neutra basada en Slate y Azul Marino para interfaces administrativas, reservando colores cromáticos exclusivamente para indicar estados de asistencia (Puntual, Atraso, Ausencia, Sincronizado, Pendiente).
3. **Consistencia Multiplataforma:** La aplicación móvil (Material Design 3 con Jetpack Compose) y el panel web (Tailwind CSS) comparten las mismas convenciones cromáticas, iconografía y estados.

---

## 2. PALETA DE COLORES Y TOKENS

### 2.1. Colores Principales (Brand & Neutrals)
- **Primary (Azul Corporativo):** `#1E3A8A` (Tailwind `blue-900`) / Modo Claro: Confianza, autoridad y profesionalismo.
- **Primary Variant:** `#2563EB` (Tailwind `blue-600`) / Interacciones, botones de acción primaria.
- **Background App/Web:** `#F8FAFC` (Tailwind `slate-50`) / Fondo general limpio y descansado.
- **Surface / Card:** `#FFFFFF` (Blanco puro) / Tarjetas, contenedores, modales.
- **Text Primary:** `#0F172A` (Tailwind `slate-900`) / Títulos y datos de alta jerarquía.
- **Text Secondary:** `#475569` (Tailwind `slate-600`) / Etiquetas, subtítulos y metadatos.
- **Border / Divider:** `#E2E8F0` (Tailwind `slate-200`) / Separadores de tabla y contornos de inputs.

### 2.2. Colores Semánticos de Estado
- **Éxito / Sincronizado / A Tiempo:** `#059669` (Tailwind `emerald-600`) - Badge verde.
- **Atraso / Advertencia / Desfase Horario:** `#D97706` (Tailwind `amber-600`) - Badge ámbar.
- **Error / Ausencia / Rechazado:** `#DC2626` (Tailwind `red-600`) - Badge rojo.
- **Pendiente de Sincronización (Modo Offline):** `#4B5563` (Tailwind `gray-600`) - Badge gris / icono de nube con reloj.

---

## 3. TIPOGRAFÍA
- **Fuente Principal:** `Inter` o la fuente estándar de sistema (`Roboto` en Android, `sans-serif` moderna en Web).
- **Escala Tipográfica:**
  - `Display / H1`: 24px (Mobile) / 30px (Web) - Semibold (700)
  - `Title / H2`: 18px (Mobile) / 22px (Web) - Medium (600)
  - `Body Regular`: 14px - Regular (400) - Lectura general, tablas de datos.
  - `Body Medium / Bold`: 14px - SemiBold (600) - Nombres de empleados, horas marcadas.
  - `Caption / Badges`: 12px - Medium (500) - Estados, etiquetas auxiliares, notas.

---

## 4. COMPONENTES MÓVILES (JETPACK COMPOSE)

### 4.1. Pantalla de Marcación (Home / Clock-in)
- **Reloj Digital Central:** Muestra hora en formato 24h (`HH:mm:ss`) con tipografía grande y clara.
- **Tarjeta de Estado del Empleado:**
  - Nombre completo del trabajador.
  - Turno asignado hoy (ej. "08:00 - 17:00").
  - Última marcación registrada (ej. "Entrada: 07:58 AM - Confirmada").
- **Botón Principal de Marcación:**
  - Botón prominente con icono de huella dactilar.
  - Estados: Activo ("Marcar Entrada" / "Marcar Salida"), Deshabilitado durante carga, Indicador de reintento si la biometría es rechazada.
- **Barra de Estado de Conexión:**
  - Banner no intrusivo en la parte superior:
    - Verde: "En línea - Sincronizado".
    - Ámbar: "Modo sin conexión - Las marcaciones se enviarán al recuperar la red (X pendientes)".

### 4.2. Modal de Autenticación Biométrica
- Implementado mediante la hoja nativa estándar del sistema operativo (`BiometricPrompt` de Android).
- Título: "Confirmar Marcación".
- Subtítulo: "Coloca tu huella en el sensor para autorizar la marcación de asistencia".
- Sin opción de ingreso de contraseña o PIN secundario.

---

## 5. COMPONENTES WEB (NEXT.JS & TAILWIND)

### 5.1. Dashboard Principal (Monitoreo en Tiempo Real)
- **Métricas Clave (KPI Cards):**
  - Total Empleados Activos.
  - Asistencias del Día.
  - Atrasos Registrados.
  - Ausencias Pendientes de Justificar.
- **Tabla de Marcaciones Recientes:**
  - Columnas: Empleado | Sucursal/Dpto | Tipo Evento | Hora Capturada | Hora Servidor | Estado Sincronización | Acciones.
  - Fila resaltada con badge ámbar cuando existe `TIME_DRIFT_ALERT`.
- **Filtros Rápidos:** Por fecha, por departamento, por estado de puntualidad.

### 5.2. Estados del Sistema
- **Loading:** Esqueletos de carga (*skeleton loaders*) sutiles en lugar de spinners molestos.
- **Empty States:** Mensaje claro con ilustración SVG mínima (ej. "No hay marcaciones registradas para la fecha seleccionada").
- **Error States:** Alerta descriptiva con acción recomendada (ej. "Error al cargar datos. Verificar conexión a Supabase [Reintentar]").
- **Modal de Corrección Administrativa:** Formulario obligatorio que exige: Tipo de marcación, Fecha/Hora corregida y Campo de texto justificado de motivo.
