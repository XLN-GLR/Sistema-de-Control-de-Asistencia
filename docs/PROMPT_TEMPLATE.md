# FORMATO ESTÁNDAR PARA TAREAS (PROMPT_TEMPLATE.md)

Toda instrucción técnica futura para el desarrollo de este proyecto deberá redactarse siguiendo obligatoriamente este formato de seis bloques para garantizar precisión, trazabilidad y control de contexto:

---

```markdown
[CONTEXTO]
Explicar el estado actual del proyecto, la fase en curso y los documentos de referencia que se deben consultar (ej. PRD.md, ARCHITECTURE.md, DECISIONS.md).

[TAREA]
Describir exactamente qué funcionalidad, componente o módulo se debe implementar o modificar en esta iteración.

[ARCHIVOS AFECTADOS]
Enumerar explícitamente las rutas de los archivos o directorios que tienen autorización para ser creados, modificados o inspeccionados.
- Ruta 1
- Ruta 2

[RESTRICCIONES]
Definir los límites técnicos, arquitectónicos y de alcance. Prohibir expresamente la modificación de archivos fuera de alcance o la incorporación de librerías no aprobadas.

[CRITERIOS DE ACEPTACIÓN]
Describir las condiciones concretas, comprobables y no ambiguas que determinarán que la tarea está satisfactoriamente completada.
- [ ] Criterio 1
- [ ] Criterio 2

[PRUEBAS Y VALIDACIÓN]
Indicar los comandos exactos, pruebas unitarias, compilaciones o validaciones manuales que deben ejecutarse para verificar el resultado.
```
