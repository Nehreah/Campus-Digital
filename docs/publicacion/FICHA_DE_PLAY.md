# Ficha de Google Play — CampusDigital

Borrador listo para copiar en Play Console. Los campos marcados **«completar»**
dependen de la cuenta y no deben publicarse con valores de ejemplo.

## Identidad de la app

| Campo | Valor |
|---|---|
| Nombre (máx. 30) | `CampusDigital` |
| Paquete | `com.campusdigital` |
| Categoría | Educación |
| Etiquetas | Educación, Productividad |
| Desarrollador | **Completar** con el nombre público de la cuenta |
| Correo de contacto | **Completar** con un correo que revise el titular |
| Sitio web | `https://github.com/Nehreah/Campus-Digital` |
| Política de privacidad | `https://nehreah.github.io/Campus-Digital/privacidad.html` |
| Versión inicial | `0.1.0` (`versionCode` 1) |
| Precio | Gratis, sin compras integradas y sin anuncios |
| Público objetivo | Comunidad universitaria; no dirigida a niños |

La URL de privacidad supone activar GitHub Pages sobre la carpeta `docs/`. Si se
usa otro dominio, hay que cambiarla también en la ficha y en el enlace dentro
de la app.

## Descripción corta (máx. 80)

> Historial, horario y tareas de Univalle, sin conexión y en tu dispositivo.

(75 caracteres.)

## Descripción completa (máx. 4000)

> CampusDigital reúne tu vida académica en una app sin conexión, pensada para
> estudiantes de la Universidad del Valle.
>
> Importa el tabulado del SIRA y consulta tu historial por semestre, tus
> créditos, promedios y estímulos. La app calcula el semestre actual según el
> calendario académico y te muestra tu horario, tus clases y tus tareas.
>
> Organiza tus tareas por asignatura: crea recordatorios locales, elige
> compañeros y adjunta PDF, imágenes o enlaces. Antes de una entrega, revisa la
> fecha, la prioridad y el peso. Al cambiar de semestre, el Archivo conserva tus
> tareas anteriores en solo lectura.
>
> Privacidad por diseño:
>
> • Sin cuentas, sin publicidad y sin analítica.
> • Sin permiso de Internet: tus datos no salen del teléfono.
> • Base de datos y anexos cifrados.
> • El PDF del SIRA se lee sin guardar una copia.
> • Tú decides qué datos muestra tu tarjeta estudiantil.
> • Comparte la tarjeta como imagen, texto o contacto .vcf, o muéstrala como QR.
>
> CampusDigital es un proyecto independiente y no es una aplicación oficial de
> la Universidad del Valle. Es software libre con licencia GPL-3.0-or-later.

## Recursos gráficos

| Recurso | Requisito | Estado |
|---|---|---|
| Icono | PNG 512 × 512, sin transparencia | **Pendiente** |
| Gráfico destacado | PNG o JPEG 1024 × 500 | **Pendiente** |
| Capturas de teléfono | 2 a 8, mínimo 320 px y máximo 3840 px por lado, 16:9 o 9:16 | **Pendiente** |
| Capturas de tablet | Opcionales | No prioritario |

Capturas sugeridas, siempre con datos ficticios (por ejemplo, «Ana Pérez»):

1. **Perfil** con la tarjeta estudiantil y los interruptores de privacidad.
2. **Carrera → Pensum** con un semestre y sus materias.
3. **Carrera → Métricas** con la evolución por periodo.
4. **Horario** semanal con bloques y el botón «Ir al edificio».
5. **Tareas del semestre** con una tarea próxima.
6. **Archivo de tareas** en solo lectura.

No incluir capturas con datos reales del SIRA, nombres de compañeros,
teléfonos, correos ni archivos personales.

## Clasificación de contenido

Respuestas previstas para el cuestionario IARC:

- Violencia, miedo, sexualidad, lenguaje soez, drogas, alcohol, tabaco y juego:
  **no**.
- Compras integradas: **no**.
- Anuncios: **no**.
- Contenido generado por usuarios visible para otras personas: **no** (las
  tareas y los anexos son privados y locales).
- Ubicación compartida: **no**.
- Permiso para compartir ubicación con otros usuarios: **no**.

Resultado esperado: **Apto para todo público**. Confirmar el resultado que
muestre Play Console antes de enviar.

## Acceso para revisión

- **No hay inicio de sesión ni cuenta de demostración.** Todas las funciones
  están disponibles al abrir la app.
- El perfil se completa con datos ficticios; solo el nombre es obligatorio.
- El horario del periodo `II-2026` viene incluido en el APK.
- Para probar la importación, adjuntar en las notas de revisión un tabulado del
  SIRA **anonimizado**. No subir el PDF real con datos personales.

## Declaraciones de la app

- **Seguridad de datos:** ver `SEGURIDAD_DE_DATOS.md`. La app no recopila ni
  comparte datos; todo el procesamiento es local.
- **Política de privacidad:** publicar `docs/privacidad.html` y pegar la URL en
  Play Console y en la app.
- **Anuncios:** no contiene anuncios.
- **Acceso especial:** no requiere permisos sensibles ni acceso restringido.
- **Familias:** no forma parte del programa Families.
- **Noticias:** no es una app de noticias.
- **Gobierno, salud, finanzas:** no aplica.
- **COVID-19:** no aplica.

## Ficha de la versión

- **Notas de la versión 0.1.0:** primera versión de prueba. Perfil, importación
  del SIRA, pensum, métricas, horario, tareas con anexos y recordatorios, y
  archivo por cambio de semestre.
- **País/región:** Colombia inicialmente; ampliar solo si hay capacidad de
  atender soporte.
- **Track inicial:** pruebas cerradas.
- **Formato:** AAB firmado con la clave de carga. El APK de `docs/` es solo para
  instalación directa y no se sube a Play.

## Pendientes antes de enviar

- [ ] Completar nombre público, correo de contacto y datos de la cuenta.
- [ ] Publicar la política de privacidad en una URL HTTPS activa.
- [x] Añadir el enlace a la política dentro de la app (Perfil).
- [ ] Crear el icono, el gráfico destacado y las capturas.
- [ ] Preparar un tabulado del SIRA anonimizado para los revisores.
- [ ] Firmar el AAB con la clave de carga (nunca commitear la clave).
- [ ] Completar Seguridad de datos y clasificación de contenido.
- [ ] Revisar que la ficha no use escudo ni marca oficial de la universidad.
