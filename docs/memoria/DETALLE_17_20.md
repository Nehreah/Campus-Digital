# 17.20 — Detalle histórico (implementación parcial)

Se incorpora un destino interno `historia/detalle/{id}` dentro del grafo de Memoria, accesible desde el Atlas. La cronología conserva su acceso al Atlas y la vuelta a sus filtros. El detalle usa un ID canónico validado, lectura offline y navegación de retorno por pila; no crea otra barra inferior. Atlas y detalle usan estado de lista guardable. El progreso sigue siendo privado y explícito: no se escribe al abrir una ficha.

El modelo de presentación excluye acontecimientos no aprobados, afirmaciones sin respaldo aprobado, evidencias sin localizador, fuentes retenidas, medios sin derechos y relaciones sin fuentes aprobadas. Presenta por separado hechos, interpretaciones, testimonios e hipótesis autorizados, y muestra el papel de cada evidencia (respalda, contradice o contextualiza), su localizador y referencia APA. La bibliografía deduplica por ID. Los vínculos entre acontecimientos conservan su dirección y fundamento, sin inferir causalidad. El estado de carga, error y contenido no disponible es explícito.

## Alcance y restricciones

- El catálogo público v1 sigue vacío; no se modifica el asset, las autorizaciones ni el material editorial. El decodificador v1 aún rechaza familias de medios y relaciones no habilitadas. La interfaz prepara las fichas de metadatos de medios y relaciones; la visualización de archivos y su distribución requieren habilitación posterior. No se incorporan imágenes no autorizadas.
- El esquema canónico no separa contexto ni relevancia como subtipos de afirmación. La ficha muestra metadatos históricos y evidencias contextualizadoras, declara esa limitación y no fabrica una valoración. La distinción semántica explícita queda pendiente de una ampliación editorial del esquema.
- Se adapta una aserción estática previa del Atlas a su nuevo callback de detalle. Se preservan las cinco pestañas y las nueve rutas de sección; se añade solo el destino interno parametrizado, sin enlaces externos.

## Verificación

20 comprobaciones Kotlin/JVM aisladas del modelo y 8 pruebas estáticas nuevas aprobadas. Suite acumulada: 161/170, una falla y ocho errores por archivos originales ausentes, iguales a los registrados en 17.19. Dos pruebas Compose instrumentadas escritas, pendientes de compilación y ejecución. Gradle/Android, navegación real, TalkBack, autorización editorial y reproducción de medios pendientes. No se acredita una fase adicional.

Siguiente: 17.21 — Biblioteca y buscador.
