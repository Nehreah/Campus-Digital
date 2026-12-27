#!/usr/bin/env python3
"""Fuente editable y exportador del Zorrito Cañero editorial v2 (GPL-3.0-or-later).
CairoSVG es opcional (solo requerido para regenerar los archivos WebP y manifest completo).
"""
from pathlib import Path
import hashlib, io, json
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / 'content/memoria/fox'
RES = ROOT / 'feature/historia/src/main/res/drawable'
A = 'http://schemas.android.com/apk/res/android'
ET.register_namespace('android', A)

C = dict(
    linea='#2E221D',
    pelaje='#D47A46',
    pelaje_luz='#E99F6D',
    pelaje_sombra='#B05B2E',
    cola_sombra='#9C4E26',
    crema='#FFF8EE',
    crema_sombra='#EFE0CC',
    oscuro='#42322C',
    oreja_int='#E89E8A',
    rubor='#F2A490',
    boca_int='#B84A4A',
    verde='#1F6E52',
    verde_luz='#329470',
    verde_sombra='#144D39',
    tinta='#2A1E1A',
    ambar='#E5B454',
    papel='#FAF0DC',
    lente='#D9F0E6',
)

def p(d, fill='pelaje', stroke='linea', w=3.2):
    return (d, C.get(fill, fill), C.get(stroke, stroke), w)

def oval_d(cx, cy, rx, ry):
    k = 0.55228475
    kx, ky = rx * k, ry * k
    return (
        f'M{cx - rx:.1f} {cy:.1f} '
        f'C{cx - rx:.1f} {cy - ky:.1f} {cx - kx:.1f} {cy - ry:.1f} {cx:.1f} {cy - ry:.1f} '
        f'C{cx + kx:.1f} {cy - ry:.1f} {cx + rx:.1f} {cy - ky:.1f} {cx + rx:.1f} {cy:.1f} '
        f'C{cx + rx:.1f} {cy + ky:.1f} {cx + kx:.1f} {cy + ry:.1f} {cx:.1f} {cy + ry:.1f} '
        f'C{cx - kx:.1f} {cy + ry:.1f} {cx - rx:.1f} {cy + ky:.1f} {cx - rx:.1f} {cy:.1f} Z'
    )

def sparkle_d(cx, cy, r, ri=None):
    if ri is None:
        ri = r * 0.32
    return (
        f'M{cx:.1f} {cy - r:.1f} '
        f'Q{cx + ri:.1f} {cy - ri:.1f} {cx + r:.1f} {cy:.1f} '
        f'Q{cx + ri:.1f} {cy + ri:.1f} {cx:.1f} {cy + r:.1f} '
        f'Q{cx - ri:.1f} {cy + ri:.1f} {cx - r:.1f} {cy:.1f} '
        f'Q{cx - ri:.1f} {cy - ri:.1f} {cx:.1f} {cy - r:.1f} Z'
    )

def tail():
    return [
        # Cola esponjosa curvada hacia la izquierda y arriba
        p(
            'M154 276 C126 318 68 328 42 292 C18 258 32 198 68 176 '
            'C84 166 102 169 102 184 C102 197 93 206 96 222 '
            'C100 245 128 242 152 246 Z',
            'pelaje',
        ),
        # Sombra inferior de la cola
        p(
            'M150 264 C132 298 86 318 52 298 C74 322 128 318 154 276 Z',
            'cola_sombra', 'none',
        ),
        # Punta crema suave y ondulada
        p(
            'M36 226 C38 198 54 180 68 176 C84 166 102 169 102 184 '
            'C102 197 93 206 96 222 C97 228 100 233 104 237 '
            'L90 234 L82 246 L68 236 L58 246 L48 232 Z',
            'crema', 'none',
        ),
        # Volver a trazar contorno limpio de la cola sobre la punta crema
        p(
            'M154 276 C126 318 68 328 42 292 C18 258 32 198 68 176 '
            'C84 166 102 169 102 184 C102 197 93 206 96 222 '
            'C100 245 128 242 152 246 Z',
            'none', 'linea', 3.2,
        ),
    ]

