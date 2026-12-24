# Guía de supervivencia (diseño corto)

**Qué y para qué:** al abrir el inventario (E) aparece un botón "Guía" en la esquina de arriba a la izquierda que abre
un libro con cómo funciona cada sistema del modpack, en español, para que los nuevos no dependan de preguntar.

**Aprobado por el usuario:** capítulos Primeros pasos, Armas, Chatarra y desguace, Esporas, Comerciantes y encargos.
Electricidad queda afuera ("para otro momento").

## Enfoques
- **A (elegido): libro de Patchouli sin objeto + botón en el inventario.** Patchouli ya está en el modpack: índice,
  buscador, páginas con objetos y recetas reales. El botón abre el libro por la API de Patchouli (por reflexión, sin
  dependencia de compilación).
- B: pantalla propia dibujada al lado del inventario. Más trabajo y peor lectura; descartado.
- C: libro como objeto que se fabrica. El usuario pidió el acceso desde el inventario; descartado.

## Decisiones (de Claude)
- Contenido en `assets/vectorga/patchouli_books/guia/en_us/` (Patchouli cae a en_us para cualquier idioma) en español.
- Botón de 20×20 con ícono de libro y la palabra "Guía" al lado, arriba a la izquierda de la pantalla del inventario
  de supervivencia; si Patchouli no está, no aparece.
- Recetas de mesa de crafteo se muestran con páginas de receta; las de la mesa de armas, con texto y el objeto.
- Teclas según el options.txt del cliente actual.

## Pruebas
- `tools/test_guia.py`: JSON válido, cada entrada apunta a una categoría que existe, tipos de página conocidos, las
  recetas citadas existen (propias o de Item Scrapper).
