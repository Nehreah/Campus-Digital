#!/usr/bin/env python3
"""Combina la capa 17.07 con la extracción inmutable; nunca exporta al APK."""
import copy
import hashlib
import json
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
EDITORIAL=ROOT/'content/memoria/editorial'

def combinar(base, capa, base_bytes, *, microfase="17.07"):
    fases = {"17.07": (2, {"hito_009","hito_012","hito_020","hito_022"}),
             "17.08": (3, {"hito_025","hito_026","hito_029","hito_031","hito_033","hito_035","hito_042","hito_045","hito_047"}),
             "17.09": (4, {"hito_003","hito_007","hito_010","hito_011","hito_014","hito_021","hito_027"}),
             "17.10": (5, {"hito_028","hito_034","hito_040","hito_041","hito_043","hito_046","hito_048","hito_050"}),
             "17.11": (6, {"hito_001","hito_002","hito_004","hito_005","hito_006","hito_008","hito_013"}),
             "17.12": (7, {"hito_015","hito_016","hito_017","hito_018","hito_019","hito_023","hito_024","hito_030","hito_032","hito_036","hito_037","hito_038","hito_039","hito_044","hito_049"})}
    numero, alcance = fases[microfase]
    if base["revisionContenido"] != numero-1: raise ValueError("Orden de revisión incorrecto")
    if hashlib.sha256(base_bytes).hexdigest()!=capa['sha256Base'] or json.loads(base_bytes)!=base:
        raise ValueError('Extracción distinta de la revisada')
    if capa['version']!=1 or capa['microfase']!=microfase or capa['publicable'] is not False:
        raise ValueError('Capa no admitida')
    if set(capa['alcance'])!=alcance or len(capa['alcance'])!=len(alcance):
        raise ValueError('Alcance inesperado')
    resultado=copy.deepcopy(base)
    for familia in ('acontecimientos','afirmaciones','fuentes','evidencias'):
        clave=(lambda x:(x['afirmacionId'],x['fuenteId'])) if familia=='evidencias' else lambda x:x['id']
        original={clave(x):x for x in resultado[familia]}
        vistos=set()
        for x in capa[familia]:
            k=clave(x)
            if k in vistos: raise ValueError('Duplicado en capa')
            vistos.add(k)
            if familia=='acontecimientos':
                if k not in alcance or k not in original or x['fecha']!=original[k]['fecha'] or x['territorio']!=original[k]['territorio']: raise ValueError('Cambio de identidad o fecha')
            elif familia=='afirmaciones':
                if k not in original or x['acontecimientoId'] not in alcance or x['acontecimientoId']!=original[k]['acontecimientoId'] or x['tipo']!=original[k]['tipo']: raise ValueError('Afirmación ajena al alcance')
            elif familia=='evidencias':
                if x['afirmacionId'] not in {i+'_fact' for i in alcance}: raise ValueError('Evidencia ajena al alcance')
            if familia=='fuentes' and k in original and original[k]['revision']['estado']=='APROBADO':
                raise ValueError('Fuente previamente aprobada: requiere revisión explícita')
            if x['revision']['numero']!=numero: raise ValueError('Revisión inesperada')
            original[k]=copy.deepcopy(x)
        resultado[familia]=list(original.values())
    if {x['id'] for x in capa['acontecimientos']}!=alcance or {x['id'] for x in capa['afirmaciones']}!={i+s for i in alcance for s in ('_fact','_reading')}:
        raise ValueError('Revisión incompleta')
    fuentes={x['id']:x for x in resultado['fuentes']}
    for a in capa['afirmaciones']:
        if a['revision']['estado']=='APROBADO':
            if not any(e['afirmacionId']==a['id'] and e['papel']=='RESPALDA' and e['revision']['estado']=='APROBADO' and e['localizador'].strip() and fuentes.get(e['fuenteId'],{}).get('revision',{}).get('estado')=='APROBADO' for e in capa['evidencias']):
                raise ValueError('Afirmación sin respaldo revisado')
    for e in capa['evidencias']:
        if e['fuenteId'] not in fuentes: raise ValueError('Fuente ausente')
    resultado['revisionContenido']=numero
    return resultado

def cargar():
    raw=(EDITORIAL/'catalogo_borrador.json').read_bytes()
    capa=json.loads((EDITORIAL/'revision_17_07.json').read_text())
    return combinar(json.loads(raw),capa,raw)

def bytes_canonicos(catalogo):
    return json.dumps(catalogo, ensure_ascii=False, sort_keys=True, separators=(',', ':')).encode('utf-8')

def cargar_17_08():
    base=cargar()
    capa=json.loads((EDITORIAL/'revision_17_08.json').read_text(encoding='utf-8'))
    if capa['sha256CapaAnterior'] != hashlib.sha256((EDITORIAL/'revision_17_07.json').read_bytes()).hexdigest():
        raise ValueError('Capa anterior distinta de la revisada')
    return combinar(base,capa,bytes_canonicos(base),microfase='17.08')

def cargar_17_09():
    base=cargar_17_08()
    capa=json.loads((EDITORIAL/'revision_17_09.json').read_text(encoding='utf-8'))
    if capa['sha256CapaAnterior'] != hashlib.sha256((EDITORIAL/'revision_17_08.json').read_bytes()).hexdigest():
        raise ValueError('Capa anterior distinta de la revisada')
    return combinar(base,capa,bytes_canonicos(base),microfase='17.09')

def cargar_17_10():
    base=cargar_17_09()
    capa=json.loads((EDITORIAL/'revision_17_10.json').read_text(encoding='utf-8'))
    if capa['sha256CapaAnterior'] != hashlib.sha256((EDITORIAL/'revision_17_09.json').read_bytes()).hexdigest():
        raise ValueError('Capa anterior distinta de la revisada')
    return combinar(base,capa,bytes_canonicos(base),microfase='17.10')

def cargar_17_11():
    base=cargar_17_10()
    capa=json.loads((EDITORIAL/'revision_17_11.json').read_text(encoding='utf-8'))
    if capa['sha256CapaAnterior'] != hashlib.sha256((EDITORIAL/'revision_17_10.json').read_bytes()).hexdigest():
        raise ValueError('Capa anterior distinta de la revisada')
    return combinar(base,capa,bytes_canonicos(base),microfase='17.11')

def cargar_17_12():
    base=cargar_17_11()
    capa=json.loads((EDITORIAL/'revision_17_12.json').read_text(encoding='utf-8'))
    if capa['sha256CapaAnterior'] != hashlib.sha256((EDITORIAL/'revision_17_11.json').read_bytes()).hexdigest():
        raise ValueError('Capa anterior distinta de la revisada')
    return combinar(base,capa,bytes_canonicos(base),microfase='17.12')

if __name__=='__main__':
    import argparse
    parser=argparse.ArgumentParser(); g=parser.add_mutually_exclusive_group(); g.add_argument('--revision-17-08',action='store_true'); g.add_argument('--revision-17-09',action='store_true'); g.add_argument('--revision-17-10',action='store_true'); g.add_argument('--revision-17-11',action='store_true'); g.add_argument('--revision-17-12',action='store_true'); args=parser.parse_args()
    c=cargar_17_12() if args.revision_17_12 else cargar_17_11() if args.revision_17_11 else cargar_17_10() if args.revision_17_10 else cargar_17_09() if args.revision_17_09 else cargar_17_08() if args.revision_17_08 else cargar()
    print('Capa editorial válida; %d hitos, %d fuentes. No publicable.'%(len(c['acontecimientos']),len(c['fuentes'])))