def body(pose):
    b = [
        # Cuerpo sentado redondeado
        p(
            'M150 186 C132 206 124 244 128 282 C131 308 148 320 190 320 '
            'C232 320 249 308 252 282 C256 244 248 206 230 186 Z',
            'pelaje',
        ),
        # Sombra lateral suave en la base
        p(
            'M132 260 C130 296 146 316 190 318 C166 316 150 298 148 266 Z',
            'pelaje_sombra', 'none',
        ),
        # Pecho / barriguita crema redondeada
        p(
            'M154 202 C142 232 146 276 164 300 C176 312 204 312 216 300 '
            'C234 276 238 232 226 202 Z',
            'crema', 'none',
        ),
        # Pequeña sombra bajo la bufanda sobre el pecho
        p('M154 204 Q190 226 226 204 L228 214 Q190 236 152 214 Z', 'crema_sombra', 'none'),
        # Patitas inferiores oscuras bien asentadas
        p('M140 308 C142 296 158 292 170 298 C176 301 178 310 176 318 C164 324 144 322 140 308 Z', 'oscuro'),
        p('M240 308 C238 296 222 292 210 298 C204 301 202 310 204 318 C216 324 236 322 240 308 Z', 'oscuro'),
        # Detalles de deditos
        p('M152 308 L153 317 M162 306 L163 316', 'none', 'linea', 2.0),
        p('M228 308 L227 317 M218 306 L217 316', 'none', 'linea', 2.0),
    ]
    return b

