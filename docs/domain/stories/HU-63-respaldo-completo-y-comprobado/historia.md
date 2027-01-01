# Historia de Usuario

**Como** El Ejecutante,
**Quiero** comprobar que exportar y restaurar un respaldo devuelve todos mis datos,
**Para** confiar en mi copia de seguridad después de todos los cambios de la aplicación.

## Descripción

El respaldo nació en HU-19 y desde entonces cada historia añadió o quitó datos. Cada una probó su parte, pero no se encontró una prueba que exporte una aplicación con datos de todo tipo, la restaure en una instalación nueva y compare el resultado completo.

Esta historia hace esa comprobación de punta a punta, corrige lo que falle y deja una protección para que ninguna historia futura olvide incluir sus datos. Va después de HU-59 a HU-62 para validar también lo que ellas añaden.

---

## Criterios de Aceptación

### Escenario 1: Flujo Principal

#### CA-63.01 — Ida y vuelta completa

- **Dado** que la aplicación tiene al menos un registro en cada tabla que entra en el respaldo
- **Cuando** El Ejecutante exporta, reinstala, e importa el archivo
- **Entonces** cada tabla tiene las mismas filas con los mismos valores que antes
- **Y** al exportar de nuevo, los datos del segundo archivo son iguales a los del primero; solo cambia la fecha

#### CA-63.02 — Las pantallas muestran lo mismo

- **Dado** que El Ejecutante restauró su respaldo en una instalación nueva
- **Cuando** recorre la aplicación
- **Entonces** ve lo mismo que antes de reinstalar en perfil y peso corporal, Diccionario, plan y días, historial, resumen de la última sesión, métricas de pesas y de cardio, 1RM, alertas, árbol y ajustes, salvo las imágenes propias (CA-63.12)

#### CA-63.03 — Se puede seguir entrenando

- **Dado** que El Ejecutante restauró un respaldo con un ejercicio en 1 de 2 para subir el peso y 5 sesiones de cardio completadas
- **Cuando** inicia la siguiente sesión, registra series y cardio, y la cierra
- **Entonces** se precarga el último peso de antes, la cuenta pasa a 2 de 2 y el cardio pasa a ritmo completo
- **Y** puede crear un ejercicio, una rutina y un equipamiento sin errores ni datos mezclados

#### CA-63.04 — El archivo se puede guardar fuera y recuperar

- **Dado** que El Ejecutante exportó un respaldo
- **Cuando** lo comparte o lo guarda fuera de la aplicación, reinstala y lo elige en "Seleccionar archivo"
- **Entonces** la aplicación muestra "Archivo válido", con la fecha y la cantidad de sesiones correctas, contando la que esté abierta
- **Y** tras confirmar, "Datos restaurados exitosamente."

### Escenario 2: Validaciones

#### CA-63.05 — Ninguna tabla se olvida

- **Dado** que una historia futura añade una tabla a la aplicación
- **Cuando** no la incluye en el respaldo ni la declara excluida con su motivo
- **Entonces** una prueba automática falla y dice el nombre de la tabla
- **Y** hoy la única tabla excluida es la cuenta regresiva en marcha, que no tiene sentido en otro teléfono

#### CA-63.06 — Archivos que no sirven

- **Dado** que El Ejecutante elige un archivo que no es un respaldo válido
- **Cuando** la aplicación lo revisa
- **Entonces** muestra "Archivo no válido" con su motivo, no ofrece restaurar y no toca los datos:

| Archivo | Motivo |
|---|---|
| Texto que no es JSON, o un respaldo cortado a la mitad | "El archivo no contiene JSON válido" |
| Objeto JSON sin los datos de un respaldo | "Formato de respaldo no reconocido" |
| Respaldo al que le falta una tabla | "Archivo de respaldo incompleto" |
| Respaldo de una versión más nueva | "Versión de respaldo incompatible (esperada: X, encontrada: Y)" |

#### CA-63.07 — Respaldos del formato anterior

- **Dado** que El Ejecutante tiene un respaldo de formato 23, el que había antes de esta historia
- **Cuando** lo elige para restaurar
- **Entonces** la aplicación lo rechaza con **"Este respaldo se generó con una versión anterior de la aplicación y puede no incluir el plan ni los ejercicios actuales, así que no se puede importar. Exporta un respaldo nuevo desde esta versión."**
- **Y** los rechazos de formatos más antiguos conservan su mensaje

