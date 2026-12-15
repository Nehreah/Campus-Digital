# Rotación y revocación de claves del feed firmado

- **Fase:** 9.3
- **Alcance:** firma Ed25519 de `feed/feed.json` (y posteriormente `version.json` / paquetes de horario).

## Principio

La aplicación incrusta **dos claves públicas** Ed25519 independientes:
1. **Principal (`k1`)**: firma las publicaciones habituales.
2. **Respaldo (`k2`)**: permanece guardada cifrada fuera del equipo de trabajo diario (por ejemplo, en bóveda o medio cifrado con `age`) y solo se activa en rotación programada o ante sospecha de compromiso.

La clave privada **nunca** se guarda dentro del repositorio ni se copia a rutas rastreadas por Git.

## Rotación planificada

1. Generar el nuevo par con `feedctl rotar-clave k2 /ruta/segura/k2.key docs/seguridad/k2.pub --feed feed/feed.json`.
2. Incluir la nueva clave pública en la siguiente versión de la app antes de retirar `k1`.
3. Firmar el feed con `k2.key` usando `feedctl firmar` (autoverifica contra `k2.pub`).
4. Una vez propagada la versión de la app que conoce `k2`, retirar `k1` en una versión posterior.

## Revocación de emergencia (si `k1` se filtra)

1. No volver a firmar con `k1.key`.
2. Publicar de inmediato un `feed.json` con `version` mayor que la última válida, firmado con la clave de respaldo `k2.key` (`kid: "k2"`).
3. Publicar una actualización de la app que elimine `k1` del conjunto de claves confiables y añada una nueva clave de respaldo (`k3`).
4. Revisar el historial con `gitleaks detect` y verificar el gancho `.githooks/pre-commit`.

## Protección local en Git

Activar los ganchos versionados en este repositorio:

```bash
git config core.hooksPath .githooks
```

El gancho `pre-commit` rechaza extensiones de claves (`.key`, `.pem`, `.p12`, `.jks`, `.age`), nombres `*privada*` y cabeceras PEM, y ejecuta `gitleaks protect --staged` si está instalado.
