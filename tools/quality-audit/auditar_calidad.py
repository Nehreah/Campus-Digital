#!/usr/bin/env python3
"""Contraste de tokens opacos e inventario Maven CycloneDX; no certifica APK ni UI."""
import argparse
import json
from pathlib import Path
import re
from urllib.parse import quote

ROOT = Path(__file__).resolve().parents[2]
TOKENS = ROOT / 'core/designsystem/src/main/kotlin/com/campusdigital/core/designsystem/memoria/TokensMemoria.kt'
TEXT = [('texto', 'fondo'), ('texto', 'superficie'), ('textoSecundario', 'fondo'),
        ('textoSecundario', 'superficie'), ('textoSecundario', 'seleccionado'),
        ('sobrePrimario', 'primario'), ('sobreSeleccionado', 'seleccionado'),
        ('sobreTerritorio', 'territorio'), ('sobreTerritorioSuave', 'territorioSuave'),
        ('sobreColeccion', 'coleccion'), ('sobreError', 'error')]
BORDERS = [('borde', 'fondo'), ('borde', 'superficie'), ('borde', 'seleccionado')]
VARIANTS = ('fossRelease', 'playRelease')


def luminance(argb):
    if not re.fullmatch(r'FF[0-9A-Fa-f]{6}', argb):
        raise ValueError('Se requiere ARGB opaco')
    vals = [int(argb[i:i+2], 16) / 255 for i in (2, 4, 6)]
    return sum(w * (v/12.92 if v <= .04045 else ((v+.055)/1.055)**2.4)
               for w, v in zip((.2126, .7152, .0722), vals))


def contrast(a, b):
    low, high = sorted((luminance(a), luminance(b)))
    return (high+.05)/(low+.05)


def audit_tokens(source):
    rows = []
    for name in ('MemoriaClara', 'MemoriaOscura'):
        m = re.search(r'\bval '+name+r'\s*=\s*PaletaMemoria\((.*?)\n\)', source, re.S)
        if not m:
            raise ValueError(f'Paleta ausente: {name}')
        colors = dict(re.findall(r'(\w+)\s*=\s*0x([0-9A-Fa-f]{8})\b', m[1]))
        for pairs, minimum in ((TEXT, 4.5), (BORDERS, 3.0)):
            for a, b in pairs:
                ratio = contrast(colors[a], colors[b])
                rows.append({'palette': name, 'pair': f'{a}/{b}', 'ratio': ratio,
                             'minimum': minimum, 'ok': ratio >= minimum})
    touch = re.search(r'\bTACTIL_MINIMA\s*=\s*(\d+)\b', source)
    if not touch or int(touch[1]) < 48:
        raise ValueError('Token de objetivo táctil inferior a 48 dp o ausente')
    return rows


def make_bom(data, variant):
    if variant not in VARIANTS or data.get('variant') != variant:
        raise ValueError('Variante incorrecta')
    components = data.get('components')
    if not isinstance(components, list) or not components:
        raise ValueError('Inventario vacío o inválido')
    items = {}
    for c in components:
        g, n, v = (c.get(k) for k in ('group', 'name', 'version'))
        if not all(isinstance(x, str) and re.fullmatch(r'[A-Za-z0-9_.+~-]+', x) for x in (g,n,v)):
            raise ValueError('Coordenadas Maven inválidas')
        if (g.startswith('org.maplibre') or
                (g=='androidx.compose.material' and n.startswith('material-icons-extended'))):
            raise ValueError(f'Dependencia pesada eliminada todavía resuelta: {g}:{n}')
        purl = f'pkg:maven/{quote(g, safe="")}/{quote(n, safe="")}@{quote(v, safe="")}'
        items[purl] = {'type': 'library', 'group': g, 'name': n, 'version': v,
                       'purl': purl, 'bom-ref': purl}
    return {'bomFormat': 'CycloneDX', 'specVersion': '1.6', 'version': 1,
            'metadata': {'component': {'type': 'application', 'name': 'CampusDigital',
                                      'bom-ref': f'CampusDigital:{variant}'},
                         'properties': [{'name': 'campusdigital:variant', 'value': variant},
                                        {'name': 'campusdigital:scope', 'value': 'resolved Maven runtime inventory; not APK contents'}]},
            'components': [items[k] for k in sorted(items)]}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--inventario', type=Path)
    args = parser.parse_args()
    rows = audit_tokens(TOKENS.read_text(encoding='utf-8'))
    for row in rows:
        print(f"{row['palette']} {row['pair']}: {row['ratio']:.3f} / {row['minimum']} {'OK' if row['ok'] else 'ERROR'}")
    if not all(row['ok'] for row in rows):
        return 1
    if args.inventario:
        # Validar ambos antes de publicar cualquiera.
        boms = {v: make_bom(json.loads((args.inventario / f'{v}.json').read_text()), v) for v in VARIANTS}
        for v, bom in boms.items():
            dest = args.inventario / f'{v}.cdx.json'
            dest.write_text(json.dumps(bom, indent=2, ensure_ascii=False)+'\n', encoding='utf-8')
            print(f'{dest}: {len(bom["components"])} componentes Maven')
    else:
        print('Solo tokens: sin inventario Gradle ni resultado OSV.')
    return 0


if __name__ == '__main__':
    raise SystemExit(main())
