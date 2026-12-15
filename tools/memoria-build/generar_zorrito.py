#!/usr/bin/env python3
"""Fuente editable y exportador del Zorrito Cañero editorial (GPL-3.0-or-later).
Requiere CairoSVG y Pillow para los WebP; no son dependencias Android.
"""
from pathlib import Path
import hashlib, io, json
import xml.etree.ElementTree as ET
import cairosvg
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / 'content/memoria/fox'
RES = ROOT / 'feature/historia/src/main/res/drawable'
A = 'http://schemas.android.com/apk/res/android'
ET.register_namespace('android', A)
C = dict(linea='#343239', gris='#98918D', lomo='#777479', sombra='#625E63', luz='#B6ADA6', crema='#F5EFE5', crema_sombra='#D9CDC0', oscuro='#454149', pardo='#A68E82', verde='#1F644C', verde_luz='#49815D', verde_sombra='#174B3B', tinta='#302D34', ambar='#D6AC72', papel='#F3E5C8', violeta='#5840C6')

def p(d, fill='gris', stroke='linea', w=3.4):
    return (d, C.get(fill,fill), C.get(stroke,stroke), w)

def tail():
    return [p('M166 294 C137 328 72 335 42 307 C5 272 35 223 72 209 C96 200 122 198 139 183 C135 213 151 238 170 251 C185 262 181 283 166 294 Z','lomo'),
      p('M43 302 C19 277 39 238 71 224 C86 218 98 216 112 207 L107 229 L126 227 L113 249 L134 245 C127 266 131 287 145 306 C110 324 68 323 43 302 Z','crema','none'),
      p('M45 302 C68 316 109 315 134 300 C143 297 149 291 154 284 C145 307 119 321 88 321 C67 321 54 314 45 302 Z','crema_sombra','none'),
      p('M141 221 C145 238 161 249 169 260 L159 272 L147 263 L150 282 L137 270 C133 254 134 237 141 221 Z','sombra','none'),
      p('M128 229 L140 241 L127 247 Z','luz','none')]

def head(expr='neutral'):
    h=[p('M151 102 C133 86 119 47 123 24 C146 25 177 43 191 64 L225 60 C242 39 269 25 292 26 C294 53 284 85 275 98 L289 118 C300 122 310 121 319 117 C331 121 323 142 310 151 C295 164 277 166 264 169 L261 187 C233 207 188 196 166 179 L136 179 L148 165 L130 163 L150 144 C142 129 142 114 151 102 Z','gris'),
       p('M151 90 C138 68 131 47 132 35 C152 43 171 55 180 69 Z','oscuro','none'),
       p('M153 82 L139 46 C156 53 167 62 171 70 L160 67 L163 79 Z','pardo','none'),
       p('M238 66 C253 49 272 40 282 36 C281 57 274 76 265 88 Z','oscuro','none'),
       p('M249 65 L274 46 L264 73 L261 66 L257 79 Z','pardo','none'),
       p('M150 111 C162 84 181 73 210 70 C238 67 254 82 267 98 C241 89 225 92 211 100 L199 92 L185 104 L172 100 L161 120 Z','luz','none'),
       p('M149 147 C165 141 177 120 197 112 C219 105 233 112 246 122 C261 118 280 119 294 125 L318 121 C318 139 299 151 278 157 L264 164 L261 183 C236 202 198 191 175 174 L148 172 L160 160 L143 160 Z','crema','none'),
       p('M168 174 C190 186 222 192 248 183 L261 174 L260 184 C236 199 195 191 175 177 Z','crema_sombra','none'),
       p('M152 122 L165 115 L161 131 L171 125 L163 141 Z','sombra','none'),
       p('M203 77 L213 85 L206 91 L195 85 Z','sombra','none'),
       p('M238 80 L251 88 L240 94 L231 87 Z','gris','none'),
       p('M300 121 C306 116 318 114 324 120 C329 127 320 133 313 131 C305 130 300 126 300 121 Z','tinta','none'),
       p('M308 121 Q313 118 318 121','none','luz',2)]
    eyes={
      'neutral':('M208 114 Q220 103 232 113','M262 108 Q270 105 277 110','M277 145 Q292 151 305 141'),
      'curioso':('M207 115 Q218 100 232 108 Q232 119 221 120 Q211 120 207 115 Z','M263 109 Q270 101 277 109','M280 146 Q292 150 302 142'),
      'concentrado':('M205 109 L231 115 Q222 122 211 118','M260 110 L277 106','M278 146 Q292 145 303 143'),
      'satisfecho':('M207 115 Q220 99 234 114','M263 111 Q270 101 278 109','M276 143 Q291 158 306 139'),
      'amable':('M208 113 Q219 108 229 114 Q220 122 208 113 Z','M263 112 Q270 107 278 111','M279 145 Q292 150 304 142')}
    e1,e2,m=eyes[expr]
    h.extend([p(e1,'oscuro' if expr in ('curioso','amable') else 'none','tinta',3.6),p(e2,'none','tinta',3),p(m,'none','tinta',2.5)])
    if expr in ('curioso','amable'): h.append(p('M218 109 Q222 105 225 109 Q222 113 218 109 Z','crema','none'))
    h.extend([p('M189 131 L195 129 M197 137 L201 136','none','pardo',2),p('M279 134 L284 132','none','pardo',1.8)])
    return h

