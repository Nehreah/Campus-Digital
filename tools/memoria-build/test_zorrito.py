#!/usr/bin/env python3
"""Validación estática del conjunto editorial y paridad de exportaciones."""
import hashlib, io, json, unittest
import xml.etree.ElementTree as ET
from PIL import Image, ImageChops
import cairosvg
import generar_zorrito as g

class ZorritoTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.entries=json.loads((g.ART/'master/manifest.json').read_text())['assets']

    def test_catalogo(self):
        self.assertEqual({e['pose'] for e in self.entries if e['kind']=='pose'},set(g.POSES))
        self.assertEqual({e['pose'] for e in self.entries if e['kind']=='bust'},set(g.BUSTS))
        self.assertEqual(len({e['id'] for e in self.entries}),11)

    def test_integridad_licencias(self):
        for e in self.entries:
            self.assertEqual(e['license'],'GPL-3.0-or-later')
            self.assertEqual(len(e['files']),3)
            for path,digest in e['files'].items():
                self.assertEqual(hashlib.sha256((g.ROOT/path).read_bytes()).hexdigest(),digest)

    def test_alfa_y_margenes(self):
        for e in self.entries:
            with self.subTest(e=e['id']):
                f=g.ROOT/next(p for p in e['files'] if p.endswith('.webp'))
                im=Image.open(f); self.assertEqual(im.mode,'RGBA'); self.assertEqual(im.size,tuple(e['rasterSize']))
                a=im.getchannel('A'); x1,y1,x2,y2=a.getbbox(); w,h=im.size
                self.assertGreaterEqual(min(x1,y1,w-x2,h-y2),12)
                self.assertEqual(a.getextrema(),(0,255)); self.assertGreater((x2-x1)*(y2-y1),w*h*.25)

    def test_webp_fiel_y_distinto(self):
        seen=set()
        for e in self.entries:
            paths=e['files']; src=g.ROOT/next(p for p in paths if p.endswith('.svg')); raster=g.ROOT/next(p for p in paths if p.endswith('.webp'))
            w,h=e['rasterSize']; expected=Image.open(io.BytesIO(cairosvg.svg2png(url=str(src),output_width=w,output_height=h))).convert('RGBA'); actual=Image.open(raster).convert('RGBA')
            self.assertTrue(all(ch.getbbox() is None for ch in ImageChops.difference(expected,actual).split()))
            digest=hashlib.sha256(actual.tobytes()).hexdigest(); self.assertNotIn(digest,seen); seen.add(digest)

    def test_vector_paridad(self):
        ns={'s':'http://www.w3.org/2000/svg','a':g.A}; a=lambda k:f'{{{g.A}}}{k}'
        for e in self.entries:
            paths=e['files']; src=g.ROOT/next(p for p in paths if p.endswith('.svg')); vd=g.ROOT/next(p for p in paths if p.endswith('.xml'))
            s=ET.parse(src).getroot(); v=ET.parse(vd).getroot(); x,y,w,h=e['viewBox']; group=v.find('group')
            self.assertEqual((v.get(a('viewportWidth')),v.get(a('viewportHeight'))),(str(w),str(h)))
            self.assertEqual((group.get(a('translateX')),group.get(a('translateY'))),(str(-x),str(-y)))
            sp=s.findall('s:path',ns); vp=group.findall('path'); self.assertEqual(len(sp),len(vp))
            for p,q in zip(sp,vp):
                self.assertEqual(p.get('d'),q.get(a('pathData')))
                self.assertEqual(p.get('fill') if p.get('fill')!='none' else '#00000000',q.get(a('fillColor')))
                if p.get('stroke')!='none':
                    self.assertEqual(p.get('stroke'),q.get(a('strokeColor'))); self.assertEqual(p.get('stroke-width'),q.get(a('strokeWidth')))
                    self.assertEqual(q.get(a('strokeLineCap')),'round'); self.assertEqual(q.get(a('strokeLineJoin')),'round')
                else: self.assertIsNone(q.get(a('strokeColor')))
            self.assertEqual(set(t.tag for t in s.iter()),{'{http://www.w3.org/2000/svg}svg','{http://www.w3.org/2000/svg}path'})

    def test_presupuesto(self):
        xml=sum((g.ROOT/p).stat().st_size for e in self.entries for p in e['files'] if p.endswith('.xml'))
        self.assertLess(xml,160*1024)
        for e in self.entries:
            for p in e['files']:
                if p.endswith('.webp'): self.assertLess((g.ROOT/p).stat().st_size,100*1024)

    def test_maestra_y_silueta(self):
        sheet=g.ART/'master/model_sheet.svg'; silhouette=g.ART/'master/silhouette.svg'
        ns={'s':'http://www.w3.org/2000/svg'}
        self.assertEqual(len(ET.parse(sheet).getroot().findall('s:svg',ns)),12)
        normal=g.ART/'editorial/fox_editorial_neutral.svg'
        def alpha(f): return Image.open(io.BytesIO(cairosvg.svg2png(url=str(f)))).convert('RGBA').getchannel('A')
        # Compositing can differ by rounding along overlapping antialiased paths;
        # the visible outline must have identical bounding dimensions.
        self.assertEqual(alpha(normal).getbbox(),alpha(silhouette).getbbox())

if __name__=='__main__': unittest.main()
