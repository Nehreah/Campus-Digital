#!/usr/bin/env python3
"""Vista cartográfica reproducible del asset real; no captura ni emula Android."""
import argparse
import json
import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT=Path(__file__).resolve().parents[2]
ASSETS=ROOT/'app/src/main/assets/mapa-campus'

def render(mapa, salida):
    W,H=1000,1380
    im=Image.new('RGB',(W,H),'#ffffff')
    fondo=Image.new('RGB',(W,1160),'#e5e7eb')
    lienzo=Image.new('RGB',fondo.size,'#f5f3ed')
    dr=ImageDraw.Draw(lienzo)
    o,s,e,n=[x/mapa['escala'] for x in mapa['bbox']]
    kx=111195*math.cos(math.radians((s+n)/2)); ky=111195
    escala=min((W-80)/((e-o)*kx),(fondo.height-60)/((n-s)*ky))
    dx=(W-(e-o)*kx*escala)/2; dy=(fondo.height-(n-s)*ky*escala)/2
    def proyectar(p,esc):
        return [(dx+(x/esc-o)*kx*escala,dy+(n-y/esc)*ky*escala) for x,y in zip(p[::2],p[1::2])]
    for f in mapa['elementos']:
        pts=proyectar(f['p'],mapa['escala']); capa=f['capa']
        if capa=='campus_areas': dr.polygon(pts,fill='#dce9cf')
        elif capa=='campus_agua': dr.polygon(pts,fill='#9acddd',outline='#6ca8ba')
        elif capa=='campus_vias':
            estilo=f.get('estilo','vehicular')
            if estilo=='sendero':
                dr.line(pts,fill='#c4c6b9',width=3); dr.line(pts,fill='#fffdf4',width=2)
            elif estilo=='escaleras': dr.line(pts,fill='#9b8c72',width=2)
            else:
                dr.line(pts,fill='#bcbab0',width=6); dr.line(pts,fill='#ffffff',width=4)
        elif capa=='campus_edificios': dr.polygon(pts,fill='#c2b5d7',outline='#8574a0')
    ring=mapa['perimetro_osm']; limite=proyectar(ring['p'],ring['escala'])
    mask=Image.new('L',fondo.size,0);ImageDraw.Draw(mask).polygon(limite,fill=255)
    fondo.paste(lienzo,(0,0),mask)
    ImageDraw.Draw(fondo).line(limite,fill='#52735a',width=2)
    im.paste(fondo,(0,110))
    d=ImageDraw.Draw(im)
    def fuente(tam,bold=False):
        try: return ImageFont.truetype('DejaVuSans-Bold.ttf' if bold else 'DejaVuSans.ttf',tam)
        except OSError: return ImageFont.load_default()
    d.text((30,22),'Campus · Meléndez',font=fuente(38,True),fill='#29243b')
    d.text((30,72),'Cartografía vectorial local · vista de datos reales',font=fuente(21),fill='#475569')
    d.text((24,128),'N ↑',font=fuente(24,True),fill='#475569')
    base=1240; largo=100*escala
    d.line((30,base,30+largo,base),fill='#475569',width=4)
    d.text((30,base-29),'100 m',font=fuente(20),fill='#475569')
    d.text((30,1290),'© OpenStreetMap contributors · ODbL 1.0',font=fuente(22),fill='#475569')
    d.text((30,1328),'Vista de datos, no captura de Android. Sin GPS ni rutas simuladas.',font=fuente(17),fill='#475569')
    salida.parent.mkdir(parents=True,exist_ok=True); im.save(salida,optimize=True)

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--mapa',type=Path,default=ASSETS/'campus.vector.json')
    p.add_argument('--salida',type=Path,default=ROOT/'docs/campus/vista_melendez.png')
    a=p.parse_args(); render(json.loads(a.mapa.read_bytes()),a.salida)

if __name__=='__main__': main()