def scarf():
    return [p('M166 181 C151 173 142 177 140 187 L151 197 L139 211 L162 210 L174 200 Z','verde_sombra'),p('M162 183 C187 198 234 205 262 182 L270 203 C250 221 226 239 216 245 C195 234 174 211 162 199 Z','verde'),p('M171 189 C199 201 233 207 261 189 L263 196 C233 219 201 214 178 201 Z','verde_luz','none'),p('M182 209 Q205 225 216 236 Q244 217 256 207','none','verde_sombra',2)]

def body(pose):
    if pose=='explorer':
      b=[p('M170 173 C153 189 151 219 163 241 L153 300 L142 318 Q153 330 175 324 L189 272 L217 268 L235 319 Q253 329 269 320 L246 257 C268 229 264 195 248 178 Z','gris'),p('M172 203 C170 230 185 253 207 261 C225 250 243 230 249 202 L240 179 Z','crema','none'),p('M145 313 Q161 308 178 314 L175 324 Q155 331 142 318 Z','oscuro'),p('M235 313 Q251 307 266 314 L269 320 Q253 329 235 319 Z','oscuro')]
    else:
      b=[p('M171 170 C149 192 153 230 138 256 C119 286 126 316 157 324 L247 325 C276 318 284 295 273 269 L252 214 C252 195 250 182 241 174 Z','gris'),p('M162 211 C155 238 163 265 185 290 L213 312 L244 303 C259 272 252 232 241 202 L225 183 Z','crema','none'),p('M145 259 C157 242 172 253 181 270 C188 285 183 300 175 310 L191 323 L151 321 C128 310 127 280 145 259 Z','lomo','none'),p('M138 308 C145 298 160 296 171 303 L181 315 C171 328 145 329 137 320 Z','oscuro'),p('M230 311 C240 299 258 300 268 311 L269 320 C258 327 240 327 230 321 Z','oscuro')]
    b += [p('M166 233 L176 226 L179 244 L190 238 L185 255 Z','luz','none'),p('M251 244 L259 258 L251 270 L246 259 Z','sombra','none')]
    return b

