# Política de privacidad de CampusDigital

**Versión 1.0 — vigente desde el 11 de diciembre de 2026.**

CampusDigital es una aplicación independiente para la comunidad estudiantil de
la Universidad del Valle. **No es una aplicación oficial de la universidad.**

- **Responsable:** el desarrollador de CampusDigital, identificado en la ficha
  de Google Play y en el repositorio
  [github.com/Nehreah/Campus-Digital](https://github.com/Nehreah/Campus-Digital).
- **Contacto de privacidad:** las
  [incidencias del repositorio](https://github.com/Nehreah/Campus-Digital/issues).
- **Texto publicado:** `docs/privacidad.html`, disponible como página web
  estándar en la URL que se indique en Google Play. El sitio público incluye
  también `docs/index.html` y `docs/eula.html`.

## 1. Resumen

CampusDigital funciona **sin conexión** y guarda tu información **solo en tu
dispositivo**. La aplicación:

- no crea cuentas ni pide inicio de sesión;
- no tiene servidores propios;
- no incluye analítica, publicidad ni rastreadores;
- no solicita el permiso de Internet;
- no vende ni comparte tus datos personales.

## 2. Qué información guarda la aplicación

Solo guarda lo que tú escribes, eliges o importas:

| Información | Origen | Obligatoria |
|---|---|---|
| Nombre, apellido, carrera, código, correo, teléfono y enlaces de perfil | Los escribes tú | Solo el nombre |
| Periodos, matrículas, asignaturas, créditos, notas, promedios y estímulos | El tabulado del SIRA que tú seleccionas | No |
| Horario y bloques de clase | El paquete incluido en la app y tus ajustes | No |
| Tareas: título, descripción, fechas, prioridad, estado, peso y nota | Los escribes tú | No |
| Compañeros de una tarea: nombre, teléfono y correo | Los escribes tú o los eliges con el selector del sistema | No |
| Anexos: PDF, imágenes y enlaces | Los eliges tú con el selector del sistema | No |
| Preferencias de la tarjeta y recordatorios | Tus elecciones | No |

El PDF del SIRA se lee en memoria para extraer los datos y **no se guarda una
copia**. Los archivos que adjuntas a una tarea sí se copian al almacenamiento
privado de la app para que sigan disponibles sin conexión.

## 3. Para qué se usa

La información se usa únicamente para las funciones de la aplicación:

- mostrar tu perfil y tu tarjeta estudiantil;
- organizar tu historial académico y calcular promedios y métricas;
- mostrar tu horario y ayudarte a ubicar tus clases;
- crear, editar y archivar tareas, compañeros y anexos;
- programar recordatorios locales;
- conservar un archivo de solo lectura de semestres anteriores.

No se usa para publicidad, perfilamiento comercial, investigación ni ninguna
finalidad distinta de las anteriores.

## 4. Qué no hace la aplicación

- No transmite tu información a servidores propios ni de terceros.
- No usa servicios de analítica, publicidad, informes de fallos ni redes
  sociales.
- No accede a tu ubicación, cámara, micrófono, mensajes, llamadas ni a la lista
  completa de contactos.
- No lee tu almacenamiento completo: solo recibe los archivos que eliges con el
  selector del sistema.
- No comparte tu información con otras aplicaciones salvo cuando tú pulsas
  «Abrir» o usas «Compartir».

## 5. Permisos de Android

| Permiso | Para qué | Cuándo se pide |
|---|---|---|
| `POST_NOTIFICATIONS` | Mostrar recordatorios locales de tareas | Al guardar la primera tarea con aviso en Android 13 o posterior |
| `RECEIVE_BOOT_COMPLETED` | Reprogramar los recordatorios tras reiniciar | Se declara en el manifiesto; no muestra un diálogo |

La app **no** pide `READ_CONTACTS`, permisos de almacenamiento, ubicación,
cámara, micrófono ni acceso a Internet. El selector de contactos y el selector
de archivos son pantallas del sistema: la app solo recibe el elemento que tú
eliges.

## 6. Seguridad

- La base de datos se cifra con SQLCipher (AES-256).
- La clave se protege con Android Keystore y no se escribe en texto plano.
- Los anexos se guardan cifrados en el almacenamiento privado de la app.
- La copia de seguridad en la nube de Android está desactivada
  (`allowBackup=false`).
- Los archivos que abre otra aplicación se entregan con un permiso temporal de
  solo lectura.

Ningún sistema es infalible. Si pierdes el dispositivo o se compromete el
sistema operativo, otra persona podría acceder a los datos. Mantén actualizado
Android y usa el bloqueo de pantalla del dispositivo.

## 7. Conservación y eliminación

Tus datos permanecen en el dispositivo hasta que:

- borres una tarea, un anexo o un dato desde la app;
- archives una tarea y confirmes la eliminación de sus PDF;
- desinstales la aplicación.

Al desinstalar CampusDigital se eliminan la base de datos cifrada y los anexos
del almacenamiento privado. **No existe una copia en servidores nuestros.** Las
copias que hayas exportado a otra carpeta o compartido con otra aplicación no
forman parte del almacenamiento privado y no se eliminan al desinstalar. La
exportación cifrada para cambiar de teléfono llegará en la fase 16.1; hasta
entonces, desinstalar borra la información.

## 8. Servicios y aplicaciones de terceros

La app puede abrir enlaces `https` en tu navegador, abrir archivos PDF o imágenes
en el visor que elijas y compartir la tarjeta como imagen, texto o contacto
`.vcf` mediante el selector del sistema. Esa aplicación externa recibe el
contenido y aplica su propia política de privacidad. CampusDigital solo guarda
la URL o el archivo que tú autorizaste. El código QR se dibuja en el dispositivo
y no se envía a ningún servidor.

Los selectores de contactos y de archivos pertenecen al sistema Android. La app
no controla esos servicios.

## 9. Menores de edad

CampusDigital está pensada para la comunidad universitaria y no se dirige a
menores de 13 años. No recopila datos de forma remota ni crea perfiles de
usuarios.

## 10. Tus derechos

Como los datos están solo en tu dispositivo, puedes ejercer el acceso,
corrección y supresión directamente en la app o desinstalándola. Para dudas
sobre esta política, abre una incidencia en el repositorio. También puedes
presentar una consulta o reclamo ante la Superintendencia de Industria y
Comercio de Colombia, autoridad de protección de datos personales.

## 11. Cambios

Si esta política cambia, se publicará una nueva versión en la misma URL con su
fecha de vigencia. Los cambios importantes se anunciarán en las notas de la
versión de la app.

## 12. Contacto

- Repositorio: <https://github.com/Nehreah/Campus-Digital>
- Incidencias y solicitudes de privacidad:
  <https://github.com/Nehreah/Campus-Digital/issues>
