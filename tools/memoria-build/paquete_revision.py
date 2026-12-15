#!/usr/bin/env python3
"""Prepara el lote para revisión humana. Nunca autoriza ni publica automáticamente."""
import argparse
import json
from pathlib import Path
from catalogo_publico import cargar_17_13, candidato, digest


def preparar(base):
    elegibles=[]
    excluidos=[]
    for evento in base['acontecimientos']:
        eid=evento['id']
        try:
            contenido=candidato(base,eid)
        except ValueError as err:
            excluidos.append({'acontecimientoId':eid,'motivo':str(err)})
            continue
        elegibles.append({'acontecimientoId':eid,'sha256':digest(contenido),
                          'decision':'PENDIENTE','actaRevision':'','contenido':contenido})
    return {'estado':'BORRADOR EDITORIAL - NO DISTRIBUIR EN APK', 'candidatos':elegibles, 'excluidos':excluidos,
            'conceptos_pendientes':[c for c in base['conceptos'] if c['revision']['estado']!='APROBADO'],
            'vinculos_pendientes':[v for v in base['vinculosConceptos'] if v['revision']['estado']!='APROBADO']}


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--salida',type=Path,required=True)
    a=p.parse_args()
    lote=preparar(cargar_17_13())
    a.salida.parent.mkdir(parents=True,exist_ok=True)
    a.salida.write_text(json.dumps(lote,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(f"{len(lote['candidatos'])} candidatos sin autorización; {len(lote['excluidos'])} excluidos; {len(lote['conceptos_pendientes'])} conceptos pendientes")

if __name__=='__main__':
    main()
