# 7.1 — Preparación de publicación (intervención parcial)

La entrega acumulada es un ZIP de modificaciones, no una aplicación compilable por sí sola. No se ha creado cuenta, publicado política, enviado AAB ni iniciado una prueba cerrada. No existe aprobación para producción.

## Documentos preparados
- [Política de privacidad](../privacidad.html), borrador explícito.
- [Ficha de Play](FICHA_PLAY.md), texto y recursos pendientes.
- [Matriz de datos](SEGURIDAD_DATOS.md), declaraciones pendientes de evidencia.
- [Pruebas cerradas](PRUEBAS_CERRADAS.md), protocolo local-first.

## Requisitos externos revisados el 15 de diciembre de 2026
- Google Play, [pruebas de cuentas personales](https://support.google.com/googleplay/android-developer/answer/14151465): 12 inscritos continuos durante al menos 14 días para cuentas personales nuevas afectadas; después se solicita acceso, no se concede automáticamente.
- [Elegibilidad y cuenta](https://support.google.com/googleplay/android-developer/answer/13634888): titular autorizado y edad mínima de 18 años. No se delega identidad ni se eluden requisitos.
- [Ficha](https://support.google.com/googleplay/android-developer/answer/9859152) y [recursos](https://support.google.com/googleplay/android-developer/answer/9866151): límites 30/80/4000 caracteres, recursos y contacto real.
- [Preparación para revisión](https://support.google.com/googleplay/android-developer/answer/9859455) y [seguridad de datos](https://support.google.com/googleplay/android-developer/answer/10787469): política pública y dentro de la app, declaraciones reales, incluidos SDKs.
- [API objetivo](https://support.google.com/googleplay/android-developer/answer/11926878): referencia consultada exige API 36 para nuevas apps y actualizaciones móviles. El SDK de compilación no acredita targetSdk. [Calidad técnica](https://support.google.com/googleplay/android-developer/answer/17492799): verificar 16 KiB para código nativo, además de requisitos vigentes y compatibilidad. Revalidar en la consola antes de enviar.

## FOSS
Mantener variante sin dependencias propietarias, fuente completa correspondiente al binario, GPL-3.0-or-later y licencias de terceros verificadas. El archivo LICENSE y los scripts completos deben recuperarse del proyecto original. Validar reproducibilidad, firma, hash, tamaño ≤25 MiB según 16.3 y recursos offline. No publicar APK debug ni inventar hashes. La inclusión en F-Droid requiere revisión independiente de su [política](https://f-droid.org/docs/Inclusion_Policy/); no se presume aceptada.

## Bloqueos de publicación
- Proyecto base, AAB/APK release, firma, manifiestos fusionados, SBOM/OSV reales, rendimiento, accesibilidad, licencias y aprobación editorial de Memoria.
- Actualización persistente de horario en ejecución y pruebas del ADR 0005; no se reemplaza la última versión válida ante error ni se exige Internet para navegar.
- Responsable, contacto privado, URL pública y revisión jurídica, público objetivo y clasificación, prueba cerrada real cuando aplique.
- Verificar EULA del proyecto original: no está en el acumulado; no inventar condiciones contractuales.

Siguiente intervención: 16.6. La acreditación sigue condicionada a los resultados reales y a los requisitos externos; el avance documental no inicia el calendario de pruebas.
