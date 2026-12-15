"""Contraste WCAG de los tokens reales de Kotlin (no mide píxeles renderizados)."""
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BASE = ROOT / 'core/designsystem/src/main/kotlin/com/campusdigital/core/designsystem/memoria'


def paleta(nombre):
    fuente = (BASE / 'TokensMemoria.kt').read_text(encoding='utf-8')
    bloque = fuente.split(f'val {nombre} = PaletaMemoria(', 1)[1].split(')', 1)[0]
    return {k: int(v, 16) for k, v in re.findall(r'(\w+) = 0x([A-F0-9]{8})', bloque)}


def luminancia(argb):
    def lineal(v):
        s = v / 255
        return s / 12.92 if s <= .04045 else ((s + .055) / 1.055) ** 2.4
    r, g, b = [lineal((argb >> n) & 255) for n in (16, 8, 0)]
    return .2126 * r + .7152 * g + .0722 * b


def contraste(a, b):
    oscuro, claro = sorted([luminancia(a), luminancia(b)])
    return (claro + .05) / (oscuro + .05)


TEXTOS = [
    ('texto', 'fondo'), ('texto', 'superficie'), ('textoSecundario', 'fondo'),
    ('textoSecundario', 'superficie'), ('textoSecundario', 'seleccionado'),
    ('sobrePrimario', 'primario'), ('sobreSeleccionado', 'seleccionado'),
    ('sobreTerritorio', 'territorio'), ('sobreTerritorioSuave', 'territorioSuave'),
    ('sobreColeccion', 'coleccion'), ('sobreError', 'error'),
]


class TokensMemoriaTest(unittest.TestCase):
    def verificar_texto(self, nombre):
        p = paleta(nombre)
        self.assertEqual(17, len(p))
        for a, b in TEXTOS:
            with self.subTest(a=a, b=b):
                self.assertGreaterEqual(contraste(p[a], p[b]), 4.5)

    def verificar_controles(self, nombre):
        p = paleta(nombre)
        for a, b in [('borde', 'fondo'), ('borde', 'superficie'), ('primario', 'fondo'), ('primario', 'superficie')]:
            with self.subTest(a=a, b=b):
                self.assertGreaterEqual(contraste(p[a], p[b]), 3)

    def test_texto_claro(self):
        self.verificar_texto('MemoriaClara')

    def test_texto_oscuro(self):
        self.verificar_texto('MemoriaOscura')

    def test_controles_claro(self):
        self.verificar_controles('MemoriaClara')

    def test_controles_oscuro(self):
        self.verificar_controles('MemoriaOscura')

    def test_opacidad(self):
        for nombre in ('MemoriaClara', 'MemoriaOscura'):
            self.assertTrue(all(v >> 24 == 255 for v in paleta(nombre).values()))

    def test_medida_tactil_y_estados(self):
        tokens = (BASE / 'TokensMemoria.kt').read_text(encoding='utf-8')
        self.assertRegex(tokens, r'TACTIL_MINIMA\s*=\s*48\b')
        componentes = (BASE / 'ComponentesMemoria.kt').read_text(encoding='utf-8')
        self.assertEqual(2, componentes.count('sizeIn(minWidth = MedidasMemoria.TACTIL_MINIMA.dp, minHeight = MedidasMemoria.TACTIL_MINIMA.dp)'))
        estados = re.findall(r'EstadoVisualMemoria\.(\w+) ->', componentes)
        self.assertEqual(9, len(set(estados)))


if __name__ == '__main__':
    unittest.main()
