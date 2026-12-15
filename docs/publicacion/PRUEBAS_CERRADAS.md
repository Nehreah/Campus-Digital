# Pruebas cerradas y publicación temprana

Estado: **documentación preparada; pruebas cerradas aún no iniciadas.** Hace
falta la cuenta de desarrollador, la clave de carga y los recursos de la ficha.
El calendario de Google manda: no se puede sustituir con tokens ni con prisas.

## 1. Requisitos verificados (11 de diciembre de 2026)

| Requisito | Situación de CampusDigital |
|---|---|
| Cuenta de desarrollador | **Pendiente.** Cuenta personal u organización; la personal exige identidad, dispositivo Android y, si se creó después del 13/11/2023, pruebas cerradas |
| Verificación de identidad | **Pendiente.** Documento y datos del titular |
| Verificación de dispositivo | **Pendiente.** Android 10 o posterior, sin root, con la app Play Console |
| Registro del paquete | **Pendiente.** Play lo intenta registrar automáticamente; `com.campusdigital` está libre en el repo |
| Pruebas cerradas | 12 testers como mínimo, con 14 días continuos y al menos 12 activos al solicitar producción |
| API objetivo | `targetSdk 36` (Android 16). Cumple la regla vigente desde el 31/08/2026 |
| Formato de entrega | AAB firmado. El APK de `docs/` es solo para instalación directa |
| Política de privacidad | Texto listo en `docs/privacidad.html`; falta publicarlo en HTTPS. La app ya enlaza la URL desde Perfil |
| Seguridad de datos | Formulario sin recopilación; ver `SEGURIDAD_DE_DATOS.md` |
| Clasificación de contenido | Cuestionario IARC; resultado esperado «Apto para todo público» |
| Cuenta de prueba para revisores | No hay inicio de sesión; adjuntar un SIRA anonimizado |

Fuentes consultadas:

- [Requisitos de pruebas para cuentas personales](https://support.google.com/googleplay/android-developer/answer/14151465)
- [Requisitos de Play Console](https://support.google.com/googleplay/android-developer/answer/10788890)
- [Nivel de API objetivo](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Verificación de desarrolladores de Android](https://developer.android.com/developer-verification/guides)
- [Política de privacidad](https://support.google.com/googleplay/android-developer/answer/9859455)

## 2. Antes de crear la prueba

- [ ] Crear la cuenta y pagar la tarifa única vigente.
- [ ] Verificar identidad y dispositivo con la app Play Console.
- [ ] Comprobar que `com.campusdigital` aparece como registrado o iniciar el
      registro con la huella SHA-256 de la clave de carga.
- [ ] Publicar `docs/privacidad.html` con GitHub Pages (Settings → Pages →
      rama principal, carpeta `/docs`) y abrir la URL en un navegador sin
      sesión.
- [x] Añadir el enlace a la política dentro de la app (Perfil).
- [ ] Crear el icono, el gráfico destacado y las capturas con datos ficticios.
- [ ] Completar la ficha con `FICHA_DE_PLAY.md`.
- [ ] Completar Seguridad de datos y clasificación de contenido.
- [ ] Preparar un SIRA anonimizado para las notas de revisión.
- [ ] Ejecutar la batería local y las pruebas instrumentadas en un dispositivo
      real (el AVD de este equipo no arranca).

## 3. Clave de carga y AAB

La clave de carga es un secreto del titular. **No se commitea**, no se comparte
y se guarda con copia de seguridad.

```bash
keytool -genkeypair -v \
  -keystore ~/campusdigital-upload.jks \
  -alias upload \
  -keyalg RSA -keysize 4096 -validity 10000
```

Pasos:

1. Guardar el `.jks` fuera del repositorio y una copia en un medio cifrado.
2. Configurar `keystore.properties` (ya ignorado por git) y la `signingConfig`
   de release en `app/build.gradle.kts`.
3. Inscribirse en Play App Signing al subir el primer AAB.
4. Compilar `./gradlew :app:bundleFossRelease` y probar ese artefacto, no solo
   el APK de depuración.
5. Subir el AAB al track de pruebas cerradas con las notas de versión.

La firma de depuración de `docs/CampusDigital-foss-debug.apk` sirve para
instalación directa, no para Play.

## 4. Convocatoria de testers

- Reclutar **15 a 20 personas** para tener margen: se necesitan 12 activas.
- Crear un grupo de Google o una lista de correos con los testers.
- Compartir el enlace de adhesión del track cerrado y pedir que **no se den de
  baja** durante los 14 días.
- Pedir instalación, uso real durante dos semanas y reporte por el canal
  acordado (incidencias de GitHub o formulario).
- Registrar cada adhesión y baja en una tabla; el contador de Play no perdona
  interrupciones.

## 5. Guion de prueba para testers

1. Completar el perfil con datos ficticios y probar la tarjeta con los
   interruptores de privacidad.
2. Importar un tabulado del SIRA anonimizado y revisar periodos, canceladas,
   créditos y promedios.
3. Abrir Pensum y Métricas; comparar el semestre actual con el calendario.
4. Revisar el horario, girar el teléfono y probar «Ir al edificio».
5. Crear una tarea, editarla y marcarla como entregada.
6. Adjuntar un PDF, una imagen y un enlace `https`; abrirlos y eliminar uno con
   confirmación.
7. Guardar un recordatorio y comprobarlo con la app cerrada y tras reiniciar.
8. Reimportar el SIRA sin una materia y confirmar que sus tareas pasan al
   Archivo y conservan los anexos.
9. Abrir el Archivo, exportar un PDF y confirmar el borrado solo de los PDF
   revisados.
10. Probar modo oscuro, letra grande, TalkBack y uso sin conexión.
11. Desinstalar y volver a instalar: comprobar que no queda información.

## 6. Calendario mínimo

| Día | Acción |
|---|---|
| D0 | Crear la prueba cerrada y subir el primer AAB |
| D1 | Revisión de Play y primeras adhesiones |
| D1–D14 | Los 12 testers deben permanecer adheridos sin interrupción |
| D15 | Verificar 12 activos y enviar la solicitud de producción |
| D15–D22 | Revisión de Google (suele tardar hasta 7 días) |
| Al aprobar | Producción con despliegue gradual 10 % → 50 % → 100 % |

## 7. Solicitud de acceso a producción

Preparar respuestas concretas para:

- **Reclutamiento:** cómo se consiguieron los testers y qué tan fácil fue.
- **Uso:** qué funciones probaron, durante cuánto tiempo y qué comentarios
  enviaron.
- **Público:** estudiantes de la Universidad del Valle, sede Meléndez.
- **Valor:** historial, horario y tareas sin conexión, con privacidad por diseño.
- **Instalaciones previstas:** rango realista para el primer año.
- **Cambios tras la prueba:** lista de errores corregidos y mejoras de usabilidad.
- **Criterio de preparación:** batería local, pruebas en dispositivo real,
  revisión de permisos y ficha completa.

## 8. Después de aprobar

- Publicar primero en producción gradual, no al 100 %.
- Revisar la consola de Play (fallos y ANR) sin añadir SDK de analítica.
- Mantener la política de privacidad y la declaración de datos al día.
- Guardar la clave de carga y el historial de versiones.
- No prometer en la ficha funciones que aún no existen (campus, mapa, historia,
  feed o compartir).