def head(expr='neutral'):
    h = [
        # Oreja izquierda (atrás, relleno oscuro estilo zorro cañero + pelaje)
        p('M124 114 C112 88 106 54 114 30 C138 36 160 56 172 78 Z', 'oscuro'),
        p('M130 104 C122 84 118 60 123 43 C140 49 154 64 162 80 Z', 'pelaje', 'none'),
        p('M134 98 C128 82 126 65 130 53 C141 59 150 70 156 82 Z', 'oreja_int', 'none'),
        # Oreja derecha
        p('M256 114 C268 88 274 54 266 30 C242 36 220 56 208 78 Z', 'oscuro'),
        p('M250 104 C258 84 262 60 257 43 C240 49 226 64 218 80 Z', 'pelaje', 'none'),
        p('M246 98 C252 82 254 65 250 53 C239 59 230 70 224 82 Z', 'oreja_int', 'none'),

        # Contorno principal de la cabeza redondeada con mechones suaves en ambas mejillas
        p(
            'M190 68 C222 68 248 84 260 110 '
            'L274 120 L264 134 L276 146 L256 154 '
            'C244 176 220 188 190 188 '
            'C160 188 136 176 124 154 '
            'L104 146 L116 134 L106 120 L120 110 '
            'C132 84 158 68 190 68 Z',
            'pelaje',
        ),
        # Luz cálida suave en la coronilla
        p('M152 86 C168 74 212 74 228 86 C210 82 170 82 152 86 Z', 'pelaje_luz', 'none'),

        # Máscara facial crema clásica de zorro (enmarca ambos ojos y mejillas de forma simétrica)
        p(
            'M190 118 C178 106 144 106 126 128 '
            'L114 134 L124 146 L108 146 '
            'C124 174 154 186 190 186 '
            'C226 186 256 174 272 146 '
            'L256 146 L266 134 L254 128 '
            'C236 106 202 106 190 118 Z',
            'crema', 'none',
        ),
        # Sombra sutil bajo las mejillas
        p('M130 166 C150 180 170 185 190 185 C210 185 230 180 250 166 C234 176 212 182 190 182 C168 182 146 176 130 166 Z', 'crema_sombra', 'none'),

        # Mechoncito suave en la frente
        p('M182 76 L190 66 L198 76 L190 73 Z', 'pelaje_luz', 'none'),

        # Re-contorno exterior limpio de la cabeza (por encima de la máscara crema)
        p(
            'M190 68 C222 68 248 84 260 110 '
            'L274 120 L264 134 L276 146 L256 154 '
            'C244 176 220 188 190 188 '
            'C160 188 136 176 124 154 '
            'L104 146 L116 134 L106 120 L120 110 '
            'C132 84 158 68 190 68 Z',
            'none', 'linea', 3.2,
        ),

        # Rubor cálido en ambas mejillas
        p(oval_d(134, 145, 11, 6.5), 'rubor', 'none'),
        p(oval_d(246, 145, 11, 6.5), 'rubor', 'none'),
    ]

    # Ojos simétricos, grandes y expresivos
    if expr == 'neutral':
        h += [
            p(oval_d(156, 126, 9.5, 11.5), 'tinta', 'none'),
            p(oval_d(224, 126, 9.5, 11.5), 'tinta', 'none'),
            p(oval_d(153, 122, 3.6, 4.0), 'crema', 'none'),
            p(oval_d(221, 122, 3.6, 4.0), 'crema', 'none'),
            p(oval_d(160, 130, 1.8, 1.8), 'crema', 'none'),
            p(oval_d(228, 130, 1.8, 1.8), 'crema', 'none'),
            p('M146 108 Q156 103 166 107', 'none', 'tinta', 2.8),
            p('M214 107 Q224 103 234 108', 'none', 'tinta', 2.8),
        ]
    elif expr == 'curioso':
        h += [
            p(oval_d(156, 125, 10.5, 12.5), 'tinta', 'none'),
            p(oval_d(224, 125, 10.5, 12.5), 'tinta', 'none'),
            p(oval_d(153, 120, 4.0, 4.4), 'crema', 'none'),
            p(oval_d(221, 120, 4.0, 4.4), 'crema', 'none'),
            p(oval_d(160, 130, 2.0, 2.0), 'crema', 'none'),
            p(oval_d(228, 130, 2.0, 2.0), 'crema', 'none'),
            # Ceja izquierda neutra, derecha ligeramente elevada (curioso!)
            p('M145 107 Q156 102 167 107', 'none', 'tinta', 2.8),
            p('M213 102 Q224 94 235 101', 'none', 'tinta', 2.8),
        ]
    elif expr == 'concentrado':
        h += [
            p(oval_d(156, 128, 9.5, 10.5), 'tinta', 'none'),
            p(oval_d(224, 128, 9.5, 10.5), 'tinta', 'none'),
            p(oval_d(153, 124, 3.3, 3.5), 'crema', 'none'),
            p(oval_d(221, 124, 3.3, 3.5), 'crema', 'none'),
            p(oval_d(160, 131, 1.6, 1.6), 'crema', 'none'),
            p(oval_d(228, 131, 1.6, 1.6), 'crema', 'none'),
            # Cejas enfocadas suaves (curioso-atento, no enojado)
            p('M146 109 Q156 106 167 110', 'none', 'tinta', 2.8),
            p('M213 110 Q224 106 234 109', 'none', 'tinta', 2.8),
        ]
    elif expr == 'satisfecho':
        h += [
            # Ojos alegres en arco ^ ^
            p('M144 130 Q156 114 168 130', 'none', 'tinta', 4.2),
            p('M212 130 Q224 114 236 130', 'none', 'tinta', 4.2),
            p('M146 106 Q156 100 166 104', 'none', 'tinta', 2.6),
            p('M214 104 Q224 100 234 106', 'none', 'tinta', 2.6),
        ]
    elif expr == 'amable':
        h += [
            p('M145 129 Q156 118 167 129', 'none', 'tinta', 3.8),
            p('M213 129 Q224 118 235 129', 'none', 'tinta', 3.8),
            p('M146 107 Q156 103 166 107', 'none', 'tinta', 2.5),
            p('M214 107 Q224 103 234 107', 'none', 'tinta', 2.5),
        ]

    # Nariz tierna centrada (corazón/triángulo redondeado)
    h += [
        p(
            'M180 142 C180 137 200 137 200 142 '
            'C200 147 194 152 190 152 C186 152 180 147 180 142 Z',
            'tinta', 'none',
        ),
        p(oval_d(187, 141, 3.2, 1.8), 'crema', 'none'),
    ]

    # Boca clásica de zorrito centrada bajo la nariz
    if expr == 'satisfecho':
        h += [
            p('M177 156 Q190 176 203 156 Z', 'boca_int', 'tinta', 2.4),
            p('M190 152 L190 157 M173 154 Q181 161 190 155 Q199 161 207 154', 'none', 'tinta', 2.6),
        ]
    elif expr == 'concentrado':
        h += [
            p('M190 152 L190 157 M180 158 Q190 162 200 158', 'none', 'tinta', 2.5),
        ]
    elif expr == 'curioso':
        h += [
            p('M190 152 L190 157 M176 156 Q183 162 190 157 Q197 162 204 156', 'none', 'tinta', 2.5),
        ]
    else:
        h += [
            p('M190 152 L190 157 M175 156 Q183 164 190 157 Q197 164 205 156', 'none', 'tinta', 2.6),
        ]

    # Bigotitos mínimos suaves (simétricos)
    h += [
        p('M118 140 L107 137 M117 148 L106 150', 'none', 'linea', 1.8),
        p('M262 140 L273 137 M263 148 L274 150', 'none', 'linea', 1.8),
    ]
    return h

