from pathlib import Path
from html.parser import HTMLParser
import unittest

ROOT = Path(__file__).resolve().parents[2]
DOCS = ROOT / 'docs'
PUBLICACION = DOCS / 'publicacion'

class Links(HTMLParser):
    def __init__(self, source):
        super().__init__(); self.links = []; self.feed(source)
    def handle_starttag(self, tag, attrs):
        if tag == 'a':
            self.links.extend(value for key, value in attrs if key == 'href' and value)

class PublicacionTest(unittest.TestCase):
    def test_ficha_limites(self):
        parts = (PUBLICACION / 'FICHA_PLAY.md').read_text().split('\n## ')
        fields = [p.split('\n',1)[1].strip() for p in parts[1:4]]
        self.assertEqual(len(fields), 3)
        for text, limit in zip(fields, (30,80,4000)):
            self.assertTrue(0 < len(text) <= limit)
    def test_enlaces_locales(self):
        for path in (DOCS/'index.html', DOCS/'privacidad.html'):
            for href in Links(path.read_text()).links:
                if '://' not in href and not href.startswith('#'):
                    self.assertTrue((path.parent / href.split('#')[0]).is_file(), href)
    def test_no_descarga_debug(self):
        self.assertFalse(any(h.endswith('.apk') for h in Links((DOCS/'index.html').read_text()).links))
    def test_internet_no_negado(self):
        text = (DOCS/'index.html').read_text()
        self.assertNotIn('Sin permiso de Internet', text)
        self.assertIn('Internet para contenido público', text)
    def test_borrador_privacidad(self):
        text = (DOCS/'privacidad.html').read_text()
        self.assertIn('No aprobado para publicación', text)
        self.assertIn('dirección IP', text)
        self.assertIn('canal privado', text)
    def test_local_first(self):
        text = (PUBLICACION/'PRUEBAS_CERRADAS.md').read_text()
        for key in ('LF01','LF02','LF03','LF04','LF05','bloques manuales','Última versión válida'):
            self.assertIn(key,text)
    def test_no_falsa_prueba(self):
        text = (PUBLICACION/'PRUEBAS_CERRADAS.md').read_text()
        self.assertIn('no iniciadas',text)
        self.assertIn('12 participantes',text)
        self.assertIn('14 días',text)
    def test_declaraciones_pendientes(self):
        text = (PUBLICACION/'SEGURIDAD_DATOS.md').read_text()
        self.assertIn('No declarar automáticamente',text)
        self.assertIn('SDK',text)

if __name__ == '__main__': unittest.main()
