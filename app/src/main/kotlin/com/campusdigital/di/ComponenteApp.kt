package com.campusdigital.di

import android.content.Context
import com.campusdigital.core.database.AlmacenDeAnexosSql
import com.campusdigital.core.database.CampusDigitalBase
import com.campusdigital.core.database.FactoriaDeDriver
import com.campusdigital.core.database.RepositorioAcademicoSql
import com.campusdigital.core.database.RepositorioDePerfilSql
import com.campusdigital.core.database.RepositorioDeTareasSql
import com.campusdigital.core.domain.tiempo.Reloj
import com.campusdigital.core.model.RepositorioDePerfil
import com.campusdigital.core.model.academico.horario.RepositorioDeHorarioManual
import com.campusdigital.core.security.claves.ProveedorDeClaveKeystore
import com.campusdigital.core.security.preferencias.PreferenciasDeSeguridadFabrica
import com.campusdigital.datos.AccesoAAnexos
import com.campusdigital.datos.LectorDeHorarioAssets
import com.campusdigital.datos.RepositorioDePerfilDiferido
import com.campusdigital.notificaciones.ReceptorDeRecordatorios
import com.campusdigital.platform.notifications.AlarmasDeTareas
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
    private val base by lazy {
        val clave = ProveedorDeClaveKeystore(contexto)
        CampusDigitalBase(FactoriaDeDriver(contexto, clave).crear())
    }

    abstract val repositorioDePerfil: RepositorioDePerfil
    abstract val lectorPdf: LectorPdf
    val repositorioAcademico by lazy { RepositorioAcademicoSql { base } }
    val repositorioDeTareas by lazy { RepositorioDeTareasSql { base } }
    val alarmasDeTareas by lazy { AlarmasDeTareas(contexto, ReceptorDeRecordatorios::class.java) }
    val almacenDeAnexos by lazy { AlmacenDeAnexosSql { base } }
    val accesoAAnexos by lazy { AccesoAAnexos(contexto, almacenDeAnexos) }
    val lectorDeHorario by lazy { LectorDeHorarioAssets(contexto.assets) }
    val reloj: Reloj by lazy { RelojDelSistema() }
    val repositorioDeHorarioManual: RepositorioDeHorarioManual by lazy {
        PreferenciasDeSeguridadFabrica.obtenerHorarioManual(contexto)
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
