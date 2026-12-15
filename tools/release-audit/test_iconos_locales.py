"""Controles estáticos de la migración de iconos. No sustituyen las pruebas Android."""
import re
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
ICONOS = ROOT/'core/designsystem/src/main/kotlin/com/campusdigital/core/designsystem/iconos/IconosCampus.kt'

class IconosLocalesTest(unittest.TestCase):
    def test_no_dependencia_catalogo_extendido(self):
        for p in ROOT.rglob('*.gradle.kts'):
            self.assertNotIn('libs.androidx.compose.material.icons.extended',p.read_text(),str(p))
        self.assertNotIn('material-icons-extended', (ROOT/'gradle/libs.versions.toml').read_text())

    def test_todas_las_referencias_locales_resueltas(self):
        definidos=set(re.findall(r'\bval (\w+) by lazy',ICONOS.read_text()))
        usados=set()
        for p in ROOT.rglob('*.kt'):
            texto=p.read_text()
            self.assertNotIn('import androidx.compose.material.icons', texto, str(p))
            self.assertNotRegex(texto, r'\bIcons\.(AutoMirrored|Filled|Outlined|Default)\.')
            refs=set(re.findall(r'\bIconosCampus\.(\w+)',texto))
            usados.update(refs)
            if refs:
                self.assertIn('import com.campusdigital.core.designsystem.iconos.IconosCampus',texto)
                mod=next(x for x in p.parents if (x/'build.gradle.kts').is_file())
                if mod != ROOT/'core/designsystem':
                    self.assertIn('project(":core:designsystem")',(mod/'build.gradle.kts').read_text(),str(mod))
        self.assertEqual(usados,definidos)
        self.assertEqual(len(definidos),24)

    def test_iconos_direccionales_con_espejo(self):
        texto=ICONOS.read_text()
        for nombre in ('ArrowBack','KeyboardArrowLeft','KeyboardArrowRight','Assignment','BluetoothSearching'):
            self.assertRegex(texto,rf'val {nombre} by lazy .*true\)')

if __name__=='__main__': unittest.main()
