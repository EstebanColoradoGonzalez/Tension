# Casos de Prueba — Historia #61: Ritmo claro en el cardio

## Precondiciones y Datos Base

- **D1:** instalación fresca, sin bicicletas completadas.
- **D2:** 10 bicicletas completadas.
- **RN-n:** regla de negocio número *n* de `historia.md`.

## Casos de Prueba

### QA-01: Línea de ritmo en la tarjeta

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-61.01, RN-3
- **Datos de prueba:**

  | Datos | Rutina | Línea |
  |---|---|---|
  | D1 | 1 | "Ritmo medio: puedes decir frases cortas" |
  | D1 | 5 | "Ritmo cómodo: puedes conversar" |
  | D1 | 3 | "Ritmo muy ligero: respiras casi normal" |
  | D2, con intervalos en marcha (solo sesión) | 1 | "Alterna 30 s rápidos y 60 s muy lentos" |

- **Pasos:**
  1. Abrir el preview y la sesión de cada rutina.
- **Resultado esperado:** La tarjeta muestra la línea de la tabla, y su tiempo y tipo son los de antes.

### QA-02: Guía completa por tipo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-61.02, CA-61.03, CA-61.04, CA-61.05, RN-1, RN-2
- **Precondiciones:** D1 para las rutinas 1, 5 y 3; D2 para intervalos.
- **Pasos:**
  1. Abrir la cuenta regresiva de cada tipo.
  2. Comparar "Postura", "Ritmo" y "Esfuerzo" con los criterios.
  3. Pulsar Iniciar y revisar de nuevo.
- **Resultado esperado:** Los tres apartados muestran los textos exactos antes y después de iniciar.

### QA-03: Cambiar entre Zona 2 e Intervalos

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** CA-61.06
- **Precondiciones:** D2, Rutina 1 sin iniciar.
- **Pasos:**
  1. Elegir Intervalos y luego Zona 2.
- **Resultado esperado:** "Ritmo" y "Esfuerzo" cambian con cada elección. "Postura" no cambia.

### QA-04: No se registra nada nuevo

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-61.07, RN-2
- **Precondiciones:** D1.
- **Pasos:**
  1. Completar la bicicleta de la Rutina 1 y cerrar la sesión.
  2. Revisar el resumen y Métricas.
- **Resultado esperado:** No hay ninguna pregunta. El resumen dice "Zona 2: 15:00 de 15:00" y Métricas suma 15 min y una sesión completada.

### QA-05: Sin guía cuando no aplica

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-61.08
- **Precondiciones:** D1.
- **Pasos:**
  1. Terminar la bicicleta de la Rutina 1, ver su tarjeta y abrirla.
  2. Ver la bicicleta de las seis rutinas en el plan.
- **Resultado esperado:** En ninguno aparece la línea de ritmo, y la bicicleta terminada no muestra la guía.

### QA-06: Letra grande

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** CA-61.09
- **Precondiciones:** D1, con el tamaño de letra del teléfono al máximo.
- **Pasos:**
  1. Abrir la cuenta de la Rutina 1 y desplazarse hasta el final.
- **Resultado esperado:** Los tres textos se leen completos y el botón se puede pulsar.
