#!/usr/bin/env python3
"""Regresión de modelos puros; no compila Compose, SQLDelight ni el APK."""
from pathlib import Path
import re
import subprocess
import tempfile
ROOT = Path(__file__).resolve().parents[2]
HERE = Path(__file__).resolve().parent

def main():
    modelo = ROOT / 'core/model/src/commonMain/kotlin/com/campusdigital/core/model/memoria'
    dominio = ROOT / 'core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/memoria'
    feature = ROOT / 'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
    fuentes = sorted(modelo.glob('*.kt')) + sorted(dominio.glob('*.kt'))
    fuentes += sorted(feature.glob('Modelo*.kt')) + sorted(feature.glob('Banco*.kt'))
    fuentes += [feature / 'SeccionMemoria.kt', feature / 'ZorritoPixelCiclo.kt']
    pruebas = sorted(HERE.glob('Test*.kt'))
    if len(pruebas) < 16:
        raise SystemExit('Faltan ejecutores de regresión de Memoria')
    with tempfile.TemporaryDirectory(prefix='memoria-regresion-') as tmp:
        jar = Path(tmp) / 'regresion.jar'
        subprocess.run(['kotlinc', *map(str, fuentes + pruebas), '-include-runtime', '-d', str(jar)], check=True)
        for prueba in pruebas:
            paquete = re.search(r'^package\s+([\w.]+)', prueba.read_text(), re.M)
            clase = (paquete[1] + '.' if paquete else '') + prueba.stem + 'Kt'
            print(prueba.name, flush=True)
            subprocess.run(['java', '-cp', str(jar), clase], check=True)
    print(f'{len(pruebas)}/{len(pruebas)} ejecutores JVM aprobados')

if __name__ == '__main__':
    main()
