# Publicación temprana — CampusDigital

Documentos de la fase 7.1 para iniciar las pruebas cerradas de Google Play.

| Documento | Contenido |
|---|---|
| [`../index.html`](../index.html) | Página de inicio, descarga del APK y enlaces |
| [`POLITICA_DE_PRIVACIDAD.md`](POLITICA_DE_PRIVACIDAD.md) | Texto fuente de la política |
| [`../privacidad.html`](../privacidad.html) | Página web lista para publicar |
| [`../eula.html`](../eula.html) | Términos de uso (EULA) compatibles con la GPL |
| [`EULA.md`](EULA.md) | Texto fuente del EULA |
| [`FICHA_DE_PLAY.md`](FICHA_DE_PLAY.md) | Nombre, descripciones, gráficos y clasificación |
| [`SEGURIDAD_DE_DATOS.md`](SEGURIDAD_DE_DATOS.md) | Respuestas del formulario de datos |
| [`PRUEBAS_CERRADAS.md`](PRUEBAS_CERRADAS.md) | Cuenta, AAB, testers, calendario y producción |

## Estado

La documentación está lista, pero **las pruebas cerradas no se han iniciado**:
requieren la cuenta de desarrollador, la identidad del titular, la clave de
carga y la publicación de la política en una URL HTTPS.

| Paso | Estado |
|---|---|
| Política de privacidad redactada | Listo |
| Sitio público (`index`, privacidad y EULA) | Listo; falta activar GitHub Pages |
| Enlace dentro de la app | Listo en Perfil |
| Textos de la ficha | Listos; faltan nombre y correo del titular |
| Seguridad de datos | Lista para copiar |
| Guion de pruebas y calendario | Listo |
| Icono, gráfico y capturas | Pendientes |
| Cuenta, identidad y dispositivo | Pendientes del titular |
| Clave de carga y AAB firmado | Pendientes |
| Pruebas cerradas | No iniciadas |

## Cómo publicar el sitio

1. Subir el repositorio a GitHub con la carpeta `docs/`.
2. En **Settings → Pages**, elegir la rama principal y la carpeta `/docs`.
3. Abrir `https://nehreah.github.io/Campus-Digital/` y comprobar que el índice
   carga por HTTPS y enlaza la descarga, la privacidad y el EULA.
4. Abrir también `.../privacidad.html` y `.../eula.html` en una ventana privada,
   sin sesión.
5. Pegar la URL de privacidad en Play Console (Política de privacidad) y dentro
   de la app.
6. Si se cambia de dominio, actualizar la ficha, la app y este documento.

Las páginas no usan scripts, fuentes ni recursos externos; funcionan como HTML
estándar y no dependen de la disponibilidad de GitHub para mostrar el texto una
vez cargadas.

## Orden recomendado

1. Cuenta, identidad y dispositivo.
2. Política publicada y enlace dentro de la app.
3. Ficha, gráficos, Seguridad de datos y clasificación.
4. Clave de carga y AAB de release probado.
5. Pruebas cerradas con 15–20 testers.
6. Solicitud de producción cuando haya 12 testers activos durante 14 días.

## Verificación local

```bash
# Solo deben aparecer notificaciones y reinicio; nunca INTERNET ni READ_CONTACTS.
/home/nehreah/Android/Sdk/build-tools/36.0.0/aapt dump permissions \
  docs/CampusDigital-foss-debug.apk

# Paquete, versión y API objetivo.
/home/nehreah/Android/Sdk/build-tools/36.0.0/aapt dump badging \
  docs/CampusDigital-foss-debug.apk | grep -E '^package:|^sdkVersion:|^targetSdkVersion:'

# La página de privacidad no debe tener enlaces relativos rotos ni scripts.
rg -n '<script|http://' docs/index.html docs/privacidad.html docs/eula.html

# El sitio público y sus enlaces internos.
python3 - <<'PY'
from pathlib import Path
for pagina in ("index.html", "privacidad.html", "eula.html"):
    ruta = Path("docs") / pagina
    assert ruta.is_file(), ruta
    texto = ruta.read_text()
    for destino in ("index.html", "privacidad.html", "eula.html"):
        if destino != pagina:
            assert destino in texto, (pagina, destino)
print("Sitio público completo")
PY
```

Comprobado el 12 de diciembre de 2026:

- APK de depuración `foss` 0.1.0, `versionCode` 1, `minSdk 26`, `targetSdk 36`;
  39,5 MB por incluir las cuatro ABI y símbolos de depuración. SHA-256
  `83958f6398cf3de2f18c2e28e1f2f6cf7d4023e65cfa3cd26acba457ba3c8e3e`.
- Release `foss` medida por `verificarPresupuesto`: 15,03 MB (límite 25 MB).
- Permisos: `POST_NOTIFICATIONS` y `RECEIVE_BOOT_COMPLETED`; el permiso dinámico
  interno de AndroidX. Sin `INTERNET`.
- Firma de depuración verificada con `apksigner` (solo para instalación directa).
- Enlace a la política en Perfil; compilado en el APK definitivo.
- 28 pruebas locales (19 de perfil y 9 de compartir), ktlint y detekt en verde;
  APK de pruebas instrumentadas de compartir compilado.
- La vCard y el QR solo incluyen los campos activados en la tarjeta; el QR se
  genera sin conexión y se comprueba leyéndolo de nuevo con ZXing.
- Sitio público con `index.html`, `privacidad.html` y `eula.html`: enlaces
  internos completos, sin scripts ni recursos externos.
- La política y la ficha describen únicamente funciones ya implementadas.
