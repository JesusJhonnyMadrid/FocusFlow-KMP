# AGENTS.md — Reglas de Ingeniería, Clean Code y Optimización de Tokens IA

> **Propósito:** Este archivo es el contrato operativo entre el desarrollador y cualquier asistente/agente de IA (Cursor, Claude Code, GitHub Copilot, Gemini CLI, Windsurf, Aider). Su objetivo es producir software limpio, mantenible y de alto rendimiento utilizando **la menor cantidad posible de tokens de alta señal**.

---

## 1. Principios de Context Engineering (Optimización de Tokens)

En el desarrollo asistido por IA moderno, enviar más código **degrada** la precisión (*Context Rot* y efecto *Lost in the Middle*) y multiplica el costo/latencia. Sigue estas reglas estrictamente:

### 1.1 Divulgación Progresiva (*Just-in-Time Retrieval*)
* **NO leer el repositorio completo** al iniciar una tarea.
* Lee primero este `AGENTS.md` y el árbol de carpetas relevante.
* Abre únicamente los archivos directamente involucrados en el cambio: la **interfaz/contrato**, el **archivo a modificar** y su **test unitario**.
* Si necesitas entender otro módulo, lee solo sus firmas públicas (`interface`, `data class`, `sealed interface`), nunca su implementación interna salvo que sea imprescindible.

### 1.2 Flujo de Trabajo en 3 Fases (*Plan → Diff → Verify*)
1. **Plan (sin escribir código):** Antes de tocar archivos en tareas medianas o grandes, presenta un plan breve (máximo 5–8 viñetas) indicando qué archivos se crearán/editarán y por qué.
2. **Edición quirúrgica (*Diffs*):** Genera únicamente los cambios necesarios. No reescribas archivos completos si solo cambia una función.
3. **Verificación:** Ejecuta o propone tests unitarios focalizados (incluyendo casos borde) para validar el cambio.

### 1.3 Gestión de Ventana de Contexto
* **Una tarea = Una sesión:** Al terminar una funcionalidad o *bugfix*, compacta el resumen de decisiones y abre una conversación nueva para evitar arrastrar historial obsoleto (*Context Poisoning*).
* **Cero ruido:** No pegues logs completos de compilación (envía solo las últimas 20–30 líneas con el *stack trace* real). Ignora carpetas autogeneradas (`build/`, `.gradle/`, `.idea/`).
* **Prioridad de posición:** Coloca siempre las restricciones críticas y el objetivo principal al inicio o al final del prompt.

---

## 2. Reglas de Clean Code (Kotlin)

El código se escribe una vez y se lee cientos de veces (por humanos y por IA). Un código limpio también **ahorra tokens**.

* **Archivos pequeños y cohesivos:** Máximo **200–250 líneas por archivo**. Si un archivo crece más, divídelo por responsabilidad.
* **Funciones cortas:** Idealmente **< 25–30 líneas** con un único nivel de abstracción. Usa *early returns* para evitar anidamientos profundos (`if` dentro de `if`).
* **Nombres autoexplicativos:** Evita abreviaturas crípticas (`usr`, `tsk`, `calc`). Usa verbos para acciones (`StartTimerUseCase`, `calculateFocusMinutes`) y sustantivos claros para modelos (`TimeSession`, `DailyMetrics`).
* **Inmutabilidad por defecto:** Usa `val`, `data class` y colecciones inmutables (`List`, `Map`). Evita estados mutables compartidos.
* **Tipado fuerte y Null-Safety:** Modela estados con `sealed interface` / `enum class` en lugar de `Boolean` ambiguos o `String` mágicos. Prohibido usar `!!` (salvo en tests justificados).
* **Comentarios solo para el "Por qué":** No comentes *qué* hace el código (el código debe explicarse solo). Comenta únicamente decisiones no obvias, *workarounds* de plataforma o reglas de negocio críticas.

---

## 3. Arquitectura Limpia (Clean Architecture + MVI/MVVM)

El proyecto sigue la regla de dependencia estricta: **las capas internas nunca conocen a las externas**.

```text
[ UI / Presentation ]  --->  [ Domain (Núcleo Puro) ]  <---  [ Data / Infrastructure ]
 (Compose, ViewModel)        (Entities, UseCases,            (SQLite, Supabase,
                              Repository Interfaces)          SystemClock, Updater)
```

### Reglas por Capa
1. **`domain/` (100% Kotlin puro):**
   * Prohibido importar librerías de Android, Compose, SQLite, Ktor o Supabase.
   * Contiene: `model/` (entidades), `repository/` (interfaces), `usecase/` (una clase por acción de negocio).
2. **`data/` (Implementación y Adaptadores):**
   * Implementa las interfaces de `domain/repository/`.
   * **Local-First obligatorio:** Toda lectura de UI viene del SQLite local (`Flow`). La nube (`Supabase`) es solo un adaptador de sincronización en segundo plano (`SyncGateway`).
   * Mapea siempre DTOs/Entidades de BD a modelos de dominio (`toDomain()` / `toEntity()`).
3. **`ui/` (Presentación Reactiva):**
   * Pantallas divididas en: `Screen` (conectado al `ViewModel`) + `Content` (Composable puro y *stateless*, fácil de previsualizar y testear).
   * Un solo `StateFlow<UiState>` inmutable por pantalla y eventos explícitos (`UiEvent`).
   * **Cero lógica de negocio en Composables.**

---

## 4. Reglas de Rendimiento (RAM, CPU y GPU)

Esta aplicación corre todo el día junto a herramientas de trabajo pesadas; la eficiencia es un requisito funcional:

* **Recomposición localizada en Compose:** Nunca pases un estado que cambia cada segundo (como el cronómetro) a la raíz de la pantalla. Aíslalo en un Composable hoja que lea su propio `StateFlow` o `derivedStateOf`.
* **Cálculo de tiempo por `Instant`:** Nunca acumules segundos con `delay(1000)` en memoria. Guarda `startedAtUtc` y calcula `Clock.System.now() - startedAtUtc`. Si la ventana se minimiza, detén el *ticker* visual (0% CPU/GPU).
* **Consultas agregadas en SQL:** Los cálculos del Dashboard (`SUM`, `AVG`, `GROUP BY`) se ejecutan en SQLite, nunca cargando miles de filas en RAM para filtrarlas en Kotlin.
* **Corrutinas estructuradas:** Todo trabajo de BD o red va en `Dispatchers.IO`; el hilo principal (`Main`) es exclusivo para renderizado.

---

## 5. Convenciones de Git y Control de Calidad

* **Commits semánticos (Conventional Commits):**
  * `feat(timer): agregar modo pomodoro configurable`
  * `fix(sync): evitar duplicados al reconectar websocket`
  * `refactor(domain): extraer cálculo de métricas semanales`
  * `perf(ui): aislar recomposición del reloj en barra superior`
  * `chore(ci): configurar workflow de release para windows y android`
* **Ramas:** `main` (siempre compilable y desplegable), `dev` (integración), `feat/<nombre>` o `fix/<nombre>`.
* **Definición de Hecho (DoD):** El código compila en `desktop` y `android`, pasa los tests unitarios de `domain` y no introduce dependencias prohibidas entre capas.