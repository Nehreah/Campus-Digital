#!/usr/bin/env python3
"""Capa teórica editorial; no habilita publicación ni contiene entrevistas."""
import copy
import hashlib
import json
from revision_editorial import EDITORIAL, bytes_canonicos, cargar_17_12


def exigir(cond, mensaje):
    if not cond:
        raise ValueError(mensaje)


def combinar_marco(base, marco):
    exigir(base['revisionContenido'] == 7 and hashlib.sha256(bytes_canonicos(base)).hexdigest() == marco['sha256Base'], 'Base editorial distinta')
    exigir(marco['version'] == 1 and marco['microfase'] == '17.13' and marco['publicable'] is False and marco['estado'] == 'PENDIENTE', 'Capa no autorizada')
    politica = marco['politicaTestimonios']
    exigir(politica['autorizacionPublicacionApp'] is False and politica['estado'] == 'RETENIDO' and politica['testimonios'] == [], 'No se autorizan testimonios')
    exigir(marco['metodologia']['muestra'] == 4 and bool(marco['metodologia']['discrepancia']), 'Límites del estudio ausentes')
    conceptos = {x['id']:x for x in marco['conceptos']}
    esperados = {'concepto_marco_'+k for k in 'eimpzn'}
    exigir(set(conceptos) == esperados and len(marco['conceptos']) == 6, 'Conceptos incompletos')
    dimensiones = {x['conceptoId']:x for x in marco['dimensiones']}
    exigir(set(dimensiones) == esperados and len(marco['dimensiones']) == 6, 'Dimensiones incompletas')
    for k in 'eimpzn':
        d = dimensiones['concepto_marco_'+k]
        rol = 'EJE_TRANSVERSAL' if k == 'n' else 'DIMENSION_EMERGENTE' if k == 'z' else 'DIMENSION_INICIAL'
        exigir(d['rol'] == rol and d['codigo'] == (None if k == 'n' else k.upper()) and bool(d['localizador']) and bool(d['atribucionProvisional']), 'Rol o trazabilidad incorrectos')
    fuente = marco['fuente']
    exigir(fuente['id'] == 'fuente_manuscrito_marco' and fuente['id'] not in {f['id'] for f in base['fuentes']}, 'Fuente duplicada')
    for x in [fuente, *marco['conceptos'], *marco['vinculosConceptos']]:
        exigir(x['revision']['estado'] == 'PENDIENTE' and x['revision']['numero'] == 8, 'Aprobación no autorizada')
    exigir(all(x['fuenteId'] == fuente['id'] and x['definicion'].strip() for x in conceptos.values()), 'Definición o fuente ausente')
    eventos = {x['id'] for x in base['acontecimientos']}
    afirmaciones = {x['id']:x for x in base['afirmaciones']}
    vinculos = {}
    for x in marco['vinculosConceptos']:
        par = x['conceptoId'], x['acontecimientoId']
        a = afirmaciones.get(x['afirmacionId'], {})
        exigir(par not in vinculos and par[0] in conceptos and par[1] in eventos and a.get('acontecimientoId') == par[1] and a.get('tipo') == 'INTERPRETACION' and a.get('revision',{}).get('estado') == 'RETENIDO' and x['explicacion'].strip(), 'Vínculo inválido')
        vinculos[par] = x['explicacion']
    exigir(len(vinculos) == 18, 'Vínculos incompletos')
    vistos = set()
    for ruta in marco['rutas']:
        c = ruta['conceptoId']
        exigir(c in conceptos and c not in vistos and ruta['estado'] == 'PENDIENTE' and ruta['actividad'].strip() and ruta['criterio'].strip(), 'Ruta inválida')
        vistos.add(c)
        pasos = {(c,p['acontecimientoId']):p['pregunta'] for p in ruta['pasos']}
        exigir(len(pasos) == len(ruta['pasos']) == 3 and pasos == {k:v for k,v in vinculos.items() if k[0] == c}, 'Ruta y vínculos no coinciden')
        exigir(all(x == 'lectura_financiacion_ley30.json' and (EDITORIAL/x).is_file() for x in ruta['lecturasComplementarias']), 'Lectura complementaria ausente')
    exigir(vistos == esperados, 'Faltan rutas')
    resultados = marco['resultadosEstudio']
    exigir(len(resultados) == 5 and {x['conceptoId'] for x in resultados} == esperados-{'concepto_marco_n'}, 'Resultados incompletos')
    exigir(all(x['tipo'] == 'RESULTADO_ESTUDIO' and x['estado'] == 'RETENIDO' and x['localizador'].strip() and x['limite'].strip() and x['texto'].strip() for x in resultados), 'Resultado confundido con hecho')
    ampliacion = marco['ampliacionProblematicas']
    exigir(ampliacion['conceptoId'] == 'concepto_marco_z' and ampliacion['estado'] == 'RETENIDO' and ampliacion['publicable'] is False, 'Ampliación no autorizada')
    ejes = ampliacion['ejes']
    tipos = {'z_fragmentacion': 'SINTESIS_MANUSCRITO', 'z_caudillismo': 'HIPOTESIS_AMPLIACION', 'z_relevo': 'HIPOTESIS_AMPLIACION', 'z_despotismo': 'HIPOTESIS_AMPLIACION'}
    exigir(len(ejes) == len(tipos) and {x['id']: x['tipo'] for x in ejes} == tipos, 'Ejes incompletos o hipótesis confundida con hallazgo')
    exigir(all(x['estado'] == 'RETENIDO' and all(isinstance(x[k], str) and x[k].strip() for k in ('titulo', 'localizador', 'texto', 'riesgo', 'contraste', 'pregunta')) for x in ejes), 'Eje sin revisión o trazabilidad')
    exigir(all(ampliacion[k].strip() for k in ('alcance', 'actividad', 'criterio')), 'Ampliación sin límites o reflexión')
    reconocimiento = next(x for x in ejes if x['id'] == 'z_caudillismo').get('reconocimiento', {})
    exigir(reconocimiento.get('tipo') == 'HIPOTESIS_AMPLIACION' and reconocimiento.get('estado') == 'RETENIDO' and reconocimiento.get('publicable') is False, 'Reconocimiento personal: hipótesis no publicable')
    exigir(all(isinstance(reconocimiento.get(k), str) and reconocimiento[k].strip() for k in ('titulo','origen','mecanismo','patronObservable','consecuencias')), 'Reconocimiento sin trazabilidad o patrón observable')
    for k, minimo in [('criteriosContraste', 4), ('preguntas', 3)]:
        items = reconocimiento.get(k)
        exigir(isinstance(items, list) and len(items) >= minimo and all(isinstance(x,str) and x.strip() for x in items), 'Reconocimiento sin contraste o reflexión')
    c = copy.deepcopy(base)
    exigir(not c['conceptos'] and not c['vinculosConceptos'], 'Conflicto de conceptos existentes')
    c['fuentes'].append(copy.deepcopy(fuente))
    c['conceptos'] = copy.deepcopy(marco['conceptos'])
    c['vinculosConceptos'] = copy.deepcopy(marco['vinculosConceptos'])
    c['revisionContenido'] = 8
    return c


def cargar_17_13():
    return combinar_marco(cargar_17_12(), json.loads((EDITORIAL/'marco_manuscrito_17_13.json').read_text(encoding='utf-8')))


if __name__ == '__main__':
    c = cargar_17_13()
    print(f"Marco editorial válido: {len(c['conceptos'])} conceptos, {len(c['vinculosConceptos'])} vínculos. No publicable.")
