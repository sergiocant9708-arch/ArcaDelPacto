# Arca del Pacto

App Android de la Biblia (SERCLAUDE STUDIOS).

## Versión 0.15
- Biblia católica de Félix Torres Amat: 73 libros. **Texto incompleto** (ver abajo).
- Título corto en cada capítulo (escrito para la app, no es parte del texto de Torres Amat).
- Se puede cargar otra Biblia desde un archivo `.sqlite` del teléfono (tablas `books` y `verses`, 73 libros). El repositorio no la incluye.
- Interfaz azul noche y dorado, libros por secciones y modo pergamino o noche.
- Lectura del día y aviso diario a la hora elegida.
- Subrayado de palabras en 4 colores (mantener pulsado).
- Lectura en voz alta con la voz del teléfono.

## Descargar
Cada cambio en `main` compila el APK y lo publica en la sección **Releases**.

## Decisiones y pendientes
- El usuario quiere la Biblia católica. La usada en la misa en Colombia (Sagrada Biblia de la Conferencia Episcopal Española, adaptada) tiene derechos de autor: falta pedir permiso.
- Mientras tanto se usa Torres Amat, sacada por reconocimiento óptico de la edición de 1882: conserva ortografía antigua y errores. Los versículos que faltan salen marcados en la app.
- Numeración de la Vulgata (por ejemplo, el Salmo 23 es el 22).
- Cada APK se firma con una llave de prueba distinta: para actualizar hay que desinstalar el anterior. Falta una llave fija como secreto de GitHub.

## Texto
Félix Torres Amat (1772-1847), dominio público. Copia digital: módulo TorresAmat 0.9.20 de OmarGonD/biblia-elim.

## Firma

`firma/arca.keystore` firma los APK de prueba para que las actualizaciones se instalen encima. Es pública: instala solo los APK publicados en este repositorio.

## Voz

Motor [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) (Apache-2.0) con la voz Piper `es_MX-claude-high` (Apache-2.0) y datos de espeak-ng (GPL-3.0). Se descargan al compilar.
