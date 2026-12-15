# Matriz interna de seguridad de datos (no es una declaración enviada)

La política de Google Play distingue procesamiento local de transmisión fuera del dispositivo. Esta matriz debe cotejarse con el AAB, SDK, tráfico y proveedores reales; no basta leer los manifiestos fuente.

| Dato / operación | Tratamiento previsto | Evidencia requerida |
|---|---|---|
| Perfil, código, matrícula, notas, tareas y preferencias | Privado local; compartición explícita de campos elegidos | Base, cifrado, tráfico, interfaz y prueba de exportación |
| PDF y anexos seleccionados | Importación local; anexos persistentes según función | Selección SAF, retención, eliminación y respaldo |
| Ubicación | Uso puntual en mapa o compatibilidad BLE; sin envío previsto | Permisos fusionados, prueba de revocación y tráfico |
| Bluetooth y tarjetas | Intercambio explícito con otro dispositivo | Consentimiento, contenido real del intercambio y tratamiento según reglas de Play |
| Noticias, objetos, catálogos, actualizaciones | Solicitudes de contenido público; posibles IP y metadatos técnicos en proveedores | Inventario de endpoints, SDK y retención; ausencia de parámetros de perfil |
| Exportación cifrada y enlaces externos | Acción voluntaria con destinatario elegido | Alcance de URI, advertencias y responsabilidades de terceros |
| Opiniones y reflexiones | No se prevé recopilar opiniones políticas; reflexiones temporales | Prueba de ausencia de telemetría y almacenamiento no autorizado |
| Notificaciones | Recordatorios locales y avisos públicos | Permisos, origen y ausencia de datos sensibles en registros |

No declarar automáticamente «no se recopilan datos», «no se comparten datos» ni «todo cifrado en tránsito». Revisar cualquier SDK de terceros, registros del alojamiento, transferencias voluntarias y excepciones aplicables. Identificar responsable, canal privado y plazos de retención antes de aprobar. Si la app no permite crear cuentas, comprobar la aplicabilidad de las reglas de eliminación de cuentas, sin confundirla con la eliminación de datos locales.
