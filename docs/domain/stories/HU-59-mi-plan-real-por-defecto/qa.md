# Casos de Prueba — Historia #59: Mi plan real por defecto

## Precondiciones y Datos Base

- **D1:** instalación fresca con el perfil creado y captura en lb.
- **RN-n:** regla de negocio número *n* de `historia.md`.

## Casos de Prueba

### QA-01: Composición de los días de pierna

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-59.01, CA-59.02
- **Precondiciones:** D1.
- **Pasos:**
  1. Abrir la Rutina 3 en el plan y en el preview.
  2. Abrir la Rutina 6 en el plan y en el preview.
- **Resultado esperado:** Las dos rutinas coinciden puesto por puesto con las tablas de CA-59.01 y CA-59.02. El cardio va al final.

### QA-02: Implementos del Pull-Over

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** CA-59.03, CA-59.04, RN-2
- **Precondiciones:** D1, con la sesión de la Rutina 2 iniciada.
- **Pasos:**
  1. Abrir el registro del Pull-Over y revisar los implementos.
  2. Guardar 60 lb × 10 sin cambiar el implemento.
  3. Abrir el formulario de crear ejercicio y revisar la lista de equipamiento.
- **Resultado esperado:** Hay cinco opciones, con "Polea con Cuerda" preseleccionada. La serie queda registrada con ese implemento y 60 lb. En el formulario, "Polea con Cuerda" sigue a "Polea".

### QA-03: Historiales separados de cuerda y barra

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** CA-59.05, RN-1
- **Precondiciones:** D1, con una sesión cerrada de Pull-Over con Polea, 80 lb, 10-9-8.
- **Pasos:**
  1. En la siguiente sesión, registrar "Polea con Cuerda", 60 lb, 10-9-8, y cerrar.
  2. Revisar el resumen y el 1RM estimado.
  3. En otra sesión, abrir el registro y elegir "Polea".
- **Resultado esperado:** El resumen dice "Primera sesión". Cada implemento tiene su propio 1RM. Con "Polea" se precargan 80 lb y con "Polea con Cuerda", 60 lb.

### QA-04: Nada más cambia

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** CA-59.06
- **Precondiciones:** D1.
- **Pasos:**
  1. Comparar las rutinas 1, 2, 4 y 5 con las de HU-52.
  2. Revisar los implementos de Face Pull y Extensión de Tríceps.
  3. Contar las asignaciones del plan.
- **Resultado esperado:** Solo cambia el implemento del Pull-Over. Los otros dos ejercicios no ofrecen la cuerda. Hay 37 asignaciones.

### QA-05: Un solo historial para dos días

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-59.07
- **Precondiciones:** D1.
- **Datos de prueba:**

  | Ejercicio | Primera sesión | Segunda sesión |
  |---|---|---|
  | Extensión de Cuádriceps | Miércoles, 40 kg, 10-9-8 | Sábado, 40 kg, 11-9 |
  | Curl de Isquiotibiales Sentado | Miércoles, 30 kg, 10-9 | Sábado, 30 kg, 11-9-8 |

- **Pasos:**
  1. Registrar y cerrar las dos sesiones.
- **Resultado esperado:** El sábado se precarga el peso del miércoles. Ambos ejercicios quedan en "Progresión", porque la primera serie ganó una repetición.

### QA-06: El plan sigue siendo editable

- **Tipo:** Positivo
- **Prioridad:** Baja
- **Cubre:** RN-3
- **Precondiciones:** D1.
- **Pasos:**
  1. Cambiar a 3 las series del curl de la Rutina 3.
  2. Retirar la extensión de la Rutina 6.
- **Resultado esperado:** Ambos cambios se guardan y se ven en el preview.
