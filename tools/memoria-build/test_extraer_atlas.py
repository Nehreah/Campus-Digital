import copy
import json
from pathlib import Path
import re
import unittest
import extraer_atlas as x

ROOT = Path(__file__).resolve().parents[2]
TEXT = (ROOT/x.ATLAS).read_bytes().decode('utf-8')
MAP = json.loads((ROOT/x.EDITORIAL/x.MAPA).read_text(encoding='utf-8'))

def reemplazar_eventos(events):
    m = re.search(r'\bconst\s+allEvents\s*=\s*',TEXT)
    _, end = json.JSONDecoder().raw_decode(TEXT[m.end():])
    return TEXT[:m.end()]+json.dumps(events,ensure_ascii=False)+TEXT[m.end()+end:]

class ExtractorTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.events,cls.sources,cls.readings = x.leer_atlas(TEXT)
        cls.catalog,cls.inventory = x.extraer(TEXT,MAP)

    def test_inventario(self):
        self.assertEqual(self.inventory['conteos'],{'acontecimientos':50,'territorios':x.CANTIDADES,'fichas':14,'fuentes':45,'fuentesVinculadas':41,'afirmaciones':100,'asociacionesPendientes':86})
        self.assertFalse(self.inventory['publicable'])
        self.assertEqual(len(self.catalog['alias']),50)

    def test_salidas_reproducibles(self):
        for name,data in [('catalogo_borrador.json',self.catalog),('inventario_atlas.json',self.inventory)]:
            self.assertEqual((ROOT/x.EDITORIAL/name).read_bytes(),x.json_text(data).encode())

    def test_identidad_estable_al_reordenar(self):
        other,inv=x.extraer(reemplazar_eventos(list(reversed(self.events))),MAP)
        self.assertEqual(other,self.catalog)
        self.assertEqual(inv['trazas'],self.inventory['trazas'])

    def test_cambio_identidad_no_reasigna(self):
        events=copy.deepcopy(self.events); events[0]['title']+=' corregido'
        with self.assertRaisesRegex(ValueError,'migración manual'): x.extraer(reemplazar_eventos(events),MAP)

    def test_cambio_texto_no_cambia_id(self):
        events=copy.deepcopy(self.events); events[0]['fact']+=' Nota de prueba.'
        other,_=x.extraer(reemplazar_eventos(events),MAP)
        self.assertEqual(other['alias'],self.catalog['alias'])
        self.assertEqual(other['acontecimientos'],self.catalog['acontecimientos'])
        self.assertNotEqual(other['afirmaciones'],self.catalog['afirmaciones'])

    def test_rechaza_duplicados_y_referencias_rotas(self):
        events=copy.deepcopy(self.events); events[0]['refs']=['Z99']
        with self.assertRaises(ValueError): x.extraer(reemplazar_eventos(events),MAP)
        events=copy.deepcopy(self.events); events[0]=events[1]
        with self.assertRaises(ValueError): x.extraer(reemplazar_eventos(events),MAP)
        bad=copy.deepcopy(MAP); bad['entradas'][0]['id']=bad['entradas'][1]['id']
        with self.assertRaises(ValueError): x.extraer(TEXT,bad)
        with self.assertRaises(ValueError): x.literal('sources={"A1":1,"A1":2};','sources')

    def test_fechas(self):
        self.assertEqual(x.fecha('1906',1906)[0]['inicio'],{'anio':1906,'mes':None,'dia':None})
        self.assertEqual(x.fecha('8–9 de junio de 1954',1954)[0]['fin']['dia'],9)
        f,issue=x.fecha('1919–1920s',1919); self.assertIsNone(f['fin']); self.assertTrue(f['aproximada']); self.assertTrue(issue)
        self.assertEqual(x.fecha('29 de febrero de 2000',2000)[0]['inicio']['dia'],29)
        for label,y in [('29 de febrero de 1900',1900),('1920–1910',1920),('1906',1907)]:
            with self.assertRaises(ValueError): x.fecha(label,y)

    def test_separacion_editorial(self):
        c=self.catalog
        for key in ('acontecimientos','fuentes','afirmaciones','evidencias'):
            self.assertTrue(all(e['revision']['estado']=='PENDIENTE' for e in c[key]))
        self.assertTrue(all(e['papel']=='CONTEXTUALIZA' and e['afirmacionId'].endswith('_fact') for e in c['evidencias']))
        self.assertTrue(all(f['revision']['estado']=='PENDIENTE' and f['notaVerificacionOriginal'] for f in self.readings))
        self.assertTrue(all(not c[k] for k in ('medios','lugares','conceptos','relaciones')))

    def test_conservacion_original(self):
        byid={e['id']:e for e in self.catalog['acontecimientos']}; facts={e['id']:e for e in self.catalog['afirmaciones']}
        traces={e['id']:e for e in self.inventory['trazas']}; entries={e['huellaIdentidad']:e for e in MAP['entradas']}
        for e in self.events:
            i=entries[x.huella_evento(e)]['id']; self.assertEqual(byid[i]['titulo'],e['title']); self.assertEqual(byid[i]['fecha']['etiqueta'],e['date']); self.assertEqual(facts[i+'_fact']['texto'],e['fact']); self.assertEqual(facts[i+'_reading']['texto'],e['reading']); self.assertEqual(traces[i]['referenciasOriginales'],e['refs'])
        for s in self.inventory['fuentesOriginales']:
            self.assertEqual([s['referenciaOriginal'],s['urlOriginal']],self.sources[s['idOriginal']])

    def test_rechaza_bibliografia_divergente(self):
        # Modifica únicamente el elemento HTML visible, no el literal JSON.
        text=TEXT.replace('id="source-A1"','id="source-A999"',1)
        self.assertNotEqual(text,TEXT)
        with self.assertRaises(ValueError): x.extraer(text,MAP)

if __name__=='__main__': unittest.main()
