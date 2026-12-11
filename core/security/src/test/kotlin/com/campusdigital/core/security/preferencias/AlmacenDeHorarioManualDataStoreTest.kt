package com.campusdigital.core.security.preferencias

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Pruebas JVM del respaldo manual del horario (plan 6.5).
 *
 * Igual que las preferencias, usan una clave AEAD en claro porque la JVM no
 * tiene Android Keystore; el cifrado real lo envuelve el Keystore en la app.
 */
class AlmacenDeHorarioManualDataStoreTest {
    @TempDir
    lateinit var directorio: Path

    private lateinit var alcance: CoroutineScope
    private lateinit var datos: DataStore<Preferences>
    private lateinit var almacen: AlmacenDeHorarioManualDataStore

    @BeforeEach
    fun preparar() {
        alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        datos =
            PreferenceDataStoreFactory.create(
                scope = alcance,
                produceFile = { directorio.resolve("seguridad.preferences_pb").toFile() },
            )
        almacen = AlmacenDeHorarioManualDataStore(datos, CifradorDePreferencias(crearAead()))
    }

    @AfterEach
    fun cerrar() {
        alcance.cancel()
    }

    @Test
    fun `guarda y recupera solo los bloques del periodo`() =
        runBlocking {
            assertIs<Resultado.Exito<Unit>>(almacen.guardar(bloque("402181M", DiaDeHorario.MARTES, 7, 9)))
            assertIs<Resultado.Exito<Unit>>(almacen.guardar(bloque("402182M", DiaDeHorario.LUNES, 10, 12, otroPeriodo)))

            val delPeriodo = almacen.bloques(periodo)
            assertEquals(1, delPeriodo.size)
            val guardado = delPeriodo.single()
            assertEquals("402181M", guardado.codigo)
            assertEquals(DiaDeHorario.MARTES, guardado.dia)
            assertEquals(7, guardado.inicio)
            assertEquals(9, guardado.fin)
            assertEquals("E23", guardado.edificio)
            assertEquals("SALA 2", guardado.aula)
            assertEquals(1, almacen.bloques(otroPeriodo).size)
        }

    @Test
    fun `el archivo no guarda el nombre ni el espacio en claro`() =
        runBlocking {
            almacen.guardar(bloque("402181M", DiaDeHorario.MARTES, 7, 9))

            val preferencias = datos.data.first()
            val clave =
                preferencias
                    .asMap()
                    .keys
                    .single()
                    .name
            val crudo = preferencias[stringPreferencesKey(clave)]
            assertNotNull(crudo)
            assertNotEquals("Psicología clínica", crudo)
            assertTrue(crudo.isNotBlank())
        }

    @Test
    fun `reemplaza un bloque con la misma clave y lo elimina`() =
        runBlocking {
            almacen.guardar(bloque("402181M", DiaDeHorario.MARTES, 7, 9, aula = "SALA 1"))
            almacen.guardar(bloque("402181M", DiaDeHorario.MARTES, 7, 9, aula = "SALA 3"))

            val guardado = almacen.bloques(periodo).single()
            assertEquals("SALA 3", guardado.aula)

            almacen.borrar(guardado)
            assertTrue(almacen.bloques(periodo).isEmpty())
        }

    @Test
    fun `rechaza un bloque sin dia ni horas`() =
        runBlocking {
            val fallo =
                assertIs<Resultado.Fallo>(
                    almacen.guardar(
                        bloque("402181M", DiaDeHorario.MARTES, 7, 9).copy(dia = null, inicio = null, fin = null),
                    ),
                )

            assertEquals("horario_manual_invalido", fallo.error.codigo)
        }

    private fun bloque(
        codigo: String,
        dia: DiaDeHorario,
        inicio: Int,
        fin: Int,
        periodoDelBloque: PeriodoAcademico = periodo,
        aula: String = "SALA 2",
    ): BloqueHorario =
        BloqueHorario(
            periodo = periodoDelBloque,
            codigo = codigo,
            grupo = "01",
            asignatura = "Psicología clínica",
            dia = dia,
            inicio = inicio,
            fin = fin,
            edificio = "E23",
            aula = aula,
            tipo = TipoDeBloqueHorario.AULA,
        )

    private companion object {
        val periodo =
            PeriodoAcademico(
                anioInicio = 2026,
                mesInicio = MesAcademico.AGOSTO,
                anioFin = 2026,
                mesFin = MesAcademico.DICIEMBRE,
            )

        val otroPeriodo =
            PeriodoAcademico(
                anioInicio = 2026,
                mesInicio = MesAcademico.FEBRERO,
                anioFin = 2026,
                mesFin = MesAcademico.JUNIO,
            )

        fun crearAead(): Aead {
            AeadConfig.register()
            return KeysetHandle
                .generateNew(PredefinedAeadParameters.AES256_GCM)
                .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        }
    }
}
