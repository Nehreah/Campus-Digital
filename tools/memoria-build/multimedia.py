#!/usr/bin/env python3
"""Build offline, deterministic staging bundle; never writes to Android assets."""
import argparse
import hashlib
import io
import json
import re
import zipfile
from pathlib import Path, PurePosixPath
from html.parser import HTMLParser
from urllib.parse import urlsplit
from PIL import Image, ImageOps, features, __version__ as pillow_version
from marco_manuscrito import cargar_17_13

ROOT = Path(__file__).resolve().parents[2]
BASE = 'content/memoria/'
ATLAS = BASE + 'borradores/atlas_historico.html'
REGISTRO = BASE + 'multimedia/registro.json'
LIMITS = {'originalBytes': 20*1024**2, 'originalPixels': 32_000_000,
          'miniaturaPx': 480, 'lecturaPx': 1440, 'miniaturaBytes': 200*1024,
          'lecturaBytes': 600*1024, 'totalBytes': 8_000_000, 'spritesBytes': 1_000_000,
          'maxFotos': 100}
LICENSES = {'CC0-1.0', 'CC-BY-4.0', 'CC-BY-SA-4.0', 'PDM-1.0', 'GPL-3.0-or-later'}

def require(ok, msg):
    if not ok: raise ValueError(msg)

def sha(data): return hashlib.sha256(data).hexdigest()
def json_bytes(obj): return (json.dumps(obj, ensure_ascii=False, sort_keys=True, indent=2)+'\n').encode()
def local(root, rel):
    p = PurePosixPath(rel)
    require(not p.is_absolute() and '\\' not in rel and '..' not in p.parts and p.as_posix()==rel, 'Ruta inválida')
    f = (root / rel).resolve()
    require(f.is_relative_to(root.resolve()) and f.is_file(), 'Archivo ausente o fuera del proyecto: '+rel)
    return f

def checked(root, rel, digest, limit=LIMITS['originalBytes']):
    f=local(root,rel)
    require(f.stat().st_size <= limit, 'Archivo excede límite: '+rel)
    data=f.read_bytes()
    require(sha(data)==digest, 'Hash incorrecto: '+rel)
    return data

def https(s):
    p=urlsplit(s)
    return p.scheme=='https' and bool(p.hostname) and not p.username and not p.password

class AtlasImages(HTMLParser):
    def __init__(self): super().__init__(); self.items={}
    def handle_starttag(self, tag, attrs):
        if tag != 'img': return
        a=dict(attrs); src=a.get('src',''); alt=a.get('alt','')
        require(bool(src and alt.strip()), 'Imagen del atlas sin origen o descripción')
        key=sha(src.encode())
        item=self.items.setdefault(key, {'origenSha256':key, 'url':src if https(src) else None, 'alternativoOriginal':alt, 'apariciones':0})
        require(item['alternativoOriginal']==alt, 'Descripciones incompatibles de origen repetido')
        item['apariciones']+=1

def inventory(root):
    p=AtlasImages(); p.feed(local(root,ATLAS).read_text(encoding='utf-8')); return p.items

def image(data):
    with Image.open(io.BytesIO(data)) as im:
        require(im.format in {'JPEG','PNG','WEBP'} and getattr(im,'n_frames',1)==1, 'Formato o animación no admitida')
        require(im.width*im.height <= LIMITS['originalPixels'], 'Demasiados píxeles')
        im.load(); return ImageOps.exif_transpose(im).copy()

def variants(data):
    im=image(data)
    # Conserva proporción, orientación y píxeles; no recorta, recolorea ni amplía.
    # ICC no se elimina silenciosamente: exigir conversión editorial a sRGB antes.
    require(not im.info.get('icc_profile'), 'Perfil ICC: convertir a sRGB y documentar antes de importar')
    im=im.convert('RGBA' if 'A' in im.getbands() or 'transparency' in im.info else 'RGB')
    out={}
    for key, edge, cap in [('miniatura',LIMITS['miniaturaPx'],LIMITS['miniaturaBytes']),('lectura',LIMITS['lecturaPx'],LIMITS['lecturaBytes'])]:
        scaled=im.copy(); scaled.thumbnail((edge,edge),Image.Resampling.LANCZOS)
        for quality in (88,82,76,70):
            buf=io.BytesIO(); scaled.save(buf,'WEBP',quality=quality,method=6,exact=True)
            if len(buf.getvalue())<=cap: break
        else: raise ValueError('No cabe en presupuesto sin reducir calidad por debajo de 70')
        out[key]=(buf.getvalue(),scaled.size,quality)
    return out

