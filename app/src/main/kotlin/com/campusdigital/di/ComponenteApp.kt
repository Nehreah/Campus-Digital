package com.campusdigital.di

import android.content.Context
import com.campusdigital.actualizaciones.CoordinadorActualizacion
import com.campusdigital.actualizaciones.FabricaActualizador
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.SincronizadorDeFeed
import com.campusdigital.core.data.horario.SincronizadorDeHorario
import com.campusdigital.core.data.memoria.AlmacenAndroidMemoria
import com.campusdigital.core.data.memoria.RepositorioMemoria
import com.campusdigital.core.database.AlmacenDeAnexosSql
import com.campusdigital.core.database.CampusDigitalBase
import com.campusdigital.core.database.FactoriaDeDriver
import com.campusdigital.core.database.RepositorioAcademicoSql
import com.campusdigital.core.database.RepositorioDePerfilSql
import com.campusdigital.core.database.RepositorioDeTareasSql
import com.campusdigital.core.domain.tiempo.Reloj
import com.campusdigital.core.model.RepositorioDePerfil
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.horario.RepositorioDeHorarioManual
import com.campusdigital.core.model.feed.RepositorioAjustesFeed
import com.campusdigital.core.security.claves.ProveedorDeClaveKeystore
import com.campusdigital.core.security.compartir.CriptografiaBleTink
import com.campusdigital.core.security.preferencias.PreferenciasDeSeguridadFabrica
import com.campusdigital.datos.AccesoAAnexos
import com.campusdigital.datos.FeedApp
import com.campusdigital.datos.crearAccesoObjetos
import com.campusdigital.datos.LectorDeHorarioAssets
import com.campusdigital.datos.RepositorioDePerfilDiferido
import com.campusdigital.notificaciones.ReceptorDeRecordatorios
import com.campusdigital.platform.bluetooth.AdaptadorBluetoothAndroid
import com.campusdigital.platform.bluetooth.CanalBluetoothTarjeta
import com.campusdigital.platform.notifications.AlarmasDeTareas
import com.campusdigital.platform.notifications.NotificadorDeFeed
import com.campusdigital.platform.notifications.ProgramadorDeFeed
import com.campusdigital.platform.pdf.LectorPdf
import com.campusdigital.platform.pdf.LectorPdfPdfBox
import com.campusdigital.tiempo.RelojDelSistema
import me.tatarka.inject.annotations.Component
import me.tatarka.inject.annotations.Provides

/**
 * Grafo de dependencias de la aplicación (ADR 0001).
 *
 * Solo `:app` conoce las implementaciones de Android (Keystore, SQLCipher); las
 * features reciben interfaces de `:core:model`.
 */
@AppScope
@Component
abstract class ComponenteApp(
    @get:Provides protected val contexto: Context,
) {
    // Los repositorios abren el mismo driver desde sus corrutinas de E/S.
    private val driver by lazy { FactoriaDeDriver(contexto, ProveedorDeClaveKeystore(contexto)).crear() }
    private val base by lazy { CampusDigitalBase(driver) }
    val progresoMemoria by lazy { com.campusdigital.core.database.memoria.RepositorioProgresoSql { base } }
    val repositorioMemoria by lazy { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val respaldo by lazy { com.campusdigital.core.database.respaldo.RespaldoSql { base to driver } }

    abstract val repositorioDePerfil: RepositorioDePerfil
    abstract val lectorPdf: LectorPdf
    val repositorioAcademico by lazy { RepositorioAcademicoSql { base } }
    val repositorioDeTareas by lazy { RepositorioDeTareasSql { base } }
    val alarmasDeTareas by lazy { AlarmasDeTareas(contexto, ReceptorDeRecordatorios::class.java) }
    val almacenDeAnexos by lazy { AlmacenDeAnexosSql { base } }
    val accesoAAnexos by lazy { AccesoAAnexos(contexto, almacenDeAnexos) }
    val lectorDeHorario by lazy { LectorDeHorarioAssets(contexto.assets) }
    val reloj: Reloj by lazy { RelojDelSistema() }
    val canalBluetooth: CanalBluetoothTarjeta by lazy {
        AdaptadorBluetoothAndroid(contexto, CriptografiaBleTink())
    }
    val repositorioDeHorarioManual: RepositorioDeHorarioManual by lazy {
        PreferenciasDeSeguridadFabrica.obtenerHorarioManual(contexto)
    }
    val contextoApp: Context get() = contexto
    val ajustesFeed: RepositorioAjustesFeed by lazy {
        PreferenciasDeSeguridadFabrica.obtenerAjustesFeed(contexto)
    }
    val accesoObjetos by lazy { crearAccesoObjetos(contexto, ajustesFeed) }
    val sincronizadorFeed: SincronizadorDeFeed by lazy { FeedApp.crearSincronizador(contexto) }
    val sincronizadorHorario: SincronizadorDeHorario by lazy {
        FeedApp.crearSincronizadorHorario(contexto, lectorDeHorario)
    }
    val notificadorFeed: NotificadorDeFeed by lazy { NotificadorDeFeed(contexto) }
    val programadorFeed: ProgramadorDeFeed by lazy { ProgramadorDeFeed(contexto) }
    val coordinadorActualizacion: CoordinadorActualizacion by lazy { FabricaActualizador.crear(contexto) }

    suspend fun cargarHorarioConRespaldo(periodo: PeriodoAcademico): Resultado<List<BloqueHorario>> =
        sincronizadorHorario.obtenerConRespaldo(periodo, intentarRed = false)

    suspend fun descripcionHorario(periodo: PeriodoAcademico): String? = sincronizadorHorario.descripcionLocal(periodo)

    suspend fun actualizarHorario(periodo: PeriodoAcademico): Resultado<List<BloqueHorario>> =
        when (val r=sincronizadorHorario.sincronizar(periodo)) {
            is Resultado.Exito -> Resultado.Exito(r.valor.bloques)
            is Resultado.Fallo -> r
        }

    @AppScope
    @Provides
    protected fun crearLectorPdf(): LectorPdf = LectorPdfPdfBox(contexto)

    @AppScope
    @Provides
    protected fun crearRepositorioDePerfil(): RepositorioDePerfil =
        RepositorioDePerfilDiferido { RepositorioDePerfilSql(base) }
}

/** Punto de entrada al grafo; se guarda una sola instancia en la Application. */
fun crearComponenteApp(contexto: Context): ComponenteApp = ComponenteApp::class.create(contexto)
