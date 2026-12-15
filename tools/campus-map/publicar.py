"""Escritura atómica de los assets cartográficos generados."""
import tempfile
from pathlib import Path


def publicar(destino, contenido):
    with tempfile.NamedTemporaryFile(dir=destino.parent, delete=False) as f:
        temporal = Path(f.name)
        f.write(contenido)
    try:
        temporal.replace(destino)
    finally:
        temporal.unlink(missing_ok=True)
