#!/usr/bin/env python3
"""Compilación de revisión local, nunca autorización pública definitiva."""
import argparse
import json
from catalogo_publico import ROOT, candidato, digest, canonico, generar
from marco_manuscrito import cargar_17_13

ASSET = ROOT / 'feature/historia/src/debug/assets/memoria/catalogo_revision.json'
ACTA = ROOT / 'content/memoria/editorial/autorizaciones_temporales.json'
REVISION = 900000001

def preparar(base, lote, acta):
    if acta.get('uso') != 'REVISION_LOCAL_DEBUG' or acta.get('revisionContenido') != REVISION:
        raise ValueError('Acta temporal inválida')
    aprobados = {a['acontecimientoId']: a['sha256'] for a in lote['candidatos']}
    for a in acta['autorizaciones']:
        if aprobados.get(a['acontecimientoId']) != a['sha256']:
            raise ValueError('Candidato fuera del lote temporal')
    return generar(base, {k: acta[k] for k in ('versionEsquema','revisionContenido','autorizaciones')})

def main():
    p = argparse.ArgumentParser()
    p.add_argument('--verificar', action='store_true')
    args = p.parse_args()
    base = cargar_17_13()
    lote = json.loads((ACTA.parent / 'lote_revision_publicacion.json').read_text())
    acta = json.loads(ACTA.read_text())
    salida = canonico(preparar(base,lote,acta)) + b'\n'
    if args.verificar:
        if ASSET.read_bytes() != salida: raise ValueError('Asset temporal desactualizado')
    else:
        ASSET.parent.mkdir(parents=True, exist_ok=True)
        ASSET.write_bytes(salida)
    print('Catálogo temporal:',len(json.loads(salida)['acontecimientos']),'candidatos; solo debug')

if __name__ == '__main__':
    main()
