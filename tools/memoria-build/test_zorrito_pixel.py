#!/usr/bin/env python3
"""Static export and runtime-contract regression tests."""
import hashlib, json, re, unittest
from PIL import Image, ImageColor
import generar_zorrito_pixel as g

class PixelTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.manifest=json.loads((g.ART/'manifest.json').read_text())
    def test_contract(self):
        m=self.manifest
        self.assertEqual(m['cell'],[48,48]); self.assertEqual(m['pivot'],[26,43])
        self.assertEqual(m['logicalBounds'],[0,0,48,48]); self.assertEqual(m['license'],'GPL-3.0-or-later')
        self.assertEqual({k:len(v['frames']) for k,v in m['clips'].items()},{'idle':4,'search':6,'found':6,'reflect':4})
        self.assertTrue(12<=len(m['palette'])<=20)
    def test_hashes(self):
        for clip in self.manifest['clips'].values():
            for f in [*clip['frames'],clip['sheet']]:
                self.assertEqual(hashlib.sha256((g.ROOT/f['path']).read_bytes()).hexdigest(),f['sha256'])
    def test_pixel_native(self):
        allowed={(*ImageColor.getrgb(v),255) for v in g.PALETTE.values()}|{(0,0,0,0)}
        for clip in self.manifest['clips'].values():
            for f in clip['frames']:
                im=Image.open(g.ROOT/f['path']); self.assertEqual(im.mode,'RGBA'); self.assertEqual(im.size,(48,48))
                self.assertTrue(set(im.getdata())<=allowed)
                x1,y1,x2,y2=im.getbbox(); self.assertGreaterEqual(min(x1,y1,48-x2,48-y2),2)
                self.assertEqual(y2,44); self.assertEqual(im.getpixel((24,43))[3],255); self.assertEqual(im.getpixel((31,43))[3],255)
    def test_frames_sheets(self):
        for name,clip in self.manifest['clips'].items():
            sheet=Image.open(g.ROOT/clip['sheet']['path']); self.assertEqual(sheet.size,(48*len(clip['frames']),48))
            seen=set()
            for i,f in enumerate(clip['frames']):
                im=Image.open(g.ROOT/f['path']); data=im.tobytes()
                self.assertEqual(data,sheet.crop((48*i,0,48*(i+1),48)).tobytes())
                self.assertEqual(data,g.sprite(g.CLIPS[name][3][i]).tobytes())
                self.assertNotIn(data,seen); seen.add(data)
    def test_motion_contract(self):
        for name,clip in self.manifest['clips'].items():
            self.assertEqual(len(clip['frames']),len(clip['durationsMs']))
            self.assertTrue(all(100<=x<=400 for x in clip['durationsMs']))
            self.assertEqual(clip['loop'],name!='found')
            self.assertEqual(clip['stableFrame'],5 if name=='found' else 0)
        self.assertLess(sum(self.manifest['clips']['found']['durationsMs']),1200)
        self.assertTrue(all(150<=x<=250 for x in self.manifest['clips']['idle']['durationsMs']))
    def test_runtime_parity(self):
        src=g.ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
        cycle=(src/'ZorritoPixelCiclo.kt').read_text()
        canvas=(src/'ZorritoPixel.kt').read_text()
        for enum,name in [('ESPERA','idle'),('PISTA','search'),('HALLAZGO','found'),('REFLEXION','reflect')]:
            m=re.search(r'\b'+enum+r'\((true|false),\s*(\d+),\s*([\d, ]+)\)',cycle)
            self.assertIsNotNone(m); clip=self.manifest['clips'][name]
            self.assertEqual(m[1]=='true',clip['loop']); self.assertEqual(int(m[2]),clip['stableFrame'])
            self.assertEqual([int(x) for x in m[3].split(',')],clip['durationsMs'])
            self.assertIn(f'ZorritoPixelEstado.{enum} -> R.drawable.memoria_fox_pixel_{name}',canvas)
        self.assertIn('filterQuality = FilterQuality.None',canvas)
        self.assertIn('visible && !movimientoReducido && sistemaAnima',canvas)
        self.assertIn('ValueAnimator.areAnimatorsEnabled()',canvas)
    def test_packaging(self):
        sheets=list(g.RES.glob('memoria_fox_pixel_*.png')); self.assertEqual(len(sheets),4)
        self.assertLess(sum(p.stat().st_size for p in sheets),24*1024)
        self.assertEqual(len(list((g.ART/'frames').glob('*.png'))),20)

if __name__=='__main__': unittest.main()
