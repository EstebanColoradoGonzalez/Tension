# Casos de Prueba — Historia #63: Respaldo completo y comprobado

## Precondiciones y Datos Base

- **D1, completa:** al menos una fila en cada tabla del respaldo. Incluye sesiones cerradas y retiros de ejercicios, un ejercicio en 1 de 2, 5 cardios completados, un tiempo propio, Caminadora en una rutina, Pull-Over con cuerda, alertas, 1RM, un día reasignado y ejercicio, rutina y equipamiento propios.
- **D2, mínima:** solo el perfil creado.
- **D3, grande:** 624 sesiones cerradas en 2 años.
- **RN-n:** regla de negocio número *n* de `historia.md`.

## Casos de Prueba

### QA-01: Ida y vuelta de todas las tablas

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** CA-63.01, RN-2, RN-3
- **Precondiciones:** D1.
- **Pasos:**
  1. Exportar e importar en una base recién instalada.
  2. Comparar fila por fila todas las tablas.
  3. Exportar otra vez y comparar los dos archivos.
- **Resultado esperado:** No hay diferencias, salvo la fecha de exportación. No quedan datos de la instalación nueva.

### QA-02: Recorrido manual en el teléfono

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** CA-63.02, CA-63.04
- **Precondiciones:** D1 en el emulador o el teléfono, con capturas de cada pantalla de CA-63.02.
- **Pasos:**
  1. Exportar y guardar el archivo fuera de la aplicación.
  2. Desinstalar, instalar y elegir el archivo.
  3. Restaurar y recorrer las mismas pantallas.
- **Resultado esperado:** "Archivo válido" muestra la fecha y las sesiones correctas. Termina con "Datos restaurados exitosamente." y las pantallas coinciden con las capturas.

### QA-03: Entrenar después de restaurar

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** CA-63.03
- **Precondiciones:** D1 restaurada.
- **Pasos:**
  1. Registrar 12 en la primera serie del ejercicio en 1 de 2 con el peso precargado, completar un cardio no opcional y cerrar.
  2. Crear un ejercicio, una rutina y un equipamiento.
- **Resultado esperado:** El resumen muestra "Consolidación 2 de 2" y "Pasas a ritmo completo". Lo creado se guarda y lo anterior no cambia.

### QA-04: Tabla olvidada

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-63.05
- **Precondiciones:** ninguna.
- **Pasos:**
  1. Ejecutar la prueba que compara las tablas de la base con las del respaldo.
  2. Quitar temporalmente una tabla de la lista y repetir.
- **Resultado esperado:** La primera pasa, con la cuenta regresiva como única excluida. La segunda falla y nombra la tabla.

### QA-05: Archivos rechazados

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-63.06, CA-63.07, RN-1, RN-4
- **Precondiciones:** D1.
- **Datos de prueba:** los cuatro archivos de la tabla de CA-63.06 y uno de formato 23.
- **Pasos:**
  1. Elegir cada archivo.
- **Resultado esperado:** Cada uno muestra "Archivo no válido" y su motivo exacto, no se puede restaurar y D1 sigue intacta.

### QA-06: Error a mitad de la restauración

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** CA-63.08, RN-1
- **Precondiciones:** D1 y un respaldo de formato vigente con una serie que apunta a un ejercicio de sesión inexistente.
- **Pasos:**
  1. Restaurar el archivo.
- **Resultado esperado:** Se muestra "La importación falló. Tus datos originales han sido preservados." y las tablas de D1 no cambian.

### QA-07: Cardio en marcha

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-63.09, CA-63.10
- **Precondiciones:** D1 con una sesión abierta, 2 series y el cardio en marcha.
- **Pasos:**
  1. Exportar y restaurar en una instalación nueva.
  2. En la instalación original, restaurar otro respaldo con la cuenta en marcha y esperar a que pase su hora de fin.
- **Resultado esperado:** En la nueva, la sesión sigue abierta con 2 series y el cardio se puede iniciar. En la original, la notificación desaparece, no suena nada y no se añaden minutos.

### QA-08: Instalación mínima

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-63.11
- **Precondiciones:** D2.
- **Pasos:**
  1. Exportar y restaurar en una instalación nueva.
- **Resultado esperado:** "Sesiones incluidas: 0", y la aplicación queda con el perfil y el plan por defecto.

### QA-09: Imágenes propias

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-63.12
- **Precondiciones:** D1, con imagen propia en un ejercicio.
- **Pasos:**
  1. Abrir "Exportar Respaldo" y exportar.
  2. Restaurar en una instalación nueva, abrir el ejercicio y ponerle otra imagen.
- **Resultado esperado:** Se ve el aviso de imágenes. El ejercicio se abre sin imagen ni errores y acepta la nueva.

### QA-10: Dos años de datos

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** CA-63.13
- **Precondiciones:** D3.
- **Pasos:**
  1. Medir la exportación y la restauración.
- **Resultado esperado:** Cada una tarda menos de 10 segundos.
