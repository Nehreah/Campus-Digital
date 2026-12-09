# ADR 0003 — Sin bloqueo biométrico ni FLAG_SECURE

- **Fecha:** 8 de diciembre de 2026
- **Estado:** aceptado
- **Fase:** 3.4 (retirada)

## Contexto

El plan v2.0 incluía una fase 3.4 para añadir un bloqueo opcional con biometría
en Perfil y Carrera, junto con `FLAG_SECURE` para impedir capturas de pantalla.
Su criterio de aceptación era una prueba manual en dispositivo.

Al cerrar la fase 3.2 se decidió retirar ese alcance del proyecto. Este ADR
deja constancia de la decisión para que la fase no se reintroduzca por inercia.

## Decisiones

1. **La fase 3.4 se elimina del plan.** No se implementará el bloqueo
   biométrico ni se creará el módulo `:platform:*` asociado. Tampoco se añade
   la dependencia `androidx.biometric`.
2. **No se activa `FLAG_SECURE`.** Las pantallas de Perfil y Carrera se pueden
   capturar y aparecen en la vista de recientes como el resto de la app.
3. **La protección en reposo no cambia.** Siguen vigentes SQLCipher con la
   clave envuelta en Android Keystore, `allowBackup=false` y DataStore cifrado
   con Tink (fases 2.3 y 2.4).
4. **Revisión futura.** Si se reconsidera, exigirá una fase nueva y una
   actualización de este ADR; no forma parte de la fase 3.3.

## Consecuencias

- El plan queda en **89 microfases** y el porcentaje de avance se calcula sobre
  ese total.
- No hay módulo, código ni pruebas que ejecutar para esta fase: se retira
  antes de implementarse.
- Queda un **riesgo aceptado**: quien tenga el teléfono desbloqueado puede ver
  Perfil y Carrera, y hacer capturas de esas pantallas. El cifrado en reposo
  protege el archivo, no una sesión ya abierta.
- La alternativa de mantener la fase como opcional se descarta por decisión de
  alcance: no se añaden un módulo ni una dependencia nuevos.