def build(root, registry, catalog):
    require(registry['version']==1, 'Versión de registro desconocida')
    inv=inventory(root); refs={x['id'] for x in catalog['acontecimientos']}; sources={x['id'] for x in catalog['fuentes']}
    photos=registry['candidatos']; require(len(photos)<=LIMITS['maxFotos'], 'Demasiadas imágenes')
    require(len({p['id'] for p in photos})==len(photos), 'Identificador repetido')
    require(len({p['origenSha256'] for p in photos})==len(photos) and {p['origenSha256'] for p in photos}==set(inv), 'Inventario del atlas incompleto o duplicado')
    files={}; entries=[]; withheld=[]; seen=set()
    def add(path,data):
        require(path not in files, 'Ruta repetida'); files[path]=data
        return {'ruta':path,'sha256':sha(data),'bytes':len(data)}
    for p in sorted(photos,key=lambda p:p['id']):
        require(re.fullmatch(r'[a-z][a-z0-9_]{2,79}',p['id']), 'ID inválido')
        origin=inv[p['origenSha256']]
        require(p['url']==origin['url'] and p['apariciones']==origin['apariciones'], 'Origen o apariciones alterados')
        require(isinstance(p['acontecimientos'],list) and len(set(p['acontecimientos']))==len(p['acontecimientos']) and set(p['acontecimientos'])<=refs, 'Referencia de acontecimiento rota')
        require(set(p.get('fuentes',[]))<=sources, 'Referencia documental rota')
        require(all(isinstance(p.get(k),str) and p[k].strip() for k in ('alternativo','credito','nota')), 'Faltan descripción, créditos o revisión')
        require(p['estado'] in {'RETENIDO','APROBADO'}, 'Estado inválido')
        if p['estado']=='RETENIDO':
            withheld.append({'id':p['id'],'nota':p['nota'],'apariciones':p['apariciones']}); continue
        require(p['licencia'] in LICENSES and p['derechos']=='VERIFICADOS' and p.get('revisionHumana') is True and p.get('distribucionInternacional') is True, 'Derechos no acreditados')
        require(p.get('fuentes') and p['acontecimientos'] and https(p.get('evidenciaDerechos','')), 'Falta respaldo documental o vínculo')
        require(p['original'].startswith(BASE+'multimedia/originales/'), 'Original fuera del depósito editorial')
        data=checked(root,p['original'],p['sha256']); require(sha(data) not in seen,'Original duplicado'); seen.add(sha(data))
        # También detecta imágenes idénticas aunque cambien metadatos o formato.
        decoded=image(data).convert('RGBA'); pixels=sha(str(decoded.size).encode()+decoded.tobytes())
        require(pixels not in seen,'Píxeles duplicados'); seen.add(pixels)
        exports=[]
        for kind,(payload,size,q) in variants(data).items():
            exports.append({**add(f"fotos/{p['id']}_{kind}.webp",payload),'tipo':kind,'ancho':size[0],'alto':size[1],'calidad':q})
        entries.append({k:p[k] for k in ('id','alternativo','credito','licencia','acontecimientos','fuentes','evidenciaDerechos')} | {'tipo':'foto','variantes':exports})
    # Existing original assets: staging only, never public historical evidence.
    editorial=json.loads(local(root,BASE+'fox/master/manifest.json').read_text()); pixel=json.loads(local(root,BASE+'fox/pixel/manifest.json').read_text())
    require(editorial['version']==pixel['version']==1 and len(editorial['assets'])==11 and len(pixel['clips'])==4,'Manifiestos de personaje incompatibles')
    descriptions=registry['zorrito']; require(set(descriptions)=={x['id'] for x in editorial['assets']}|{'fox_pixel_'+k for k in pixel['clips']},'Descripciones de personaje incompletas')
    for a in sorted(editorial['assets'],key=lambda x:x['id']):
        require(a['license']=='GPL-3.0-or-later','Licencia de personaje inválida')
        for path,digest in a['files'].items(): checked(root,path,digest)
        path=next(p for p in a['files'] if p.endswith('.xml')); payload=checked(root,path,a['files'][path]); require(path.startswith('feature/historia/src/main/res/drawable/'),'Vector fuera de recursos')
        require(isinstance(descriptions[a['id']],str) and descriptions[a['id']].strip(),'Descripción vacía')
        entries.append({'id':a['id'],'tipo':'vector','licencia':a['license'],'credito':'Ilustración original del proyecto CampusDigital','alternativo':descriptions[a['id']], 'estado':'APROBACION_ARTISTICA_PENDIENTE','archivo':add('zorrito/vector/'+Path(path).name,payload)})
    sprite_bytes=0
    for name,clip in sorted(pixel['clips'].items()):
        require(pixel['license']=='GPL-3.0-or-later' and pixel['cell']==[48,48],'Sprites incompatibles')
        for frame in clip['frames']: checked(root,frame['path'],frame['sha256'])
        path=clip['sheet']['path']; payload=checked(root,path,clip['sheet']['sha256']); require(path.startswith('feature/historia/src/main/res/drawable-nodpi/'),'Hoja fuera de recursos')
        im=image(payload); require(payload.startswith(b'\x89PNG\r\n\x1a\n') and im.size==(48*len(clip['frames']),48),'Dimensiones de sprites inesperadas')
        require(len(clip['durationsMs'])==len(clip['frames']) and all(type(t)==int and t>0 for t in clip['durationsMs']) and 0<=clip['stableFrame']<len(clip['frames']),'Animación inválida')
        sprite_bytes+=len(payload); id='fox_pixel_'+name; require(isinstance(descriptions[id],str) and descriptions[id].strip(),'Descripción vacía')
        entries.append({'id':id,'tipo':'sprite','licencia':pixel['license'],'credito':'Ilustración original del proyecto CampusDigital','alternativo':descriptions[id],'estado':'APROBACION_ARTISTICA_PENDIENTE','archivo':add('zorrito/sprites/'+Path(path).name,payload),'celda':pixel['cell'],'pivote':pixel['pivot'],'duracionesMs':clip['durationsMs'],'loop':clip['loop'],'frameEstable':clip['stableFrame']})
    total=sum(map(len,files.values())); require(total<=LIMITS['totalBytes'] and sprite_bytes<=LIMITS['spritesBytes'],'Presupuesto global excedido')
    manifest={'versionEsquema':1,'versionPaquete':1,'publicable':False,'encoder':{'pillow':pillow_version,'libwebp':features.version('webp')},'limites':LIMITS,'bytesRecursos':total,'bytesSprites':sprite_bytes,'recursos':entries,'retenidos':withheld,'atlasSha256':sha(local(root,ATLAS).read_bytes())}
    files['manifest.json']=json_bytes(manifest)
    # ZIP deterministic within identical toolchain, no implicit timestamps or source files.
    out=io.BytesIO()
    with zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as z:
        for name,data in sorted(files.items()):
            info=zipfile.ZipInfo(name,date_time=(1980,1,1,0,0,0)); info.compress_type=zipfile.ZIP_DEFLATED; info.external_attr=0o100644<<16; z.writestr(info,data,compresslevel=9)
    return manifest,out.getvalue()

def main():
    p=argparse.ArgumentParser(description=__doc__); p.add_argument('--salida',type=Path,help='ZIP de revisión (fuera de src/main)'); p.add_argument('--verificar',action='store_true'); args=p.parse_args()
    manifest,data=build(ROOT,json.loads(local(ROOT,REGISTRO).read_text()),cargar_17_13())
    if args.verificar: require(local(ROOT,BASE+'multimedia/manifiesto_revision.json').read_bytes()==json_bytes(manifest),'Manifiesto desactualizado o encoder distinto')
    if args.salida:
        require(not args.salida.resolve().is_relative_to(ROOT) and args.salida.suffix=='.zip','Salida debe ser ZIP fuera del proyecto'); args.salida.write_bytes(data)
    print(json_bytes(manifest).decode(),end='')
if __name__=='__main__': main()
