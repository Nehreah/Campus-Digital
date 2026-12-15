#!/usr/bin/env python3
"""Inventario editorial de Memoria; solo lectura. Nunca autoriza ni genera contenido público."""
import json
from collections import Counter
from pathlib import Path
from catalogo_publico import digest, FAMILIAS

ROOT = Path(__file__).resolve().parents[2]
EDITORIAL = ROOT/'content/memoria/editorial'
ASSET = ROOT/'feature/historia/src/main/assets/memoria/catalogo_publico.json'

def auditar(lote, acta, publico):
    aprobados = {a['acontecimientoId']: a['sha256'] for a in acta['autorizaciones']}
    estados = Counter()
    filas = []
    for candidato in lote['candidatos']:
        contenido = candidato['contenido']
        evento = contenido['acontecimientos'][0]
        eid = candidato['acontecimientoId']
        if evento['id'] != eid or digest(contenido) != candidato['sha256']:
            raise ValueError('Candidato alterado: '+eid)
        autorizado = aprobados.get(eid) == candidato['sha256']
        estados[evento['territorio']] += 1
        filas.append({'id': eid, 'titulo': evento['titulo'], 'territorio': evento['territorio'],
                      'fecha': evento['fecha']['etiqueta'], 'fecha_aproximada': evento['fecha']['aproximada'],
                      'sha256': candidato['sha256'], 'autorizado': autorizado,
                      'hechos': len(contenido['afirmaciones']), 'evidencias': len(contenido['evidencias'])})
    return {'candidatos': len(filas), 'excluidos': len(lote['excluidos']),
            'territorios': dict(sorted(estados.items())),
            'conceptos_pendientes': len(lote['conceptos_pendientes']),
            'vinculos_pendientes': len(lote['vinculos_pendientes']),
            'autorizaciones': len(aprobados),
            'publico': {k: len(publico[k]) for k in FAMILIAS},
            'inventario_no_distribuir': filas}

if __name__ == '__main__':
    leer = lambda nombre: json.loads((EDITORIAL/nombre).read_text())
    reporte = auditar(leer('lote_revision_publicacion.json'), leer('autorizaciones_publicas.json'),json.loads(ASSET.read_text()))
    print(json.dumps(reporte, ensure_ascii=False, indent=2))
