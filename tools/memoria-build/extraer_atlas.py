#!/usr/bin/env python3
"""17.06: extrae el atlas de trabajo como datos, nunca ejecuta JavaScript ni accede a la red."""
import argparse
import calendar
from collections import Counter
from hashlib import sha256
from html.parser import HTMLParser
import json
from pathlib import Path
import re
import sys

ATLAS = 'content/memoria/borradores/atlas_historico.html'
EDITORIAL = 'content/memoria/editorial'
MAPA = 'ids_atlas_v1.json'
TERRITORIOS = {'América Latina': 'AMERICA_LATINA', 'Colombia': 'COLOMBIA', 'Cali / Univalle': 'CALI_UNIVALLE'}
CANTIDADES = {'América Latina': 22, 'Colombia': 15, 'Cali / Univalle': 13}
MESES = dict(zip('enero febrero marzo abril mayo junio julio agosto septiembre octubre noviembre diciembre'.split(), range(1, 13)))
REVISION = {'numero': 1, 'estado': 'PENDIENTE', 'nota': 'Importación del atlas; requiere revisión editorial.'}

class Nodo:
    def __init__(self, tag, attrs=()):
        self.tag, self.attrs, self.children = tag, dict(attrs), []
    def walk(self):
        yield self
        for child in self.children:
            if isinstance(child, Nodo):
                yield from child.walk()
    def texto(self):
        return ''.join(c.texto() if isinstance(c, Nodo) else c for c in self.children)
    def limpio(self):
        return ' '.join(self.texto().split())
    def clase(self, name):
        return name in self.attrs.get('class', '').split()

class AtlasHTML(HTMLParser):
    VACIOS = set('area base br col embed hr img input link meta param source track wbr'.split())
    def __init__(self, texto):
        super().__init__(convert_charrefs=True)
        self.root = Nodo('root'); self.stack = [self.root]
        self.feed(texto); self.close()
    def handle_starttag(self, tag, attrs):
        node = Nodo(tag, attrs); self.stack[-1].children.append(node)
        if tag not in self.VACIOS: self.stack.append(node)
    def handle_startendtag(self, tag, attrs):
        self.stack[-1].children.append(Nodo(tag, attrs))
    def handle_endtag(self, tag):
        for i in range(len(self.stack)-1, 0, -1):
            if self.stack[i].tag == tag:
                del self.stack[i:]; return
    def handle_data(self, data):
        self.stack[-1].children.append(data)

def unico(items, desc):
    items = list(items)
    if len(items) != 1: raise ValueError(f'{desc}: se esperaba uno, encontrados {len(items)}')
    return items[0]

def sin_claves_repetidas(pares):
    datos = {}
    for k, v in pares:
        if k in datos: raise ValueError(f'Clave JSON repetida: {k}')
        datos[k] = v
    return datos

def literal(script, name):
    m = unico(re.finditer(r'\b' + re.escape(name) + r'\s*=\s*(?=[\[{])', script), name)
    value, end = json.JSONDecoder(object_pairs_hook=sin_claves_repetidas).raw_decode(script[m.end():])
    if not re.match(r';|,\s*sources\s*=' if name == 'allEvents' else r';', script[m.end()+end:].lstrip()):
        raise ValueError(f'{name}: se esperaba el final de la declaración JSON')
    return value

def fecha(label, year):
    def punto(y, m=None, d=None):
        if not 1 <= y <= 9999 or (m is not None and not 1 <= m <= 12): raise ValueError('Fecha inválida')
        if d is not None and not 1 <= d <= calendar.monthrange(y,m)[1]: raise ValueError('Día inválido')
        return {'anio': y, 'mes': m, 'dia': d}
    start, end, aprox, incidencia = None, None, False, None
    if re.fullmatch(r'\d{4}', label): start = punto(int(label))
    elif m := re.fullmatch(r'(\d{4})[–-](\d{4})(s?)', label):
        start = punto(int(m[1])); y = int(m[2]); aprox = bool(m[3])
        if y < start['anio']: raise ValueError('Intervalo invertido')
        if aprox: incidencia = 'Final expresado por década: no se asigna año de cierre exacto.'
        else: end = punto(y)
    elif m := re.fullmatch(r'(\d{1,2})(?:[–-](\d{1,2}))? de (\w+) de (\d{4})', label):
        y = int(m[4]); month = MESES.get(m[3])
        if month is None: raise ValueError('Mes desconocido')
        start = punto(y,month,int(m[1]))
        if m[2]:
            end = punto(y,month,int(m[2]))
            if end['dia'] < start['dia']: raise ValueError('Intervalo invertido')
    else: incidencia = 'Etiqueta sin patrón reconocido; se conserva sin inventar una fecha.'
    if start and start['anio'] != year: raise ValueError('Año de orden no coincide con etiqueta')
    return {'etiqueta':label, 'inicio':start, 'fin':end, 'aproximada':aprox}, incidencia