#### CA-63.08 — Si la restauración falla, no se pierde nada

- **Dado** que la restauración está en curso
- **Cuando** ocurre un error antes de terminar
- **Entonces** los datos anteriores quedan intactos y se muestra "La importación falló. Tus datos originales han sido preservados."
- **Y** nunca se informa éxito si alguna fila no se guardó

### Escenario 3: Casos Extremos

#### CA-63.09 — Sesión abierta al exportar

- **Dado** que hay una sesión en curso con series registradas y el cardio en marcha
- **Cuando** El Ejecutante exporta y restaura en una instalación nueva
- **Entonces** la sesión sigue abierta con sus series
- **Y** el cardio aparece disponible para iniciarlo de nuevo

#### CA-63.10 — Restaurar con el cardio en marcha

- **Dado** que la cuenta regresiva está en marcha
- **Cuando** El Ejecutante restaura un respaldo
- **Entonces** la cuenta y su notificación desaparecen, sin sonar después ni guardar minutos en los datos restaurados

#### CA-63.11 — Instalación sin entrenamientos

- **Dado** que El Ejecutante solo creó su perfil
- **Cuando** exporta y restaura
- **Entonces** el archivo es válido, dice "Sesiones incluidas: 0" y la aplicación queda igual

#### CA-63.12 — Imágenes propias

- **Dado** que El Ejecutante puso una imagen propia a un ejercicio
- **Cuando** restaura el respaldo en una instalación nueva
- **Entonces** el ejercicio conserva todos sus datos y se muestra sin imagen, sin errores
- **Y** puede ponerle una imagen de nuevo
- **Y** antes de exportar, la pantalla avisa: **"Las imágenes que agregaste a tus ejercicios no se incluyen en el respaldo."**

#### CA-63.13 — Dos años de datos

- **Dado** que la aplicación tiene 2 años de entrenamientos (624 sesiones, 6 por semana)
- **Cuando** El Ejecutante exporta y luego restaura
- **Entonces** cada operación termina en menos de 10 segundos (CA-19.04 y CA-19.13)

---

## Información Recopilada

### Reglas de Negocio

1. **El respaldo es todo o nada.** No hay restauraciones parciales.
2. **Restaurar reproduce, no recalcula.** Rachas, 1RM, árbol y métricas vuelven tal como estaban.
3. **Restaurar reemplaza todo,** también el plan y el catálogo de la instalación.
4. **Solo se aceptan respaldos del formato vigente** mientras la aplicación esté en beta.

### Interfaz

Sin pantallas nuevas. Cambian el aviso de imágenes en "Exportar Respaldo" y un motivo de rechazo en "Importar Respaldo". Boceto: `63.preview.txt`.

### Alcance y Continuidad

Valida y corrige HU-19. Debe implementarse después de HU-59, HU-60, HU-61 y HU-62.

El formato del respaldo sube a 24 para distinguir los archivos anteriores, que pueden no traer el plan y el catálogo de HU-59 y HU-62. Se entrega con una instalación fresca.

**Fuera de alcance:** incluir las imágenes en el archivo, convertir respaldos anteriores, respaldos automáticos, cifrado y copia en la nube.

## Qué existe hoy en el código

- `BackupRepositoryImpl`: formato 23 y 28 tablas ordenadas. Exporta todas las columnas y restaura en una sola transacción.
- `BackupRepositoryImplTest` usa una base simulada. Las pruebas instrumentadas comparan solo los datos de su historia (HU-48, HU-49 y HU-55 a HU-58).
- Las imágenes propias se guardan como archivos: el respaldo solo lleva su ruta.
- **Sin ejecutar todavía:** al escribir esta historia se leyó el código, pero no se hizo ninguna exportación ni restauración. No se afirma que hoy falle ni que funcione.

## Diferencias con los documentos

- CA-19.01 promete "todos los datos del usuario", pero las imágenes propias no viajan. CA-63.12 lo hace explícito.
- CA-19.12 promete convertir respaldos anteriores. CA-39.12 ya lo había cambiado y RN-4 lo mantiene: se rechazan.
- `interfaces_contract.md`: formato del respaldo, aviso nuevo y motivo de rechazo.
- `domain_and_state_model.md` y ADR-019: versión del formato. Se confirma al planear si también sube la versión de la base.