def arms(pose):
    if pose=='neutral': return [p('M182 237 C188 257 187 282 192 306 L205 317 Q211 327 192 327 L174 325 Q165 317 174 307 L169 258','gris'),p('M175 310 Q186 305 199 312 L205 317 Q211 327 192 327 L174 325 Q168 320 175 310 Z','oscuro'),p('M235 244 Q237 274 222 308 L230 320 Q222 330 207 325 L200 319 Q202 310 208 304 L218 258','gris'),p('M207 309 Q220 306 228 316 L230 320 Q222 330 207 325 L200 319 Z','oscuro')]
    if pose=='explorer': return [p('M166 198 Q151 221 161 239 L182 259 Q192 263 197 252 L177 229 L183 211','gris'),p('M179 248 Q190 245 197 252 Q195 265 182 259 Z','oscuro'),p('M245 202 Q259 221 278 213 L300 191 Q310 190 311 201 Q298 224 275 233 Q252 239 235 220','gris'),p('M292 198 Q301 185 309 192 Q315 198 305 211 L296 207 Z','oscuro')]
    if pose=='reading': return [p('M172 217 Q153 243 172 261 L195 275 L209 261 L187 238','gris'),p('M243 218 Q265 239 248 259 L229 277 L216 263 L235 240','gris'),p('M154 243 L203 251 L215 261 L225 252 L278 242 L263 293 L215 305 L170 293 Z','verde_sombra'),p('M157 238 Q185 235 215 255 Q246 234 275 238 L261 287 Q236 286 215 300 Q194 286 171 287 Z','papel'),p('M215 255 L215 300','none','pardo',2),p('M171 249 L198 258 M175 259 L201 269 M230 258 L260 249 M230 268 L256 260','none','pardo',2),p('M160 263 Q171 257 181 266 L183 276 Q172 282 165 276 Z','oscuro'),p('M263 263 Q251 257 244 267 L242 276 Q254 282 259 276 Z','oscuro')]
    if pose=='thinking': return [p('M177 222 C161 244 165 268 185 272 C204 275 215 251 229 219 L239 198 Q244 188 234 185 Q221 185 217 198 L198 236 L192 222','gris'),p('M217 199 Q217 186 229 184 Q241 181 243 192 L236 205 Z','oscuro'),p('M243 240 Q247 279 231 302 L218 319 Q202 326 199 315 L217 290 L220 250','gris'),p('M204 307 Q220 303 224 313 L218 319 Q205 327 199 315 Z','oscuro')]
    if pose=='magnifier': return [p('M175 221 Q157 253 180 269 L215 278 Q225 270 217 260 L190 247 L193 225','gris'),p('M243 223 Q254 241 268 232 L284 210 Q294 205 299 216 L282 244 Q259 265 236 247','gris'),p('M277 223 L287 205 L297 211 L286 231 Z','oscuro'),p('M292 215 L308 177 L316 181 L301 221 Z','pardo'),p('M312 127 C334 128 347 145 344 164 C341 185 323 197 304 192 C286 188 277 170 282 151 C285 137 297 128 312 127 Z','verde_sombra'),p('M312 135 C328 135 339 149 336 164 C333 179 320 187 306 184 C292 181 286 168 290 154 C293 142 301 136 312 135 Z','#D5E6DF'),p('M297 153 Q303 141 315 143','none','crema',3)]
    return [p('M174 222 Q156 243 147 221 L134 191 Q128 184 121 191 L121 211 Q127 250 154 258 Q174 258 187 239','gris'),p('M121 211 Q118 197 121 190 Q129 182 136 191 L140 205 Z','oscuro'),p('M244 222 Q263 237 277 214 L290 188 Q298 181 305 191 L301 213 Q288 252 261 257 Q242 255 234 239','gris'),p('M287 204 L290 188 Q298 181 305 191 L301 207 Z','oscuro')]

POSES={'neutral':'neutral','explorer':'curioso','reading':'concentrado','thinking':'concentrado','magnifier':'curioso','celebration':'satisfecho'}
BUSTS=['neutral','curioso','concentrado','satisfecho','amable']

def full(name): return tail()+body(name)+head(POSES[name])+scarf()+arms(name)
def bust(name):
    return [p('M170 169 C151 186 141 213 141 232 Q211 253 278 232 C275 208 265 184 247 173 Z','gris'),p('M179 183 L200 240 L236 242 L252 182 Z','crema','none')]+head(name)+scarf()

