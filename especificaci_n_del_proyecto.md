# PROJECT_SPEC.md — Sistema Personal de Productividad y Gestión de Proyectos (KMP)

## 1. Visión del Proyecto
Construir una aplicación multiplataforma (**PC Escritorio + Android**) en **Kotlin Multiplatform (KMP)** y **Compose Multiplatform** diseñada para gestionar proyectos, medir tiempos reales de ejecución y analizar la productividad personal.

El sistema extrae únicamente el **20% de funciones de mayor impacto** de las mejores herramientas del mercado, eliminando la lentitud web/Electron y el ruido visual, priorizando:
* **Eficiencia extrema:** Bajo consumo de RAM (~120–220 MB en PC), ~0% CPU/GPU en reposo y arranque instantáneo.
* **Local-First + Tiempo Real a $0:** Base de datos SQLite local en cada dispositivo con sincronización en vivo vía **Supabase (capa gratuita)**.
* **Actualizaciones automáticas:** Distribución y auto-actualización integrada desde **GitHub Releases**.

---

## 2. Benchmarking: Lo Mejor del Mercado

| Referente | Qué integramos | Qué descartamos |
| :--- | :--- | :--- |
| **Trello** | Tablero **Kanban** fluido (Por hacer / En progreso / En revisión / Hecho) con *drag & drop*. | Falta de jerarquía y ausencia de métricas de tiempo. |
| **ClickUp** | Jerarquía limpia (`Área → Proyecto → Tarea → Subtarea`) y **múltiples vistas** sobre los mismos datos (Lista, Kanban, Calendario). | Sobrecarga de menús, lentitud y exceso de configuración. |
| **Asana** | Vista **"Mi Día"** enfocada, fechas límite claras e hitos (*Milestones*) de avance por proyecto. | Dependencia de integraciones externas para cronometrar. |
| **Todoist** | **Captura ultrarrápida** (atajo global de teclado en PC / widget en Android) directo al *Inbox*. | Falta de analítica profunda basada en tiempo invertido. |
| **Toggl Track** | **Cronómetro en 1 clic** integrado en cada tarea con registro exacto de sesiones. | Tener que gestionar dos aplicaciones separadas. |

---

## 3. Técnicas de Productividad Integradas

Todas las técnicas operan sobre los mismos datos de la tarea (sin módulos aislados):

1. **GTD (Getting Things Done):**
   * **Inbox (Bandeja de entrada):** Captura sin fricción en 2 segundos.
   * **Clarificación rápida:** Asignar a Proyecto, marcar como *Próxima Acción* o mover a *Algún día*.
2. **Matriz de Eisenhower:**
   * Dos atributos simples por tarea: `isUrgent` e `isImportant`.
   * Genera vista automática de 4 cuadrantes (*Hacer ya*, *Planificar*, *Delegar/Minimizar*, *Eliminar*).
3. **Regla de las 3 MITs (*Most Important Tasks*):**
   * Al iniciar el día se fijan máximo **3 tareas obligatorias** ancladas en la parte superior de "Mi Día".
4. **Cronómetro Multimodal + Timeboxing:**
   * **Modo Pomodoro:** Ciclos configurables (25/5, 50/10) con notificación no intrusiva.
   * **Modo Flujo (*Deep Work*):** Cronómetro libre hacia arriba para sesiones de concentración profunda sin interrupciones.
   * **Timeboxing:** Cada tarea permite registrar `estimatedMinutes` antes de iniciar para contrastarlo con el tiempo real.

---

## 4. Dashboard de Productividad Real

Gráficos renderizados nativamente con `Canvas` de Compose (sin librerías pesadas), alimentados por consultas SQL agregadas:

1. **Calibración (Estimado vs. Real):** Porcentaje de desviación entre el tiempo planificado y el ejecutado.
2. **Horas de Foco Neto:** Desglose diario, semanal y mensual por `Área` y `Proyecto`.
3. **Balance de Eisenhower:** Porcentaje de tiempo invertido en trabajo estratégico (*Importante, no urgente*) frente a urgencias.
4. **Mapa de Calor (*Peak Hours*):** Franjas horarias del día con mayor concentración efectiva.
5. **Tasa de Arrastre (*Carry-over*):** Porcentaje de tareas planificadas para hoy que se posponen a mañana.

---

## 5. Stack Tecnológico y Arquitectura

* **Lenguaje:** Kotlin (100% código compartido en lógica, datos y UI).
* **UI Multiplataforma:** Compose Multiplatform (Desktop JVM + Android).
* **Base de Datos Local:** SQLite vía **Room KMP** o **SQLDelight** (fuente única de verdad para la UI).
* **Sincronización en Tiempo Real ($0/mes):** **Supabase** (`supabase-kt` + PostgreSQL + Realtime WebSockets).
* **Inyección de Dependencias:** Koin (multiplataforma, ligero y sin reflexión pesada).
* **Fechas y Tiempo:** `kotlinx-datetime` (todo almacenado en UTC).

