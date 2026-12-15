# Plantillas de relatoría (14.5)

- `assets/relatoria/relatoria_blanco.docx`: formato editable, sin marcadores, disponible sin conexión desde Asuntos → Autosuficiencia → La Asamblea → Descargar plantilla Word.
- `assets/relatoria/relatoria_marcadores.docx`: base técnica utilizada desde 14.6, no se ofrece como descarga al usuario.

La carpeta de recursos se incorpora mediante el source set `main.assets` de `:feature:asuntos`. El selector SAF permite elegir el destino sin permisos generales de almacenamiento. No se suben datos. El formato es orientativo, no oficial.

## Contrato de marcadores (14.6)

Cada `{{CLAVE}}` está en un nodo de texto de Word. Para las tablas de agenda, mociones y compromisos, clonar la fila de ejemplo antes de sustituir el contenido. Mantener la fila de encabezado y los estilos; escapar XML y comprobar que no queden marcadores. Los campos de firma no generan una firma legal automáticamente. No registrar datos sensibles innecesarios.

## Implementación 14.6

En La Asamblea, «Abrir formulario de relatoría» permite diligenciar datos, añadir o eliminar hasta 30 filas en cada sección repetible y generar un DOCX editable. Nombre de asamblea y fecha ISO obligatorios; horas opcionales HH:mm; votos opcionales no negativos o N/A. No se calculan mayorías ni se generan firmas. Los campos no diligenciados permanecen en blanco. El borrador vive en memoria de la pantalla, no se guarda automáticamente ni se sincroniza; puede perderse al salir o recrear la pantalla. Se genera el documento completo antes de abrir el selector SAF. La copia en blanco permanece disponible.

El generador utiliza exclusivamente la plantilla interna. Si se modifica, mantener los 23 marcadores individuales y únicos y las tres filas de ejemplo. Verificar siempre documentos cortos y extensos, saltos de página y caracteres Unicode. El ejemplo sintético se generó con Kotlin y se revisó en LibreOffice; no se empaquetan datos de ejemplo.

Pendientes: Gradle, pruebas reales del formulario y selector en Android, documentos extensos, compatibilidad con Microsoft Word y aprobación editorial.