def huella_evento(evento):
    # Clave de conciliación, NO ID: cambiar un título exige migrar el mapa explícitamente.
    return sha256(json.dumps([evento[k] for k in ('geo','date','title')], ensure_ascii=False, separators=(',',':')).encode()).hexdigest()

def leer_atlas(texto):
    root = AtlasHTML(texto).root
    nodes = list(root.walk()); script = unico((n.texto() for n in nodes if n.tag == 'script' and re.search(r'\bconst\s+allEvents\s*=', n.texto())), 'script del atlas')
    eventos, sources = literal(script, 'allEvents'), literal(script, 'sources')
    if not isinstance(eventos,list) or not isinstance(sources,dict): raise ValueError('Estructura del atlas inválida')
    if len(eventos) != 50 or Counter(e['geo'] for e in eventos) != CANTIDADES: raise ValueError('Cambió el inventario base de acontecimientos')
    if len(sources) != 45: raise ValueError('Cambió el inventario base de fuentes')
    if len({huella_evento(e) for e in eventos}) != len(eventos): raise ValueError('Identidad histórica ambigua')
    for e in eventos:
        if set(e) != set('year date geo category title fact reading refs page'.split()): raise ValueError('Campos de acontecimiento inesperados')
        if type(e['year']) is not int or not 1 <= e['year'] <= 9999 or type(e['page']) is not int: raise ValueError('Año/página inválidos')
        if any(not isinstance(e[k],str) or not e[k].strip() for k in ('date','geo','category','title','fact','reading')): raise ValueError('Texto vacío')
        if not isinstance(e['refs'],list) or not e['refs'] or len(set(e['refs'])) != len(e['refs']) or not set(e['refs']) <= sources.keys(): raise ValueError('Referencia inexistente o repetida')
        unico((n for n in nodes if n.attrs.get('id') == f"doc-{e['page']}"), 'capítulo asociado')
    fichas = []
    for i in range(1,15):
        ident = f'doc-{i}'
        n = unico((n for n in nodes if n.tag == 'section' and n.attrs.get('id') == ident), ident)
        descendants = list(n.walk())
        def campo(cl): return unico((x for x in descendants if x.clase(cl)), f'{ident}/{cl}').limpio()
        links = unico((x for x in descendants if x.clase('links')), ident+'/links')
        fichas.append({'id':f'lectura_{i:02d}', 'idOriginal':ident, 'titulo':unico((x for x in descendants if x.tag=='h1'),ident+'/titulo').limpio(), 'autoriaOriginal':campo('author'), 'bibliografiaOriginal':campo('bib'), 'nivelFuenteOriginal':campo('sourcelevel'), 'notaVerificacionOriginal':campo('verification'), 'enlaces':[{'etiqueta':x.limpio(),'url':x.attrs['href']} for x in links.walk() if x.tag=='a'], 'revision':REVISION})
    for ident, pair in sources.items():
        if not re.fullmatch(r'[ACV][1-9][0-9]*',ident) or not isinstance(pair,list) or len(pair)!=2 or not all(isinstance(x,str) and x.strip() for x in pair): raise ValueError('Referencia bibliográfica inválida')
        node = unico((n for n in nodes if n.attrs.get('id') == 'source-'+ident), ident)
        p = unico((x for x in node.walk() if x.tag=='p'),ident+'/p')
        a = unico((x for x in p.walk() if x.tag=='a'),ident+'/a')
        citation = ' '.join(''.join(x for x in p.children if isinstance(x,str)).split())
        if [citation,a.attrs.get('href')] != pair: raise ValueError(f'{ident}: difieren bibliografía visible y JSON')
    return eventos, sources, fichas

def generar_mapa(eventos):
    # Solo para la inicialización revisada de esta versión. El CLI jamás lo regenera.
    return {'version':1,'origen':ATLAS,'entradas':[{'huellaIdentidad':huella_evento(e),'id':f'hito_{i:03d}','alias':f'atlas_v1_allEvents_{i:03d}'} for i,e in enumerate(eventos,1)]}