def scarf():
    return [
        # Puntas de la bufanda saliendo hacia la izquierda
        p('M146 192 L114 208 L124 220 L110 232 L138 228 L154 206 Z', 'verde_sombra'),
        # Cuello de la bufanda Univalle
        p(
            'M138 176 C158 194 222 194 242 176 L248 194 '
            'C226 218 154 218 132 194 Z',
            'verde',
        ),
        # Pico frontal de pañoleta
        p('M162 202 L190 234 L218 202 Z', 'verde'),
        # Brillo superior verde esmeralda
        p('M144 182 C164 198 216 198 236 182 L238 189 C216 205 164 205 142 189 Z', 'verde_luz', 'none'),
        # Nudo lateral
        p(oval_d(144, 198, 10, 9), 'verde_sombra'),
        # Línea de doblez
        p('M170 207 Q190 222 210 207', 'none', 'verde_sombra', 2.0),
    ]

def arms(pose):
    if pose == 'neutral':
        return [
            p('M152 224 C144 246 146 270 156 286 Q164 294 174 284 C166 268 164 248 168 228 Z', 'pelaje'),
            p(oval_d(165, 286, 10, 9), 'oscuro'),
            p('M228 224 C236 246 234 270 224 286 Q216 294 206 284 C214 268 216 248 212 228 Z', 'pelaje'),
            p(oval_d(215, 286, 10, 9), 'oscuro'),
        ]
    if pose == 'explorer':
        return [
            # Brazo izquierdo descansando junto al cuerpo
            p('M152 224 C138 242 138 264 148 276 Q158 282 164 272 C158 258 160 242 166 228 Z', 'pelaje'),
            p(oval_d(156, 274, 10, 9), 'oscuro'),
            # Brazo derecho levantado saludando alegremente
            p('M232 216 C256 222 276 206 286 180 Q292 168 302 174 Q310 180 302 194 C288 222 262 242 232 236 Z', 'pelaje'),
            p(oval_d(296, 180, 11, 12), 'oscuro'),
            # Destello de saludo
            p('M312 160 L322 152 M318 174 L330 172', 'none', 'ambar', 3.0),
        ]
    if pose == 'reading':
        return [
            # Brazos sosteniendo el libro
            p('M150 222 C136 242 140 264 156 274 L168 258 C158 250 158 238 166 226 Z', 'pelaje'),
            p('M230 222 C244 242 240 264 224 274 L212 258 C222 250 222 238 214 226 Z', 'pelaje'),
            # Cubierta del libro
            p('M136 242 L190 256 L244 242 L236 296 L190 308 L144 296 Z', 'verde_sombra'),
            # Páginas abiertas
            p('M140 237 Q166 232 190 250 Q214 232 240 237 L232 288 Q210 286 190 299 Q170 286 148 288 Z', 'papel'),
            p('M190 250 L190 299', 'none', 'pelaje_sombra', 2.0),
            p('M154 250 L178 257 M156 261 L179 268 M158 272 L179 278', 'none', 'pelaje_sombra', 1.8),
            p('M226 250 L202 257 M224 261 L201 268 M222 272 L201 278', 'none', 'pelaje_sombra', 1.8),
            # Patitas sujetando los bordes
            p(oval_d(146, 268, 10, 9), 'oscuro'),
            p(oval_d(234, 268, 10, 9), 'oscuro'),
        ]
    if pose == 'thinking':
        return [
            # Brazo izquierdo descansando
            p('M152 224 C140 244 142 268 154 282 Q164 288 170 278 C162 264 162 246 168 228 Z', 'pelaje'),
            p(oval_d(162, 280, 10, 9), 'oscuro'),
            # Brazo derecho pensativo apoyado en la barbilla
            p('M230 226 C248 238 258 220 246 196 Q240 184 228 188 C220 192 216 202 224 212 C228 218 224 224 218 228 Z', 'pelaje'),
            p(oval_d(226, 189, 10.5, 9.5), 'oscuro'),
            # Burbujitas de idea flotando arriba a la derecha
            p(oval_d(284, 92, 6, 6), 'crema', 'ambar', 2.4),
            p(oval_d(300, 74, 9.5, 9.5), 'crema', 'ambar', 2.6),
            p(sparkle_d(318, 52, 11), 'ambar', 'none'),
        ]
    if pose == 'magnifier':
        return [
            # Brazo izquierdo descansando
            p('M152 224 C140 244 142 268 154 282 Q164 288 170 278 C162 264 162 246 168 228 Z', 'pelaje'),
            p(oval_d(162, 280, 10, 9), 'oscuro'),
            # Brazo derecho sosteniendo la lupa
            p('M232 222 C254 232 272 224 282 206 L270 194 C260 206 246 212 232 206 Z', 'pelaje'),
            # Mango de la lupa
            p('M276 206 L290 180 L298 184 L284 210 Z', 'pelaje_sombra'),
            p(oval_d(276, 206, 10, 10), 'oscuro'),
            # Aro y lente de la lupa
            p(oval_d(306, 152, 29, 29), 'verde'),
            p(oval_d(306, 152, 22, 22), 'lente', 'verde_sombra', 2.4),
            p('M292 146 Q296 135 308 136', 'none', 'crema', 3.4),
        ]
    # celebration
    return [
        # Ambos brazos arriba celebrando
        p('M148 214 C122 216 106 196 102 170 Q100 158 112 158 Q122 160 124 174 C128 192 140 200 154 198 Z', 'pelaje'),
        p(oval_d(112, 166, 11, 11), 'oscuro'),
        p('M232 214 C258 216 274 196 278 170 Q280 158 268 158 Q258 160 256 174 C252 192 240 200 226 198 Z', 'pelaje'),
        p(oval_d(268, 166, 11, 11), 'oscuro'),
        # Destellos dorados de celebración
        p(sparkle_d(72, 104, 13), 'ambar', 'none'),
        p(sparkle_d(306, 100, 14), 'ambar', 'none'),
        p(sparkle_d(88, 62, 8), 'rubor', 'none'),
        p(sparkle_d(292, 58, 9), 'verde_luz', 'none'),
    ]

