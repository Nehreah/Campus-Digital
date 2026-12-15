# Protocolo de pruebas cerradas — no iniciadas

La cuenta de desarrollador debe pertenecer a un titular elegible y autorizado (Google Play exige 18 años como mínimo). No se inicia ninguna prueba ni se crea ninguna cuenta con esta entrega.

Para cuentas personales nuevas creadas después del 13 de noviembre de 2023, la política consultada exige al menos 12 participantes inscritos de forma continua durante 14 días antes de solicitar acceso a producción; verificar si aplica a la cuenta existente. No sustituir participación real por registros ficticios ni declarar aprobación automática.

## Antes de iniciar
- Proyecto completo integrado; AAB release firmado y comprobado por el titular autorizado, sin claves en Git; comprobar versión y compatibilidad, API objetivo y bibliotecas nativas.
- Política de privacidad definitiva publicada, ficha fiel al AAB, declaraciones revisadas y canal privado de incidencias.
- Pruebas básicas de seguridad, respaldo, importación y uso offline con datos ficticios; bloqueo ante vulnerabilidades o fallos críticos.

## Recorridos para participantes voluntarios
| ID | Escenario | Aceptación |
|---|---|---|
| LF01 | Instalación y primer arranque en modo avión | No espera por red; permite funciones locales y muestra ausencia de datos cuando corresponde |
| LF02 | Consultar noticias después de descargar, cerrar y reiniciar | Misma versión local y fecha de actualización |
| LF03 | Actualizar horario público por periodo | Paquete válido activo, horarios previos y bloques manuales intactos; pendiente de implementación |
| LF04 | Interrupción, datos inválidos y respuesta sin cambios | Última versión válida conservada; no se duplican avisos |
| LF05 | Actualizar APK y limpiar solo caché temporal | Persistencia y migraciones correctas |
| PR01 | Importación, tareas, recordatorios y respaldo | Datos ficticios íntegros, restauración confirmada |
| PR02 | Compartición voluntaria y permisos denegados | Alternativas locales, exposición solo autorizada |
| UI01 | Campus, Asuntos, Memoria y nueve retos | Navegación, estados vacíos, fuentes aprobadas y regreso accesible |
| UI02 | TalkBack y escalado al 200% | Acciones comprensibles sin color ni gestos obligatorios |
| RL01 | Rendimiento, R8 y compatibilidad 16 KiB | Evidencias release verificadas, sin fallos críticos |

## Registro de resultados
Guardar identificador anónimo de prueba, hash del artefacto, variante, API, fecha, caso, resultado, severidad y evidencia sanitizada. No almacenar nombres de estudiantes, capturas de expedientes, correos de participantes ni claves en el repositorio. El titular conserva la evidencia de inscripción y fechas en el canal autorizado. Registrar correcciones y repetir casos afectados. La matriz por sí sola no acredita pruebas ejecutadas ni acceso a producción.
