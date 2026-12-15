import copy, io, json, tempfile, unittest, zipfile
from pathlib import Path
from PIL import Image
import multimedia as m

class MultimediaTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.registry=json.loads((m.ROOT/m.REGISTRO).read_text()); cls.catalog=m.cargar_17_13()
    def build(self,registry=None): return m.build(m.ROOT,registry or self.registry,self.catalog)
    def test_inventory(self):
        self.assertEqual(sorted(x['apariciones'] for x in m.inventory(m.ROOT).values()),[1,3,3])
    def test_determinism_and_hashes(self):
        manifest,zip1=self.build(); self.assertEqual(zip1,self.build()[1]); self.assertFalse(manifest['publicable'])
        self.assertEqual(len(manifest['retenidos']),3); self.assertEqual(len(manifest['recursos']),15)
        with zipfile.ZipFile(io.BytesIO(zip1)) as z:
            self.assertIsNone(z.testzip()); self.assertEqual(len(z.namelist()),16)
            self.assertEqual(z.read('manifest.json'),m.json_bytes(manifest))
            for r in manifest['recursos']:
                a=r['archivo']; self.assertEqual(m.sha(z.read(a['ruta'])),a['sha256'])
            self.assertFalse(any(n.startswith('fotos/') or n.endswith('.svg') for n in z.namelist()))
    def test_missing_and_duplicate(self):
        for alter in (lambda a:a.pop(),lambda a:a.append(a[0])):
            r=copy.deepcopy(self.registry); alter(r['candidatos'])
            with self.assertRaises(ValueError): self.build(r)
    def test_broken_reference(self):
        r=copy.deepcopy(self.registry); r['candidatos'][0]['acontecimientos']=['missing']
        with self.assertRaisesRegex(ValueError,'rota'): self.build(r)
    def test_unlicensed_rejected(self):
        r=copy.deepcopy(self.registry); r['candidatos'][0]['estado']='APROBADO'
        with self.assertRaisesRegex(ValueError,'Derechos'): self.build(r)
    def test_accessibility_required(self):
        r=copy.deepcopy(self.registry); r['candidatos'][0]['alternativo']=' '
        with self.assertRaisesRegex(ValueError,'descripción'): self.build(r)
    def test_variants(self):
        source=Image.new('RGB',(1800,900),'#896655'); buf=io.BytesIO(); source.save(buf,'PNG',exif=b'')
        v=m.variants(buf.getvalue()); self.assertEqual(v,m.variants(buf.getvalue()))
        for key,dims in [('miniatura',(480,240)),('lectura',(1440,720))]:
            payload,size,q=v[key]; im=Image.open(io.BytesIO(payload)); self.assertEqual(im.size,dims); self.assertEqual(size,dims); self.assertEqual(im.format,'WEBP'); self.assertFalse(im.info.get('exif')); self.assertGreaterEqual(q,70)
        small=Image.new('RGBA',(60,40),(0,0,0,0)); b=io.BytesIO();small.save(b,'PNG'); self.assertEqual(m.variants(b.getvalue())['lectura'][1],(60,40))
    def test_no_animated(self):
        b=io.BytesIO(); Image.new('RGB',(12,12),'red').save(b,'WEBP',save_all=True,append_images=[Image.new('RGB',(12,12),'blue')],duration=100)
        with self.assertRaisesRegex(ValueError,'animación'): m.variants(b.getvalue())
    def test_paths_and_hash(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d);(p/'a').write_bytes(b'hello'); self.assertEqual(m.checked(p,'a',m.sha(b'hello')),b'hello')
            for name in ('../a','/etc/passwd','./a','a\\b'):
                with self.assertRaises(ValueError): m.local(p,name)
            with self.assertRaisesRegex(ValueError,'Hash'): m.checked(p,'a','0'*64)
            with self.assertRaisesRegex(ValueError,'límite'): m.checked(p,'a',m.sha(b'hello'),1)
    def test_approved_fixture(self):
        # Synthetic fixture, never stored as historical evidence. Copy required local assets to temp root.
        with tempfile.TemporaryDirectory() as d:
            import shutil
            root=Path(d)
            for rel in (m.ATLAS, m.BASE+'fox', 'feature/historia/src/main/res'):
                src=m.ROOT/rel; dest=root/rel; dest.parent.mkdir(parents=True,exist_ok=True)
                if src.is_dir(): shutil.copytree(src,dest)
                else: shutil.copy2(src,dest)
            rel=m.BASE+'multimedia/originales/test.png'; path=root/rel; path.parent.mkdir(parents=True); Image.new('RGB',(100,50),'blue').save(path)
            r=copy.deepcopy(self.registry); p=r['candidatos'][0]; p.update(estado='APROBADO',derechos='VERIFICADOS',licencia='CC0-1.0',revisionHumana=True,distribucionInternacional=True,fuentes=[self.catalog['fuentes'][0]['id']],original=rel,sha256=m.sha(path.read_bytes()),evidenciaDerechos='https://example.org/test')
            manifest,z=m.build(root,r,self.catalog); self.assertEqual(len(manifest['retenidos']),2); self.assertFalse(manifest['publicable']); self.assertEqual(len([a for a in manifest['recursos'] if a['tipo']=='foto']),1)
            other=r['candidatos'][1]; other.update({k:p[k] for k in ('estado','derechos','licencia','revisionHumana','distribucionInternacional','fuentes','original','sha256','evidenciaDerechos')})
            with self.assertRaisesRegex(ValueError,'duplicado'): m.build(root,r,self.catalog)
    def test_committed_manifest(self):
        self.assertEqual(m.json_bytes(self.build()[0]),(m.ROOT/m.BASE/'multimedia/manifiesto_revision.json').read_bytes())
if __name__=='__main__': unittest.main()