def svg(paths, view):
    x,y,w,h=view
    lines=[f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{x} {y} {w} {h}" width="{w}" height="{h}">', '<!-- SPDX-License-Identifier: GPL-3.0-or-later -->']
    for d,f,s,sw in paths: lines.append(f'<path d="{d}" fill="{f}" stroke="{s}" stroke-width="{sw}" stroke-linejoin="round" stroke-linecap="round"/>')
    return '\n'.join(lines+['</svg>',''])

def vector(paths, view):
    x,y,w,h=view
    def attrs(**kw): return {f'{{{A}}}{k}':str(v) for k,v in kw.items()}
    e=ET.Element('vector',attrs(width=f'{w}dp',height=f'{h}dp',viewportWidth=w,viewportHeight=h))
    g=ET.SubElement(e,'group',attrs(translateX=-x,translateY=-y))
    for d,f,s,sw in paths:
      a=attrs(pathData=d,fillColor='#00000000' if f=='none' else f)
      if s!='none': a.update(attrs(strokeColor=s,strokeWidth=sw,strokeLineCap='round',strokeLineJoin='round'))
      ET.SubElement(g,'path',a)
    ET.indent(e); return '<?xml version="1.0" encoding="utf-8"?>\n'+ET.tostring(e,encoding='unicode')+'\n'

def webp(svg_text, w,h):
    im=Image.open(io.BytesIO(cairosvg.svg2png(bytestring=svg_text.encode(),output_width=w,output_height=h))).convert('RGBA')
    out=io.BytesIO(); im.save(out,format='WEBP',lossless=True,method=6,exact=True); return out.getvalue()

def main():
    (ART/'editorial').mkdir(parents=True,exist_ok=True); (ART/'master').mkdir(exist_ok=True); RES.mkdir(parents=True,exist_ok=True)
    entries=[]; sheet=[]
    all_items=[('pose',n,full(n),(0,0,360,360)) for n in POSES]+[('bust',n,bust(n),(104,4,244,264)) for n in BUSTS]
    for i,(kind,name,paths,view) in enumerate(all_items):
      stem='fox_editorial_'+('bust_' if kind=='bust' else '')+name
      source=ART/'editorial'/f'{stem}.svg'; raster=source.with_suffix('.webp'); android=RES/f'memoria_{stem}.xml'
      s=svg(paths,view); source.write_text(s); android.write_text(vector(paths,view)); w,h=view[2]*2,view[3]*2; raster.write_bytes(webp(s,w,h))
      files=[source,raster,android]
      entries.append(dict(id=stem,kind=kind,pose=name,viewBox=list(view),rasterSize=[w,h],license='GPL-3.0-or-later',files={str(f.relative_to(ROOT)):hashlib.sha256(f.read_bytes()).hexdigest() for f in files}))
      col=i%3; row=i//3; px=col*380+10; py=row*392+22
      inner='\n'.join(s.splitlines()[2:-1]); x,y,vw,vh=view
      sheet.append(f'<svg x="{px}" y="{py}" width="360" height="344" viewBox="{x} {y} {vw} {vh}">{inner}</svg><text x="{px+180}" y="{py+365}" text-anchor="middle" font-size="17" fill="#343239">{kind} · {name}</text>')
    silhouette=svg([(d,'#343239' if f!='none' else 'none','#343239' if st!='none' else 'none',sw) for d,f,st,sw in full('neutral')],(0,0,360,360))
    (ART/'master/silhouette.svg').write_text(silhouette)
    sheet.append('<svg x="770" y="1198" width="360" height="344" viewBox="0 0 360 360">'+'\n'.join(silhouette.splitlines()[2:-1])+'</svg><text x="950" y="1563" text-anchor="middle" font-size="17" fill="#343239">silueta</text>')
    ss='<svg xmlns="http://www.w3.org/2000/svg" width="1140" height="1616" viewBox="0 0 1140 1616"><rect width="1140" height="1616" fill="#F7F6F2"/><text x="20" y="23" font-size="20" font-weight="bold" fill="#343239">Zorrito Cañero · modelo editorial</text>'+''.join(sheet)+'</svg>'
    (ART/'master/model_sheet.svg').write_text(ss)
    (ART/'master/palette.json').write_text(json.dumps(C,ensure_ascii=False,indent=2)+'\n')
    (ART/'master/manifest.json').write_text(json.dumps(dict(version=1,assets=entries),ensure_ascii=False,indent=2)+'\n')

if __name__=='__main__': main()
