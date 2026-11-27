# BioAsiste - Sistema de Control de Asistencia con Autenticación Biométrica Móvil y Plataforma Web

Sistema integral de gestión y control de asistencia laboral para pequeñas y medianas empresas. Permite a los empleados registrar sus entradas y salidas desde sus dispositivos móviles Android compatibles mediante autenticación obligatoria por huella dactilar, con soporte total para trabajo sin conexión a Internet (Offline-First) y sincronización automática hacia una plataforma web centralizada de administración, supervisión y auditoría.

---

## Arquitectura y Stack Tecnológico

- **Aplicación Móvil (Android):**
  - Lenguaje: Kotlin
  - Interfaz: Jetpack Compose
  - Biometría: `androidx.biometric.BiometricPrompt` (`BIOMETRIC_STRONG`)
  - Criptografía: Android KeyStore
  - Persistencia Local: Room Database (SQLite)
  - Sincronización en Segundo Plano: Android WorkManager
  - Comunicación de Red: Supabase Kotlin / OkHttp

- **Plataforma Web (Administración):**
  - Framework: Next.js 14+ (App Router)
  - Lenguaje: TypeScript
  - Estilos: Tailwind CSS
  - Despliegue: Vercel

- **Backend y Base de Datos:**
  - Base de Datos: PostgreSQL (Supabase)
  - Autenticación: Supabase Auth (JWT con roles)
  - Seguridad: Row Level Security (RLS) estricto
  - Lógica Servidor: Supabase Edge Functions (Deno / TypeScript)

---

## Estructura del Repositorio

```
giler-proyecto-17/
├── docs/                      # Documentación técnica obligatoria del proyecto
│   ├── PRD.md                 # Requisitos del producto y reglas de negocio
│   ├── ARCHITECTURE.md        # Arquitectura técnica y modelo de datos
│   ├── DESIGN.md              # Sistema de diseño e interfaces
│   ├── TEST_PLAN.md           # Estrategia de pruebas y calidad
│   ├── SECURITY.md            # Políticas de seguridad, RLS y privacidad
│   ├── DECISIONS.md           # Registro de decisiones de arquitectura (ADR)
│   ├── MEMORY.md              # Estado vivo del proyecto y seguimiento
│   ├── RESEARCH.md            # Investigación técnica y viabilidad oficial
│   └── PROMPT_TEMPLATE.md     # Plantilla estandarizada para tareas
├── AGENTS.md                  # Reglas maestras persistentes para Antigravity
├── TASKS.md                   # Plan maestro de tareas y desglose granular
├── android/                   # Código de la aplicación nativa Android
├── web/                       # Código de la plataforma web administrativa
└── supabase/                  # Migraciones de base de datos y Edge Functions
```

---

## Metodología de Desarrollo

El desarrollo se realiza mediante incrementos pequeños, verificables y documentados (Vibe Coding metodológico) siguiendo el ciclo obligatorio:
1. **LEER** documentación y contexto.
2. **ENTENDER** alcance y restricciones.
3. **PLANIFICAR** pasos específicos.
4. **IMPLEMENTAR** únicamente en archivos autorizados.
5. **PROBAR** compilación y criterios de aceptación.
6. **REVISAR** contra PRD y SECURITY.
7. **CORREGIR** fallos detectados.
8. **CONFIRMAR** cambios realizados.
9. **DOCUMENTAR** en `TASKS.md` y `MEMORY.md`.
