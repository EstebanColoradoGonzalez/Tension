---
name: tension-aprendizajes
description: Registro de errores ya cometidos al implementar Tension y de la regla que los evita. Úsalo antes de planear o implementar una historia para consultar los aprendizajes, y cada vez que algo falle y se entienda la causa - una compilación, una prueba, un comando, el emulador, un hallazgo de revisión o una corrección del usuario - para registrarlo y que no se repita.
---

# Aprendizajes de Tension

Los datos están en `aprendizajes.md`. Úsalos con el script, desde la raíz del repositorio:

```bash
A=.claude/skills/tension-aprendizajes/scripts/aprendizajes.py
python $A ver                      # lo que ningún script detecta; o por área: ver datos pruebas
python $A ver --todo               # todos, con su error y lo que los detecta
python $A buscar "respaldo"
python $A agregar --area pruebas --error "qué pasó" --regla "qué hacer" --control "qué lo detecta"
python $A repetir A-009            # el mismo error volvió a ocurrir
python $A quitar A-009 --motivo "ya lo hace revisar.py"
```

Áreas: `entorno`, `emulador`, `gradle`, `dominio`, `datos`, `pantalla`, `pruebas`, `documentos`.

## Cuando algo falla

1. Corrige el error y entiende su causa. Sin causa confirmada no hay aprendizaje.
2. Decide si se registra. **Sí**, si otra historia podría repetirlo. **No**, si fue un descuido puntual, si ya lo dice `coding-standards.md`, o si solo interesa a esta historia (va en su `dev-record.md`).
3. **Conviértelo en una comprobación si se puede:** agrégalo a `revisar.py`, `verificar.py` o `movil.py` de `tension-herramientas`, pruébalo con el error y sin él, y nómbralo en `--control`.
4. Regístralo en el momento. Si el script avisa de uno parecido, usa `repetir`.

La regla dice qué hacer, en una o dos frases. No registres datos personales ni secretos.

## Al cerrar una historia

- Repasa los fallos de la sesión, los hallazgos del revisor y las correcciones del usuario: ¿falta alguno?
- **Un error repetido no se arregla con otra nota.** `repetir` se niega si nada lo detecta: conviértelo antes en una comprobación.
- Si la regla es un estándar del proyecto, propón al usuario llevarla a `coding-standards.md`; no lo cambies por tu cuenta.
