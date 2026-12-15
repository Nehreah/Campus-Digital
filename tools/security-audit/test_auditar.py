import shutil
import tempfile
import unittest
from pathlib import Path
from auditar import auditar, MANIFIESTOS

class AuditoriaTest(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.raiz=Path(self.tmp.name)
        origen=Path(__file__).resolve().parents[2]
        archivos=MANIFIESTOS+['app/src/main/res/xml/'+n+'.xml' for n in ['seguridad_red','excluir_respaldo','excluir_extraccion']]+['platform/share/src/main/res/xml/rutas_compartir.xml']
        for rel in archivos:
            dst=self.raiz/rel; dst.parent.mkdir(parents=True,exist_ok=True); shutil.copyfile(origen/rel,dst)
    def alterar(self,rel,antes,despues):
        p=self.raiz/rel; texto=p.read_text(); self.assertIn(antes,texto); p.write_text(texto.replace(antes,despues,1))
        self.assertTrue(auditar(self.raiz))
    def test_base(self): self.assertEqual([],auditar(self.raiz))
    def test_permiso(self): self.alterar(MANIFIESTOS[0],'android.permission.VIBRATE','android.permission.ACCESS_BACKGROUND_LOCATION')
    def test_expuesto(self): self.alterar(MANIFIESTOS[0],'android:exported="false"','android:exported="true"')
    def test_backup(self): self.alterar(MANIFIESTOS[0],'allowBackup="false"','allowBackup="true"')
    def test_http(self): self.alterar('app/src/main/res/xml/seguridad_red.xml','cleartextTrafficPermitted="false"','cleartextTrafficPermitted="true"')
    def test_ca(self): self.alterar('app/src/main/res/xml/seguridad_red.xml','src="system"','src="user"')
    def test_exclusion(self): self.alterar('app/src/main/res/xml/excluir_extraccion.xml','<exclude domain="database" path="./" />','')
    def test_ruta(self): self.alterar('platform/share/src/main/res/xml/rutas_compartir.xml','path="compartir/"','path="."')
    def test_ble(self): self.alterar(MANIFIESTOS[2],'neverForLocation','')

if __name__=='__main__': unittest.main()
