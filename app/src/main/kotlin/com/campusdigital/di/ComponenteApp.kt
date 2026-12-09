package com.campusdigital.di

import android.content.Context
import com.campusdigital.core.database.CampusDigitalBase
import com.campusdigital.core.database.FactoriaDeDriver
import com.campusdigital.core.database.RepositorioDePerfilSql
import com.campusdigital.core.model.RepositorioDePerfil
import com.campusdigital.core.security.claves.ProveedorDeClaveKeystore
import com.campusdigital.datos.RepositorioDePerfilDiferido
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
) {
    abstract val repositorioDePerfil: RepositorioDePerfil

    /**
     * Lector del tabulado del SIRA. Se crea aquí desde la fase 4.2 para que R8
     * y el presupuesto de tamaño vean PdfBox-Android desde el principio.
     */
    abstract val lectorPdf: LectorPdf

    @AppScope
    @Provides
    protected fun crearLectorPdf(): LectorPdf = LectorPdfPdfBox(contexto)

    @AppScope
    @Provides
    protected fun crearRepositorioDePerfil(): RepositorioDePerfil =
        RepositorioDePerfilDiferido {
            val proveedorDeClave = ProveedorDeClaveKeystore(contexto)
            val driver = FactoriaDeDriver(contexto, proveedorDeClave).crear()
            RepositorioDePerfilSql(CampusDigitalBase(driver))
        }
}

/** Punto de entrada al grafo; se guarda una sola instancia en la Application. */
fun crearComponenteApp(contexto: Context): ComponenteApp = ComponenteApp::class.create(contexto)
