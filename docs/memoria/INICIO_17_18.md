# 17.18 — Portada editorial y territorios

La portada adapta el mockup móvil de Memoria al tema local de 17.02 y reutiliza el Zorrito editorial de 17.03. No introduce fotografías históricas sin autorización, marca institucional ni una segunda barra de navegación. La composición vertical desplazable prioriza pantallas estrechas y texto ampliado; la validación visual real sigue pendiente.

## Comportamiento

- Explorar abre Atlas sin filtros. Las tarjetas Cali y Univalle, Colombia y América Latina aplican el ámbito correspondiente y muestran únicamente el recuento público disponible.
- Buscar abre Atlas con una consulta de hasta 256 caracteres. El motor existente normaliza tildes y mayúsculas; busca en acontecimientos y conceptos públicos, no en fichas de lectura todavía sin publicar. Se puede modificar la consulta en Atlas y limpiar territorio o selección de acontecimiento.
- Continuar abre por identificador el último acontecimiento explorado que siga disponible en el catálogo público. Si falta el progreso, hay un error o el contenido ya no está autorizado, se omite esa acción. La portada nunca crea exploraciones ni modifica datos privados.
- Se mantienen Cronologías, Biblioteca, Lecturas, Rutas, Retos, Archivo y Pasaporte. Las seis secciones no implementadas indican «En preparación». El catálogo se carga del asset/caché privado sin red; actualmente está vacío por el control editorial. No se muestran títulos retenidos ni se usan números ficticios.
- Los argumentos internos se guardan como cadenas acotadas en el `savedStateHandle` de la entrada de inicio antes de navegar. Las rutas existentes no se alteran. El Atlas conserva sus filtros con `rememberSaveable`. No hay deep links nuevos.

## Comprobaciones

- `python -m unittest discover -s tools/memoria-build -p 'test_*.py'`: 154 pruebas superadas, ocho nuevas. La suite heredada emite advertencias de recursos SQLite y Pillow; no hay errores.
- `TestInicioMemoria.kt`: diez comprobaciones aisladas JVM, recuentos, ausencia de progreso, exclusión de IDs retirados o inexistentes, desempate y límites.
- Dos pruebas instrumentadas nuevas: transferencia y limpieza territorial y transferencia de texto. No ejecutadas.
- Pendientes Gradle, Compose, restauración real del proceso, TalkBack, texto ampliado y funcionamiento en modo avión en dispositivo. No se acredita la fase. No hay dependencias nuevas.

Siguiente: 17.19 — Cronología.
