#!/usr/bin/env python3
"""Proyección pública offline. APROBADO provisional no equivale a autorización final."""
import argparse
import copy
import hashlib
import json
from pathlib import Path
from marco_manuscrito import cargar_17_13

ROOT = Path(__file__).resolve().parents[2]
AUTORIZACIONES = ROOT / 'content/memoria/editorial/autorizaciones_publicas.json'
ASSET = ROOT / 'feature/historia/src/main/assets/memoria/catalogo_publico.json'
FAMILIAS = ('acontecimientos', 'fuentes', 'afirmaciones', 'evidencias', 'medios', 'lugares', 'conceptos', 'vinculosConceptos', 'vinculosLugares', 'relaciones', 'alias')


def canonico(obj):
    return json.dumps(obj, ensure_ascii=False, sort_keys=True, separators=(',', ':'), allow_nan=False).encode('utf-8')


def aprobado(registro):
    return registro['revision']['estado'] == 'APROBADO'


def limpiar(registro):
    r = copy.deepcopy(registro)
    r['revision']['nota'] = ''
    if 'afirmacionId' in r and 'fuenteId' in r:
        r['nota'] = ''
    return r


def candidato(base, eid):
    """Hechos respaldados y conceptos con vínculo aprobado; el hash abarca toda la proyección."""
    evento = next((e for e in base['acontecimientos'] if e['id'] == eid and aprobado(e)), None)
    if evento is None:
        raise ValueError('Acontecimiento no elegible: ' + eid)
    fuentes = {f['id']: f for f in base['fuentes'] if aprobado(f) and f['tipo'] != 'TESTIMONIO'}
    hechos = [a for a in base['afirmaciones'] if a['acontecimientoId'] == eid and a['tipo'] == 'HECHO' and aprobado(a)]
    evidencias = [e for e in base['evidencias'] if aprobado(e) and e['fuenteId'] in fuentes and e['localizador'].strip()]
    respaldados = {e['afirmacionId'] for e in evidencias if e['papel'] == 'RESPALDA'}
    hechos = [a for a in hechos if a['id'] in respaldados]
    if not hechos:
        raise ValueError('Acontecimiento sin respaldo: ' + eid)
    ids = {a['id'] for a in hechos}
    evidencias = [e for e in evidencias if e['afirmacionId'] in ids]
    fuentes_usadas = {e['fuenteId'] for e in evidencias}
    conceptos = {c['id']: c for c in base['conceptos'] if aprobado(c) and c['fuenteId'] in fuentes}
    vinculos = [v for v in base['vinculosConceptos'] if v['acontecimientoId'] == eid and aprobado(v)
                and v['afirmacionId'] in ids and v['conceptoId'] in conceptos and v['explicacion'].strip()]
    conceptos_usados = {v['conceptoId'] for v in vinculos}
    fuentes_usadas.update(conceptos[c]['fuenteId'] for c in conceptos_usados)
    return {'acontecimientos': [limpiar(evento)], 'fuentes': [limpiar(fuentes[i]) for i in sorted(fuentes_usadas)],
            'afirmaciones': [limpiar(a) for a in hechos], 'evidencias': [limpiar(e) for e in evidencias],
            'conceptos': [limpiar(conceptos[i]) for i in sorted(conceptos_usados)],
            'vinculosConceptos': [limpiar(v) for v in vinculos],
            'alias': [copy.deepcopy(a) for a in base['alias'] if a['destino'] == eid]}


def digest(c):
    return hashlib.sha256(canonico(c)).hexdigest()


def generar(base, acta):
    if set(acta) != {'versionEsquema', 'revisionContenido', 'autorizaciones'} or type(acta['versionEsquema']) is not int or acta['versionEsquema'] != 1 or type(acta['revisionContenido']) is not int or acta['revisionContenido'] < 1 or not isinstance(acta['autorizaciones'], list):
        raise ValueError('Acta pública inválida')
    salida = {'versionEsquema': 1, 'revisionContenido': acta['revisionContenido'], **{k: [] for k in FAMILIAS}}
    vistos = set()
    por_fuente = {}
    por_concepto = {}
    for a in acta['autorizaciones']:
        if set(a) != {'acontecimientoId', 'sha256', 'actaRevision'} or not isinstance(a['actaRevision'], str) or not a['actaRevision'].strip():
            raise ValueError('Falta acta de revisión humana')
        eid = a['acontecimientoId']
        if eid in vistos:
            raise ValueError('Autorización duplicada')
        vistos.add(eid)
        c = candidato(base, eid)
        if digest(c) != a['sha256']:
            raise ValueError('La autorización no corresponde al contenido exacto: ' + eid)
        for k in ('acontecimientos', 'afirmaciones', 'evidencias', 'alias', 'vinculosConceptos'):
            salida[k].extend(c[k])
        for f in c['fuentes']:
            por_fuente[f['id']] = f
        for x in c['conceptos']:
            por_concepto[x['id']] = x
    salida['fuentes'] = [por_fuente[i] for i in sorted(por_fuente)]
    salida['conceptos'] = [por_concepto[i] for i in sorted(por_concepto)]
    return salida


def main():
    p = argparse.ArgumentParser()
    p.add_argument('--candidato', help='Muestra el contenido exacto para revisión, no lo autoriza')
    p.add_argument('--verificar', action='store_true')
    args = p.parse_args()
    base = cargar_17_13()
    if args.candidato:
        c = candidato(base, args.candidato)
        print(json.dumps({'sha256': digest(c), 'contenido': c}, ensure_ascii=False, indent=2))
        return
    salida = canonico(generar(base, json.loads(AUTORIZACIONES.read_text(encoding='utf-8')))) + b'\n'
    if len(salida) > 2 * 1024 * 1024:
        raise ValueError('Catálogo excede 2 MiB')
    if args.verificar:
        if ASSET.read_bytes() != salida:
            raise ValueError('Asset no coincide con las autorizaciones')
    else:
        if ASSET.exists():
            previo = json.loads(ASSET.read_bytes())
            nuevo = json.loads(salida)
            if previo != nuevo and nuevo['revisionContenido'] <= previo['revisionContenido']:
                raise ValueError('Incrementar revisión pública antes de reemplazar contenido')
        ASSET.parent.mkdir(parents=True, exist_ok=True)
        temporal = ASSET.with_suffix('.tmp')
        temporal.write_bytes(salida)
        temporal.replace(ASSET)
    print('Catálogo público:', len(json.loads(salida)['acontecimientos']), 'acontecimientos; revisión', json.loads(salida)['revisionContenido'])

if __name__ == '__main__':
    main()
