# 16.5 — Accesibilidad, OSV y SBOM (intervención parcial)

## Control de accesibilidad

`python3 -B tools/quality-audit/auditar_calidad.py` comprueba 28 pares reales de
colores opacos de Memoria (22 texto/fondo y seis bordes/fondo). Umbrales: 4,5:1
para todo texto incluido y 3:1 para límites visuales. También verifica que el
objetivo táctil declarado sea de al menos 48 dp. No acredita dimensiones reales,
contraste de capas transparentes, texto sobre fotografías ni otros temas.

| Recorrido | Comprobación manual en Android release |
|---|---|
| Navegación global, perfil y carrera | Orden de foco, etiquetas, regreso y acciones sin depender del color |
| Horario, tareas y noticias | Texto al 200%, scroll, fecha de última actualización, acceso offline y error no bloqueante |
| Campus y mapas | Equivalente textual, navegación sin mapa, etiquetas de controles y permiso opcional |
| Asuntos | Temporizador comprensible sin anuncios repetitivos; foco en diálogos y confirmaciones |
| Memoria y nueve retos | Acciones alternativas al arrastre, estado de selección, instrucciones y feedback legibles |
| Archivo y Pasaporte | Atribución textual, confirmación de borrado y regreso al elemento anterior |
| Toda la aplicación | TalkBack, Switch Access, modo claro/oscuro, orientación y tamaño de fuente/pantalla |

Para cada recorrido guardar variante, versión, API, modo, resultado y evidencia
sin datos de estudiantes. Comprobar objetivos táctiles reales de 48 dp, contraste
AA (texto normal 4,5:1; texto grande y componentes relevantes 3:1), foco y lectura
con TalkBack. Repetir sin conexión y tras un reinicio; la accesibilidad no debe
introducir dependencias de red. Android Lint y pruebas Compose complementan, no
sustituyen, las pruebas manuales. Referencia: https://developer.android.com/codelabs/jetpack-compose-accessibility

## Inventario de dependencias y escaneo

Desde el proyecto completo:

```sh
./gradlew -I tools/quality-audit/exportar.gradle :app:exportarInventarioRelease --no-daemon --no-configuration-cache
python3 -B tools/quality-audit/auditar_calidad.py --inventario build/quality-audit
osv-scanner scan source --format=json -L build/quality-audit/fossRelease.cdx.json > build/quality-audit/foss-osv.json
osv-scanner scan source --format=json -L build/quality-audit/playRelease.cdx.json > build/quality-audit/play-osv.json
```

El inventario usa componentes Maven transitivos realmente seleccionados de
cada RuntimeClasspath release; nunca toma los dos locks parciales como inventario
completo. Rechaza resolución fallida, artefactos sin identidad reconocida y
listas vacías. Emite CycloneDX JSON 1.6 con PURL por variante, sin inventar
licencias ni relaciones. No describe el grafo, versiones de componentes internos,
contenido nativo embebido, herramientas de compilación ni bibliotecas eliminadas
por R8. Completar el inventario con análisis del APK final, licencias y hashes;
validar contra el esquema oficial y conservar evidencia ligada al hash del APK.

CI bloquea ante cualquier salida no cero del escáner (criterio conservador más
estricto que «sin críticas»); tanto hallazgo como fallo del escaneo impiden
acreditar release. Revisar todas las alertas, severidad y correcciones disponibles;
no ocultar vulnerabilidades mediante exclusiones globales. No inferir seguridad
por ausencia de hallazgos. Repetir ante cambios de versiones y antes de publicar.
El escaneo ocurre en entorno de desarrollo/CI; no se incorpora a la app ni envía
datos de estudiantes. Solo necesita metadatos de dependencias del código.
Referencias: https://google.github.io/osv-scanner/usage/scan-source y
https://cyclonedx.org/schema/bom-1.6.schema.json

## Estado de aceptación

12 pruebas Python aprobadas; 28/28 pares reales de Memoria aprobados. No hay
proyecto Gradle completo, dispositivo ni APK; no se ha ejecutado exportación
real, validación de esquema externa, OSV, Lint Android ni TalkBack. No existe un
SBOM real ni una afirmación sobre vulnerabilidades presentes/ausentes. El horario
actualizable y persistencia transversal local-first siguen pendientes.
