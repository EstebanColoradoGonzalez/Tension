# Casos de Prueba — Historia #62: Elegir el cardio de mi gimnasio

## Precondiciones y Datos Base

- **D1:** instalación fresca, sin cardio completado.
- **D2:** 5 bicicletas del plan no opcionales completadas.
- **D3:** 10 completadas.
- **D4:** rutina propia *Push Extra*, sin cardio.
- **RN-n:** regla de negocio número *n* de `historia.md`.

## Casos de Prueba

### QA-01: Catálogo de cardio

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-62.01, RN-1
- **Precondiciones:** D1.
- **Pasos:**
  1. Filtrar el Diccionario por Cardio y abrir cada ejercicio.
  2. Ponerle una imagen a Caminadora.
  3. Revisar el cardio de las seis rutinas.
- **Resultado esperado:** Hay siete ejercicios con el equipamiento de la tabla. Los seis nuevos no tienen imagen y Caminadora muestra la que se le puso. Las seis rutinas traen Bicicleta Estática.

### QA-02: Cambiar el cardio conserva la dosis

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-62.02, CA-62.03, RN-2
- **Datos de prueba:**

  | Datos | Rutina | Dosis antes y después |
  |---|---|---|
  | D1 | 1 | 15 min, Zona 2 |
  | D1, con tiempo propio | 4 | 40 min, Zona 2, "Tiempo propio" |
  | D1 | 3 | 5 min, Muy suave, "Opcional" |
  | D1 | 2 | "Desde ritmo completo" |
  | D3 | 1 | 20 min, Zona 2, con intervalos disponibles |

- **Pasos:**
  1. Cambiar el cardio por Caminadora.
  2. Abrir la lista otra vez y volver a Bicicleta Estática.
- **Resultado esperado:** La dosis es la misma en los dos cambios. La lista nunca incluye el ejercicio actual y las otras rutinas no cambian.

### QA-03: Cuenta regresiva con otro ejercicio

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** CA-62.04, RN-4
- **Precondiciones:** D3, con la Rutina 1 en Saltar la Cuerda.
- **Pasos:**
  1. Iniciar los 20 min, bloquear el teléfono y esperar el final.
  2. En otra sesión, hacer los intervalos.
- **Resultado esperado:** La notificación y la pantalla dicen "Saltar la Cuerda". La cuenta no se detiene, avisa en cada fase y al final, y guarda el tiempo completo.

### QA-04: Guía de cada ejercicio

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-62.05
- **Precondiciones:** D3. Se repite con los seis ejercicios y los cuatro tipos.
- **Pasos:**
  1. Comparar la tarjeta, "Postura", "Ritmo" y "Esfuerzo" con los criterios.
- **Resultado esperado:** Los textos son exactos en las 24 combinaciones, y la bicicleta conserva los de HU-61.

### QA-05: Un solo cardio

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-62.06
- **Precondiciones:** D1 y D4.
- **Pasos:**
  1. Buscar ejercicios para asignar a la Rutina 1 y para añadir a su sesión.
  2. Asignar Elíptica a *Push Extra* y buscar de nuevo.
  3. Añadir Escaladora a la sesión de la Rutina 2.
  4. Abrir las alternativas de un puesto de pesas.
- **Resultado esperado:** En la Rutina 1 no aparece ningún cardio. *Push Extra* ofrece los siete y, después, ninguno. Elíptica y Escaladora quedan al final con 15 min y Zona 2. Ninguna alternativa es de cardio.

### QA-06: Avance y métricas compartidos

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** CA-62.07, RN-3
- **Precondiciones:** D2.
- **Pasos:**
  1. Anotar lo previsto de la semana y cambiar la Rutina 4 a Caminadora.
  2. Completar los 15 min de la Rutina 4 y cerrar la sesión.
- **Resultado esperado:** El resumen dice "Pasas a ritmo completo". Métricas suma 15 min a la semana y lo previsto no cambió.

### QA-07: Textos generales

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** CA-62.08
- **Precondiciones:** D1, con la Rutina 1 en Elíptica.
- **Pasos:**
  1. Provocar cada texto de la tabla de CA-62.08.
- **Resultado esperado:** Aparece el texto nuevo. "Bicicleta" y su icono no salen en ninguna pantalla de esa sesión.

### QA-08: Las pesas no cambian

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-62.09
- **Precondiciones:** D1. Dos instalaciones con las mismas series de pesas.
- **Pasos:**
  1. En una, hacer Remo en Ergómetro; en la otra, no hacer cardio. Cerrar.
  2. Comparar estado, adherencia, árbol, alertas, tonelaje, volumen, RIR y 1RM.
- **Resultado esperado:** Todo es idéntico.

### QA-09: Sesión en curso e historial

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-62.10, CA-62.11
- **Precondiciones:** D1, con la sesión de la Rutina 1 iniciada y la cuenta en marcha.
- **Pasos:**
  1. Cambiar la Rutina 1 a Elíptica en el plan.
  2. Terminar la cuenta y cerrar la sesión.
  3. Hacer la siguiente sesión de la Rutina 1 y consultar el historial.
- **Resultado esperado:** La primera sesión queda con Bicicleta Estática y la segunda, con Elíptica.
