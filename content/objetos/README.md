# Catálogo firmado de objetos perdidos (14.9)

Esta fase define el dominio y la infraestructura de publicación y lectura. No publica avisos reales, ni crea una pantalla, ni envía correos. La 14.10 conectará el repositorio a Asuntos y habilitará el reporte explícito por correo, una vez confirmada la dirección receptora.

## Contrato v1

En el servidor HTTPS autorizado se colocan `objetos_perdidos.json`, `objetos_perdidos.json.sig` (firma separada Ed25519 en Base64 sobre los bytes exactos) y, cuando proceda, `img/<sha256>.webp`. Ejemplo puramente ilustrativo (ajustar fechas y versión antes de publicar):

```json
{
  "schema": 1,
  "tipo": "objetos_perdidos",
  "version": 1,
  "kid": "objetos-1",
  "generado": "2026-12-14T12:00:00Z",
  "expira": "2026-12-21T12:00:00Z",
  "objetos": [
    {
      "id": "ejemplo-1",
      "titulo": "Cuaderno",
      "descripcion": "Cuaderno azul",
      "lugar": "Biblioteca",
      "fecha": "2026-12-14",
      "estado": "encontrado"
    }
  ]
}
```

- `version` positiva y creciente, `kid` de una clave confiable previamente configurada; fechas de cabecera con zona explícita. El documento caducado no se muestra. `objetos` admite una lista vacía.
- Cada registro tiene ID único, título, descripción breve, lugar o fecha (o ambos), estado `perdido`, `encontrado` o `entregado`. Si se utiliza `fecha`, debe ser `AAAA-MM-DD`. No usar campos desconocidos ni valores nulos.
- `imagen` opcional: objeto con `archivo`, `sha256`, `bytes`, `ancho`, `alto`, `alt`, `atribucion`. La ruta debe ser exactamente `img/<sha256>.webp`. Hash SHA-256 hexadecimal minúsculo; dimensiones 1–4096. Máximo 300 KiB por archivo, 40 imágenes distintas, 200 registros, 256 KiB de JSON. Presupuesto de caché máximo 13 MiB. Son límites iniciales, revisables con mediciones reales.
- Prohibido publicar datos de contacto, documentos de identidad, nombres de propietarios, rostros identificables, información sensible o imágenes sin permiso. El filtro automático de correos y teléfonos es auxiliar; **la revisión editorial es obligatoria**. La comprobación de cabecera RIFF/WebP no garantiza por sí sola que el archivo sea decodificable ni que sus dimensiones declaradas sean correctas.

## CLI

Usar el `feedctl` existente y generar un par de claves específico para este catálogo con el comando `claves`. Guardar la privada fuera del repositorio y del directorio público. Configurar la pública y el `kid` en la integración de la app; no tomar la clave del mismo servidor que entrega el JSON. No se han incluido claves reales.

```sh
./gradlew :tools:feedctl:run --args='objetos validar /ruta/objetos_perdidos.json 1'
./gradlew :tools:feedctl:run --args='objetos firmar /ruta/objetos_perdidos.json /ruta-privada/objetos.key /ruta/objetos.pub objetos-1 1'
./gradlew :tools:feedctl:run --args='objetos verificar /ruta/objetos_perdidos.json /ruta/objetos.pub objetos-1'
```

En `validar` y `firmar`, el último número es la versión anterior (opcional; omitir para primera publicación). La firma se escribe junto al catálogo; no se reescribe el JSON. Todos los comandos validan las imágenes asociadas, incluida su ruta y hash. Publicar imágenes primero, luego JSON y firma como una única versión del servidor, cuando sea posible. Si la pareja queda transitoriamente desincronizada, el cliente conserva la copia válida anterior.

## Consumo Android

`RepositorioObjetos(fuente, claves, urlBase, directorioPrivado)` utiliza el puerto `FuenteRemotaFeed` y las claves verificadoras existentes. Crear una única instancia por directorio de caché, exclusivo de objetos. El origen debe configurarse explícitamente; no hay servidor oficial asignado en esta fase. `sincronizar(ahoraEpochSeg, permitirImagenes)` consulta por HTTPS con ETag cuando existe una copia verificada, obtiene únicamente imágenes no reutilizables si la política lo permite, y valida la firma y todos los hashes antes de sustituir el paquete en un único movimiento atómico. Si no hay autorización para descargar imágenes nuevas, se conserva el catálogo previo vigente. `leerSoloCache(ahoraEpochSeg)` no utiliza red. Los resultados de respaldo incluyen un aviso de actualización fallida; nunca entregan un catálogo caducado ni corrupto.

La versión mínima se deriva del último JSON auténtico conservado, incluso si ha caducado; no equivale a protección contra restauración maliciosa o eliminación total de la caché local. No hay recogida de reportes, sincronización periódica, servidor propio ni almacenamiento de nombres en esta fase. La 14.10 integra la pantalla y política Wi-Fi; siguen pendientes origen y clave de producción, correo autorizado y pruebas Android.


## Pantalla Android (14.10)

Editar `app/src/main/assets/objetos/config.properties` **antes de compilar** con `urlBase` (directorio HTTPS autorizado), `kid`, `clavePublicaHex` (32 bytes Ed25519 en hexadecimal) y `correo` (buzón funcional autorizado por su responsable). No colocar claves privadas. Los valores vacíos desactivan el catálogo o los reportes independientemente. La clave de objetos debe ser específica de este catálogo; las claves conocidas de prueba no se aceptan. No hay servidor ni correo inventado.

Al entrar en Asuntos > Objetos perdidos se lee la caché local; Actualizar catálogo permite una consulta explícita. Se aplica la preferencia de imágenes solo Wi-Fi de Noticias. Se muestran avisos vigentes, con búsqueda y filtros; diez registros por página, sin datos del perfil. El reporte abre únicamente un borrador genérico en el cliente de correo tras confirmar el destinatario; el estudiante decide si enviarlo. El módulo no recibe ni almacena reportes. Revisar privacidad, titularidad y autorización del buzón antes de activar esta función.

Pruebas de aceptación pendientes: catálogo firmado real con fotos válidas, rechazo de catálogo manipulado, modo avión tras actualizar, caducidad, imágenes no decodificables, Wi-Fi apagado, filtro y navegación con TalkBack, rotación, cancelar el diálogo y abrir borrador sin envío automático, ausencia de app de correo. La política de imágenes se consulta al iniciar la actualización; no supervisa cambios de red durante la petición.