POSES = {
    'neutral': 'neutral',
    'explorer': 'curioso',
    'reading': 'concentrado',
    'thinking': 'concentrado',
    'magnifier': 'curioso',
    'celebration': 'satisfecho',
}
BUSTS = ['neutral', 'curioso', 'concentrado', 'satisfecho', 'amable']

def full(name):
    return tail() + body(name) + head(POSES[name]) + scarf() + arms(name)

def bust(name):
    return [
        p('M136 184 C126 202 122 222 124 238 Q190 254 256 238 C258 222 254 202 244 184 Z', 'pelaje'),
        p('M156 192 L166 242 Q190 248 214 242 L224 192 Z', 'crema', 'none'),
    ] + head(name) + scarf()

def svg(paths, view):
    x, y, w, h = view
    lines = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{x} {y} {w} {h}" width="{w}" height="{h}">',
        '<!-- SPDX-License-Identifier: GPL-3.0-or-later -->',
    ]
    for d, f, s, sw in paths:
        lines.append(f'<path d="{d}" fill="{f}" stroke="{s}" stroke-width="{sw}" stroke-linejoin="round" stroke-linecap="round"/>')
    return '\n'.join(lines + ['</svg>', ''])

def vector(paths, view):
    x, y, w, h = view
    def attrs(**kw): return {f'{{{A}}}{k}': str(v) for k, v in kw.items()}
    e = ET.Element('vector', attrs(width=f'{w}dp', height=f'{h}dp', viewportWidth=w, viewportHeight=h))
    g = ET.SubElement(e, 'group', attrs(translateX=-x, translateY=-y))
    for d, f, s, sw in paths:
        a = attrs(pathData=d, fillColor='#00000000' if f == 'none' else f)
        if s != 'none':
            a.update(attrs(strokeColor=s, strokeWidth=sw, strokeLineCap='round', strokeLineJoin='round'))
        ET.SubElement(g, 'path', a)
    ET.indent(e)
    return '<?xml version="1.0" encoding="utf-8"?>\n' + ET.tostring(e, encoding='unicode') + '\n'