def extraer(texto, mapa):
    eventos,sources,fichas = leer_atlas(texto)
    if mapa.get('version') != 1 or mapa.get('origen') != ATLAS: raise ValueError('Mapa incompatible')
    entradas = mapa['entradas']; lookup = {e['huellaIdentidad']:e for e in entradas}
    if len(entradas) != len(lookup) or set(lookup) != {huella_evento(e) for e in eventos}: raise ValueError('Mapa de identidades no coincide; revisar migración manual')
    for field,pattern in [('id',r'hito_\d{3}'),('alias',r'atlas_v1_allEvents_\d{3}')]:
        if len({e[field] for e in entradas}) != len(entradas) or not all(re.fullmatch(pattern,e[field]) for e in entradas): raise ValueError('ID/alias inválido o duplicado')
    catalogo = {'versionEsquema':1,'revisionContenido':1,'acontecimientos':[],'fuentes':[],'afirmaciones':[],'evidencias':[],'medios':[],'lugares':[],'conceptos':[],'vinculosConceptos':[],'vinculosLugares':[],'relaciones':[],'alias':[]}
    trazas=[]; incidencias=[]; usadas=set()
    for k,(citation,url) in sorted(sources.items()):
        if not re.fullmatch(r'https://[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+(?:[/?#][^\s\\\x00-\x1f\x7f]*)?',url):
            # La URL original sigue en el inventario, pero no pasa al modelo hasta corregirla.
            incidencias.append({'registro':k,'codigo':'url_pendiente','detalle':'URL original fuera del contrato HTTPS.'}); url=None
        catalogo['fuentes'].append({'id':'fuente_'+k.lower(),'titulo':citation,'autores':[],'tipo':'OTRA','referenciaApa':citation,'anio':None,'publicacion':None,'doi':None,'urlOriginal':url,'notaAcceso':'Referencia literal del atlas, no normalizada ni verificada.','revision':REVISION})
    for e in eventos:
        entry=lookup[huella_evento(e)]; ident=entry['id']; f, issue=fecha(e['date'],e['year'])
        catalogo['acontecimientos'].append({'id':ident,'fecha':f,'territorio':TERRITORIOS[e['geo']],'titulo':e['title'],'pais':None,'revision':REVISION})
        catalogo['alias'].append({'original':entry['alias'],'destino':ident})
        for key,tipo in [('fact','HECHO'),('reading','INTERPRETACION')]:
            catalogo['afirmaciones'].append({'id':ident+'_'+key,'acontecimientoId':ident,'tipo':tipo,'texto':e[key],'revision':REVISION})
        # Asociación original, no corroboración ni atribución de la interpretación a las fuentes.
        for ref in e['refs']:
            usadas.add(ref)
            catalogo['evidencias'].append({'afirmacionId':ident+'_fact','fuenteId':'fuente_'+ref.lower(),'papel':'CONTEXTUALIZA','localizador':'','nota':'Referencia listada en el atlas; relación exacta pendiente de cotejo.','revision':REVISION})
        trazas.append({'id':ident,'alias':entry['alias'],'categoriaOriginal':e['category'],'territorioOriginal':e['geo'],'anioOrdenOriginal':e['year'],'capituloOriginal':f"doc-{e['page']}",'referenciasOriginales':e['refs']})
        if issue: incidencias.append({'registro':ident,'codigo':'fecha_parcial','detalle':issue})
    for key in ('acontecimientos','afirmaciones','fuentes'): catalogo[key].sort(key=lambda x:x['id'])
    catalogo['alias'].sort(key=lambda x:x['original']); catalogo['evidencias'].sort(key=lambda x:(x['afirmacionId'],x['fuenteId'])); trazas.sort(key=lambda x:x['id'])
    inventario={'contrato':'atlas-editorial-v1','origen':ATLAS,'sha256Origen':sha256(texto.encode()).hexdigest(),'publicable':False,'conteos':{'acontecimientos':len(eventos),'territorios':CANTIDADES,'fichas':len(fichas),'fuentes':len(sources),'fuentesVinculadas':len(usadas),'afirmaciones':len(catalogo['afirmaciones']),'asociacionesPendientes':len(catalogo['evidencias'])},'trazas':trazas,'fuentesOriginales':[{'idOriginal':k,'id':'fuente_'+k.lower(),'referenciaOriginal':v[0],'urlOriginal':v[1],'enCronologia':k in usadas} for k,v in sorted(sources.items())],'fichas':fichas,'incidencias':incidencias,'notas':['Ningún registro está aprobado.','No se consultaron fuentes externas.','Las referencias no usadas en cronología se conservan.','Las 14 fichas se inventarían, no se importan sus textos completos.','Los alias de posición son nuevos anclajes de migración; los IDs DOM del atlas son dinámicos.']}
    return catalogo,inventario

def json_text(value): return json.dumps(value,ensure_ascii=False,indent=2)+'\n'

def main():
    ap=argparse.ArgumentParser(description=__doc__); ap.add_argument('--raiz',type=Path,default=Path(__file__).resolve().parents[2]); ap.add_argument('--comprobar',action='store_true'); args=ap.parse_args()
    try:
        base=args.raiz/EDITORIAL; texto=(args.raiz/ATLAS).read_bytes().decode('utf-8'); mapa=json.loads((base/MAPA).read_text(encoding='utf-8'),object_pairs_hook=sin_claves_repetidas)
        catalogo,inventario=extraer(texto,mapa)
        for name,data in [('catalogo_borrador.json',catalogo),('inventario_atlas.json',inventario)]:
            path=base/name; contenido=json_text(data).encode()
            if args.comprobar:
                if not path.is_file() or path.read_bytes()!=contenido: raise ValueError(f'{name}: salida desactualizada')
            else:
                tmp=path.with_suffix('.tmp'); tmp.write_bytes(contenido); tmp.replace(path)
        print(json.dumps(inventario['conteos'],ensure_ascii=False)); return 0
    except (ValueError, OSError, KeyError, TypeError, IndexError) as exc:
        print(f'Extracción rechazada: {exc}',file=sys.stderr); return 1

if __name__=='__main__': sys.exit(main())
