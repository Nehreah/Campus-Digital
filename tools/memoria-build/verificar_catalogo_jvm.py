#!/usr/bin/env python3
"""Prueba del catálogo 17.06 con el validador Kotlin real; no es un deserializador de producción."""
import base64
import json
from pathlib import Path
import subprocess
import tempfile
import argparse

ROOT = Path(__file__).resolve().parents[2]
def s(v):
    return 'null' if v is None else 'texto("'+base64.b64encode(v.encode()).decode()+'")'
def n(v):
    if v is not None and type(v) is not int: raise ValueError('Número inválido')
    return 'null' if v is None else str(v)
def booleano(v):
    if type(v) is not bool: raise ValueError('Booleano inválido')
    return str(v).lower()
def i(v): return 'IdMemoria('+s(v)+')'
def rev(r): return f"RevisionMemoria({n(r['numero'])},EstadoEditorial.valueOf({s(r['estado'])}),{s(r['nota'])})"
def parcial(p): return 'null' if p is None else f"FechaParcial({n(p['anio'])},{n(p['mes'])},{n(p['dia'])})"
def fecha(f): return f"FechaHistorica({s(f['etiqueta'])},{parcial(f['inicio'])},{parcial(f['fin'])},{booleano(f['aproximada'])})"
def lista(items): return 'listOf('+',\n'.join(items)+')'

def fuente_kotlin(c):
    for k in ('medios','lugares','vinculosLugares','relaciones'):
        if c[k]: raise ValueError('Familia no soportada por la prueba 17.06: '+k)
    eventos=lista(f"AcontecimientoMemoria({i(e['id'])},{fecha(e['fecha'])},TerritorioMemoria.valueOf({s(e['territorio'])}),{s(e['titulo'])},{s(e['pais'])},{rev(e['revision'])})" for e in c['acontecimientos'])
    fuentes=lista(f"FuenteMemoria({i(f['id'])},{s(f['titulo'])},{lista(s(x) for x in f['autores'])},TipoFuente.valueOf({s(f['tipo'])}),{s(f['referenciaApa'])},{n(f['anio'])},{s(f['publicacion'])},{s(f['doi'])},{s(f['urlOriginal'])},{s(f['notaAcceso'])},{rev(f['revision'])})" for f in c['fuentes'])
    afirmaciones=lista(f"AfirmacionMemoria({i(a['id'])},{i(a['acontecimientoId'])},TipoAfirmacion.valueOf({s(a['tipo'])}),{s(a['texto'])},{rev(a['revision'])})" for a in c['afirmaciones'])
    evidencias=lista(f"EvidenciaMemoria({i(e['afirmacionId'])},{i(e['fuenteId'])},PapelEvidencia.valueOf({s(e['papel'])}),{s(e['localizador'])},{s(e['nota'])},{rev(e['revision'])})" for e in c['evidencias'])
    conceptos=lista(f"ConceptoMemoria({i(x['id'])},{s(x['titulo'])},{s(x['definicion'])},{i(x['fuenteId'])},{rev(x['revision'])})" for x in c['conceptos'])
    vinculos=lista(f"VinculoConceptoMemoria({i(x['acontecimientoId'])},{i(x['conceptoId'])},{i(x['afirmacionId'])},{s(x['explicacion'])},{rev(x['revision'])})" for x in c['vinculosConceptos'])
    alias=lista(f"AliasAcontecimiento({s(a['original'])},{i(a['destino'])})" for a in c['alias'])
    return f'''import com.campusdigital.core.model.memoria.*
import com.campusdigital.core.domain.memoria.*
import java.util.Base64
fun texto(s: String) = String(Base64.getDecoder().decode(s), Charsets.UTF_8)
fun main() {{
    val c = CatalogoMemoria(versionEsquema={n(c['versionEsquema'])},revisionContenido={n(c['revisionContenido'])},
      acontecimientos={eventos},fuentes={fuentes},afirmaciones={afirmaciones},evidencias={evidencias},conceptos={conceptos},vinculosConceptos={vinculos},alias={alias})
    val errores = ValidadorCatalogoMemoria.validar(c)
    check(errores.isEmpty()) {{ errores.toString() }}
    check(c.alias.all {{ c.resolverAcontecimiento(it.original)==it.destino }})
    val publicacion=ValidadorCatalogoMemoria.validar(c,paraPublicacion=true)
    val noPublicables = listOf(c.acontecimientos.map {{ it.revision }}, c.fuentes.map {{ it.revision }}, c.afirmaciones.map {{ it.revision }}, c.evidencias.map {{ it.revision }}, c.conceptos.map {{ it.revision }}, c.vinculosConceptos.map {{ it.revision }}).flatten().count {{ it.estado != EstadoEditorial.APROBADO }}
    check(noPublicables > 0 && publicacion.count {{ it.codigo=="no_publicable" }} == noPublicables)
    println("Catálogo válido: ${{c.acontecimientos.size}} acontecimientos; ${{c.alias.size}} alias resueltos; ${{publicacion.size}} incidencias de publicación esperadas.")
}}
'''

def main():
    data=json.loads((ROOT/'content/memoria/editorial/catalogo_borrador.json').read_text(encoding='utf-8'))
    parser=argparse.ArgumentParser(); g=parser.add_mutually_exclusive_group(); g.add_argument('--revision-17-07',action='store_true'); g.add_argument('--revision-17-08',action='store_true'); g.add_argument('--revision-17-09',action='store_true'); g.add_argument('--revision-17-10',action='store_true'); g.add_argument('--revision-17-11',action='store_true'); g.add_argument('--revision-17-12',action='store_true'); g.add_argument('--revision-17-13',action='store_true'); args=parser.parse_args()
    if args.revision_17_07:
        from revision_editorial import cargar
        data=cargar()
    if args.revision_17_08:
        from revision_editorial import cargar_17_08
        data=cargar_17_08()
    if args.revision_17_09:
        from revision_editorial import cargar_17_09
        data=cargar_17_09()
    if args.revision_17_10:
        from revision_editorial import cargar_17_10
        data=cargar_17_10()
    if args.revision_17_11:
        from revision_editorial import cargar_17_11
        data=cargar_17_11()
    if args.revision_17_12:
        from revision_editorial import cargar_17_12
        data=cargar_17_12()
    if args.revision_17_13:
        from marco_manuscrito import cargar_17_13
        data=cargar_17_13()
    sources=[ROOT/'core/model/src/commonMain/kotlin/com/campusdigital/core/model/memoria/CatalogoMemoria.kt',*sorted((ROOT/'core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/memoria').glob('*.kt'))]
    with tempfile.TemporaryDirectory(prefix='memoria-jvm-') as folder:
        source=Path(folder)/'PruebaAtlas.kt'; jar=Path(folder)/'prueba.jar'
        source.write_text(fuente_kotlin(data),encoding='utf-8')
        subprocess.run(['kotlinc',*map(str,sources),str(source),'-include-runtime','-d',str(jar)],check=True)
        subprocess.run(['java','-jar',str(jar)],check=True)

if __name__=='__main__': main()
