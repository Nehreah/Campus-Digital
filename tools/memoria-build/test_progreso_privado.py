"""SQLite real, sin simular SQLCipher ni el driver Kotlin."""
from contextlib import closing
import pathlib
import re
import sqlite3
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
SQL = ROOT / 'core/database/src/main/sqldelight'
SRC = SQL / 'com/campusdigital/core/database'
MIG = (SRC / '7.sqm').read_text()
DECL, QUERIES = (SRC / 'ProgresoMemoria.sq').read_text().split('-- La repetición', 1)
QUERY = dict(re.findall(r'^([a-zA-Z]+):\n(.*?;)', QUERIES, re.M | re.S))
TABLES = ('memoria_exploracion', 'memoria_marcador', 'memoria_intento', 'memoria_sello')

class ProgresoPrivadoTest(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(':memory:')
        original = SQL / 'databases/7.db'
        if not original.is_file():
            self.db.close()
            raise FileNotFoundError('Se requiere la base 7.db original; no se crea una base ficticia.')
        with closing(sqlite3.connect(original.as_uri()+'?mode=ro', uri=True)) as old:
            old.backup(self.db)
        self.db.execute("INSERT INTO perfil(nombre) VALUES ('Ejemplo')")
        self.db.execute("INSERT INTO periodo VALUES ('I-2026',2026,1,2026,6)")
        self.db.commit()
        self.db.executescript(MIG)

    def tearDown(self):
        self.db.close()

    def q(self, name, args=()):
        return self.db.execute(QUERY[name], args)

    def test_migracion_conserva_datos(self):
        self.assertEqual(self.db.execute('SELECT nombre FROM perfil').fetchone(), ('Ejemplo',))
        self.assertEqual(self.db.execute('SELECT clave FROM periodo').fetchone(), ('I-2026',))
        self.assertEqual(self.db.execute('PRAGMA integrity_check').fetchone(), ('ok',))
        for table in TABLES:
            self.assertEqual(self.db.execute(f'SELECT count(*) FROM {table}').fetchone(), (0,))

    def test_esquema_nuevo_equivalente(self):
        self.assertEqual(DECL.strip(), MIG.strip())
        with closing(sqlite3.connect((SQL / 'databases/8.db').as_uri()+'?mode=ro', uri=True)) as ref:
            self.assertEqual(ref.execute('PRAGMA user_version').fetchone(), (8,))
            for t in TABLES:
                self.assertEqual(ref.execute('SELECT sql FROM sqlite_master WHERE name=?',(t,)).fetchone(), self.db.execute('SELECT sql FROM sqlite_master WHERE name=?',(t,)).fetchone())

    def test_exploracion_repetida_reloj_retrocede(self):
        for time in (100, 200, 50, 100):
            self.q('insertarExploracion', ('evento_uno','ACONTECIMIENTO',time,time))
            for query in ('actualizarPrimera', 'actualizarUltima'):
                self.q(query, dict(instante=time,contenido='evento_uno',clase='ACONTECIMIENTO'))
        self.assertEqual(self.q('obtenerExploraciones').fetchall(), [('evento_uno','ACONTECIMIENTO',50,200)])

    def test_marcadores_por_tipo(self):
        for tipo in ('ACONTECIMIENTO','LECTURA','LECTURA'):
            self.q('insertarMarcador', ('uno',tipo,5))
        self.assertEqual(len(self.q('obtenerMarcadores').fetchall()),2)
        self.q('quitarMarcador', ('uno','LECTURA'))
        self.assertEqual(self.q('obtenerMarcadores').fetchall(), [('uno','ACONTECIMIENTO',5)])

    def test_intento_idempotente(self):
        for _ in range(2):
            self.q('insertarIntento', ('intento_uno','reto_uno',1,2,3))
        self.q('insertarIntento', ('intento_dos','reto_uno',2,3,3))
        self.assertEqual(len(self.q('obtenerIntentos').fetchall()),2)
        self.assertEqual(self.q('obtenerIntento', ('intento_uno',)).fetchone(), ('intento_uno','reto_uno',1,2,3))

    def test_sellos_idempotentes(self):
        for t in (1,2): self.q('insertarSello', ('sello_uno',t))
        self.assertEqual(self.q('obtenerSellos').fetchall(), [('sello_uno',1)])

    def test_rechaza_identificadores_y_resultados_invalidos(self):
        for id_ in ('', 'A', '_a', 'a_', 'a__b', 'a b', 'a-b', 'a'*97):
            with self.subTest(id_=id_), self.assertRaises(sqlite3.IntegrityError):
                self.db.execute('INSERT INTO memoria_sello VALUES (?,1)', (id_,))
        for row in [('id','reto',0,4,3), ('id','reto',-1,0,3), ('id','reto',0,0,0)]:
            with self.assertRaises(sqlite3.IntegrityError): self.db.execute('INSERT INTO memoria_intento VALUES (?,?,?,?,?)', row)

    def test_borrado_solo_progreso_y_rollback(self):
        self.q('insertarSello', ('sello_uno',1)); self.db.commit()
        with self.assertRaises(sqlite3.IntegrityError):
            with self.db:
                self.q('borrarSellos')
                self.db.execute("INSERT INTO memoria_sello VALUES ('INVALIDO',1)")
        self.assertEqual(len(self.q('obtenerSellos').fetchall()),1)
        with self.db:
            for n in ('borrarSellos','borrarIntentos','borrarMarcadores','borrarExploraciones'): self.q(n)
        for t in TABLES: self.assertEqual(self.db.execute(f'SELECT count(*) FROM {t}').fetchone(), (0,))
        self.assertEqual(self.db.execute('SELECT nombre FROM perfil').fetchone(), ('Ejemplo',))