### 5.1 Estrategia de Sincronización Eficiente (2 mensajes por sesión)
Para no saturar red ni batería:
* Al dar **Play** en PC o Android, se guarda en SQLite y se envía **1 solo evento** a Supabase: `{ taskId, status: "RUNNING", startedAtUtc }`.
* El otro dispositivo recibe el evento por WebSocket y calcula el reloj localmente (`nowUtc - startedAtUtc`).
* Al **Pausar/Detener**, se envía **1 solo evento** con `endedAtUtc` y `durationSeconds`.
* Resolución de conflictos: estrategia *Last-Write-Wins* basada en `updatedAtUtc` + bandera `pendingSync` para operación 100% *offline*.

### 5.2 Estructura de Carpetas (Clean Architecture KMP)

```text
proyecto-productividad/
├── AGENTS.md
├── PROJECT_SPEC.md
├── .github/
│   └── workflows/
│       ├── ci.yml                # Tests unitarios y verificación de build en cada PR
│       └── release.yml           # Compilación y publicación en GitHub Releases (PC + Android)
├── composeApp/
│   └── src/
│       ├── commonMain/kotlin/com/app/
│       │   ├── domain/           # Entidades, Repositorios (interfaces), UseCases
│       │   ├── data/             # SQLite, Supabase SyncGateway, Mappers
│       │   ├── ui/               # Pantallas (Inbox, MyDay, Kanban, Matrix, Timer, Dashboard)
│       │   └── di/               # Módulos Koin
│       ├── desktopMain/          # Atajos de teclado, System Tray, Auto-Updater PC
│       └── androidMain/          # Foreground Service (cronómetro), Notificaciones, Auto-Updater APK
└── gradle/
```

---

## 6. Empaquetado Eficiente, GitHub CI/CD y Auto-Actualización

El objetivo es que al crear un `tag` en GitHub (ej. `v1.2.0`), **GitHub Actions** compile, empaquete y publique automáticamente las versiones de PC y Android, y ambas apps detecten e instalen la actualización sin intervención manual compleja.

### 6.1 Optimización del Paquete en PC (Desktop)
* **`jlink` (JVM recortada):** Incluye únicamente los módulos de Java necesarios, reduciendo el instalador a ~45–65 MB.
* **Flags de JVM para baja RAM:** Configurar `-XX:+UseSerialGC` y límites conservadores de heap (`-Xmx256m`) en el lanzador nativo.

### 6.2 Estrategia de Auto-Actualización en PC
* **Fase 1 (Inmediata — $0 y 100% GitHub):**
  * GitHub Actions usa `jpackage` para generar instaladores nativos (`.msi` en Windows, `.dmg` en macOS, `.deb` en Linux) y los sube a **GitHub Releases**.
  * Al abrir la app, un servicio ligero consulta `https://api.github.com/repos/<usuario>/<repo>/releases/latest`.
  * Si hay una versión mayor, muestra un indicador discreto **"Actualización disponible"** que descarga el instalador y lanza la actualización con 1 clic.
* **Fase 2 (Silenciosa / Delta — Opcional):**
  * Migrar el empaquetado a **Hydraulic Conveyor** (gratis para repositorios Open Source con licencia OSI). Genera paquetes **MSIX** (Windows), **Sparkle** (macOS) y **APT** (Linux) con **actualizaciones delta silenciosas en segundo plano** publicadas directo en GitHub Releases.

### 6.3 Estrategia de Auto-Actualización en Android
* GitHub Actions compila y firma automáticamente el archivo `app-release.apk` (usando *GitHub Secrets* para el `keystore`) y lo adjunta al mismo **GitHub Release**.
* **Opción A (Integrada en la app):** La app consulta el mismo endpoint `releases/latest` de GitHub; si detecta nueva versión, descarga el `.apk` y dispara el instalador nativo de Android (`PackageInstaller` con permiso `REQUEST_INSTALL_PACKAGES`).
* **Opción B (Cero código extra):** Instalar **Obtainium** en el teléfono Android apuntando al repositorio de GitHub para recibir y aplicar actualizaciones automáticas de cada *Release*.

---

## 7. Hoja de Ruta de Desarrollo (Fases)

* **Fase 0 — Cimientos:** Crear repositorio en GitHub, proyecto KMP base (Desktop + Android), Koin, esquema SQLite inicial y workflow `ci.yml`.
* **Fase 1 — MVP Operativo (Local):** Inbox, Áreas/Proyectos, Vista Lista y Kanban, Cronómetro (libre + Pomodoro) guardando sesiones reales en SQLite.
* **Fase 2 — Enfoque y Técnicas:** Vista "Mi Día" (3 MITs), Matriz de Eisenhower, tiempos estimados y atajos de teclado en PC / notificación persistente en Android.
* **Fase 3 — Sincronización Tiempo Real:** Integración de `supabase-kt` con sincronización *offline-first* y el protocolo de 2 mensajes para el cronómetro.
* **Fase 4 — Dashboard y Auto-Actualización:** Gráficos nativos en Canvas, exportación de respaldos JSON/CSV, workflow `release.yml` y verificador de actualizaciones en PC y Android.