def webp(svg_text, w, h):
    import cairosvg
    from PIL import Image
    im = Image.open(io.BytesIO(cairosvg.svg2png(bytestring=svg_text.encode(), output_width=w, output_height=h))).convert('RGBA')
    out = io.BytesIO()
    im.save(out, format='WEBP', lossless=True, method=6, exact=True)
    return out.getvalue()

def main():
    (ART / 'editorial').mkdir(parents=True, exist_ok=True)
    (ART / 'master').mkdir(exist_ok=True)
    RES.mkdir(parents=True, exist_ok=True)
    has_cairo = True
    try:
        import cairosvg  # noqa: F401
        from PIL import Image  # noqa: F401
    except ImportError:
        has_cairo = False

    entries = []
    sheet = []
    all_items = [('pose', n, full(n), (0, 0, 360, 360)) for n in POSES] + [
        ('bust', n, bust(n), (76, 12, 228, 244)) for n in BUSTS
    ]
    for i, (kind, name, paths, view) in enumerate(all_items):
        stem = 'fox_editorial_' + ('bust_' if kind == 'bust' else '') + name
        source = ART / 'editorial' / f'{stem}.svg'
        raster = source.with_suffix('.webp')
        android = RES / f'memoria_{stem}.xml'
        s = svg(paths, view)
        source.write_text(s)
        android.write_text(vector(paths, view))
        w, h = view[2] * 2, view[3] * 2
        if has_cairo:
            raster.write_bytes(webp(s, w, h))
        files = [source, raster, android]
        entries.append(dict(
            id=stem, kind=kind, pose=name, viewBox=list(view), rasterSize=[w, h],
            license='GPL-3.0-or-later',
            files={str(f.relative_to(ROOT)): hashlib.sha256(f.read_bytes()).hexdigest() for f in files},
        ))
        col = i % 3
        row = i // 3
        px = col * 380 + 10
        py = row * 392 + 22
        inner = '\n'.join(s.splitlines()[2:-1])
        x, y, vw, vh = view
        sheet.append(
            f'<svg x="{px}" y="{py}" width="360" height="344" viewBox="{x} {y} {vw} {vh}">{inner}</svg>'
            f'<text x="{px + 180}" y="{py + 365}" text-anchor="middle" font-size="17" fill="#2E221D">{kind} · {name}</text>'
        )
    silhouette = svg(
        [(d, '#2E221D' if f != 'none' else 'none', '#2E221D' if st != 'none' else 'none', sw) for d, f, st, sw in full('neutral')],
        (0, 0, 360, 360),
    )
    (ART / 'master/silhouette.svg').write_text(silhouette)
    sheet.append(
        '<svg x="770" y="1198" width="360" height="344" viewBox="0 0 360 360">'
        + '\n'.join(silhouette.splitlines()[2:-1])
        + '</svg><text x="950" y="1563" text-anchor="middle" font-size="17" fill="#2E221D">silueta</text>'
    )
    ss = (
        '<svg xmlns="http://www.w3.org/2000/svg" width="1140" height="1616" viewBox="0 0 1140 1616">'
        '<rect width="1140" height="1616" fill="#F7F6F2"/>'
        '<text x="20" y="23" font-size="20" font-weight="bold" fill="#2E221D">Zorrito Cañero · modelo editorial v2</text>'
        + ''.join(sheet) + '</svg>'
    )
    (ART / 'master/model_sheet.svg').write_text(ss)
    (ART / 'master/palette.json').write_text(json.dumps(C, ensure_ascii=False, indent=2) + '\n')
    if has_cairo:
        (ART / 'master/manifest.json').write_text(json.dumps(dict(version=1, assets=entries), ensure_ascii=False, indent=2) + '\n')

if __name__ == '__main__':
    main()
