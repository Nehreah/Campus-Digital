package com.campusdigital.di

import android.app.Activity
import android.content.Context
import com.campusdigital.core.database.CampusDigitalBase
import com.campusdigital.core.database.FactoriaDeDriver
import com.campusdigital.core.database.RepositorioAcademicoSql
import com.campusdigital.core.database.RepositorioDePerfilSql
import com.campusdigital.core.domain.academico.ImportarTabulado
import com.campusdigital.core.domain.academico.RepositorioAcademico
import com.campusdigital.core.model.RepositorioDePerfil
import com.campusdigital.core.security.claves.ProveedorDeClaveKeystore
import com.campusdigital.datos.RepositorioDePerfilDiferido
import com.campusdigital.platform.files.SelectorDeArchivos
import com.campusdigital.platform.files.SelectorDeArchivosSaf
import com.campusdigital.platform.pdf.LectorPdf
import com.campusdigital.platform.pdf.LectorPdfPdfBox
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
    @get:Provides protected val actividad: Activity,
) {
    abstract val repositorioDePerfil: RepositorioDePerfil
    abstract val repositorioAcademico: RepositorioAcademico
    abstract val lectorPdf: LectorPdf
    abstract val selectorDeArchivos: SelectorDeArchivos
    abstract val importarTabulado: ImportarTabulado

    @AppScope
    @Provides
    protected fun crearLectorPdf(): LectorPdf = LectorPdfPdfBox(contexto)

    @AppScope
    @Provides
    protected fun crearSelectorDeArchivos(): SelectorDeArchivos = SelectorDeArchivosSaf(actividad, kotlinx.coroutines.Dispatchers.Main.immediate)

    @AppScope
    @Provides
    protected fun crearImportarTabulado(): ImportarTabulado = ImportarTabulado(lectorPdf, selectorDeArchivos)

    @AppScope
    @Provides
    protected fun crearRepositorioDePerfil(): RepositorioDePerfil =
        RepositorioDePerfilDiferido {
            val proveedorDeClave = ProveedorDeClaveKeystore(contexto)
            val driver = FactoriaDeDriver(contexto, proveedorDeClave).crear()
            RepositorioDePerfilSql(CampusDigitalBase(driver))
        }

    @AppScope
    @Provides
    protected fun crearRepositorioAcademico(): RepositorioAcademico {
        val proveedorDeClave = ProveedorDeClaveKeystore(contexto)
        val driver = FactoriaDeDriver(contexto, proveedorDeClave).crear()
        return RepositorioAcademicoSql(CampusDigitalBase(driver))
    }
}

/** Punto de entrada al grafo; se guarda una sola instancia en la Application. */
fun crearComponenteApp(contexto: Context): ComponenteApp = ComponenteApp::class.create(contexto)
