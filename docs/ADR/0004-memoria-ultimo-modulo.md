# ADR 0004 — Memoria, último módulo funcional

- Fecha: 14 de diciembre de 2026
- Estado: alcance y orden aceptados por el propietario; detalles técnicos pendientes de ejecución M17.

## Decisión

Memoria reemplaza Historia como etiqueta visible, sin cambiar hoy `Destino.HISTORIA`, ruta `historia`, `PantallaHistoria` ni `:feature:historia`. Conservar cinco destinos y añadir navegación interna cuando se ejecute 17.17. No incorporar WebView, Room, Hilt, una segunda app, telemetría política ni permisos nuevos obligatorios. Reutilizar SQLDelight/SQLCipher, kotlin-inject, Compose Material 3, build-logic y versiones fijadas.

Se retiran las nueve microfases M15 sin renumerar las demás; M17 añade 32 (total 121). Orden: M11–M14, 16.1–16.5, M17, 7.1 y 16.6. 16.1 sigue siendo respaldo cifrado; 17.16 integra progreso en ese respaldo y 17.32 repite los controles de release. M7 sigue diferida. iOS pasa a M18 opcional fuera del alcance. La siguiente microfase declarada sigue siendo 11.3.

## Contenido y diseño

El artículo del propietario es la columna vertebral conceptual; atlas como borrador verificable. Zorrito cañero gris en versión editorial y pixel art; no se asume mascota oficial ni derecho a marcas. Todos los contenidos disponibles sin jugar. Sin rankings, rachas, vidas ni adhesión ideológica como recompensa. Los derechos de las fotos y la evidencia por afirmación son obligatorios.

## Consecuencias

No se han cambiado fuentes Kotlin ni APK, no se ha ejecutado Gradle. El presupuesto vinculante sigue siendo APK foss release ≤25 MiB. El catálogo de trabajo no se incluye automáticamente en la aplicación. Ver `../PLAN.html`; registrar mediciones y pruebas reales en CHANGELOG al implementar.

## Aplicar actualización

El ZIP de actualización tiene rutas relativas a la raíz del proyecto. Extraer dentro de Campus-Digital-main y aceptar reemplazos; no sobrescribe archivos Kotlin ni binarios. La validación estática confirmó 23 páginas, 121 IDs de fase (59 marcados), 50 entradas y anclas únicas. La comprobación visual de Chromium no pudo realizarse por restricciones del entorno.

## Revisión de orden — inicio de M17

El propietario adelanta Memoria después de 16.2. El orden vigente es 16.1–16.2 → 17.01–17.32 → 16.3–16.5 → 7.1 → 16.6. Se conserva la numeración, la infraestructura de seguridad previa y el presupuesto de APK. La auditoría inicial [17.01](../memoria/ACTA_17_01.md) registra evidencia parcial; no hay rama Git en el ZIP. Las fases de release de M16 siguen siendo obligatorias. El desarrollo aislado puede continuar; la acreditación de integración y publicación queda bloqueada hasta las verificaciones pendientes. Esta revisión sustituye únicamente el orden original y sus dependencias temporales.
