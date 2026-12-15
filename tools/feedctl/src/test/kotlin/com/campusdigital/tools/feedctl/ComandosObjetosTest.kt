package com.campusdigital.tools.feedctl

import java.nio.file.Files
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ComandosObjetosTest {
    @Test fun cicloPublicacionYAlteracion() {
        val raiz = Files.createTempDirectory("objetos-cli")
        try {
            val json = raiz.resolve("objetos_perdidos.json")
            val privada = raiz.resolve("privada.key")
            val publica = raiz.resolve("publica.pub")
            val par = ClavesEd25519Jvm.generarPar()
            Files.writeString(privada, par.privadaHex)
            Files.writeString(publica, par.publicaHex)
            val ahora = Instant.now().truncatedTo(ChronoUnit.SECONDS)
            val contenido = """{"schema":1,"tipo":"objetos_perdidos","version":2,"kid":"objetos-1",
                "generado":"$ahora","expira":"${ahora.plusSeconds(3600)}","objetos":[]}"""
            Files.writeString(json, contenido)
            assertEquals(0, ejecutarObjetos(arrayOf("objetos", "validar", "$json", "1")))
            assertEquals(1, ejecutarObjetos(arrayOf("objetos", "validar", "$json", "2")))
            assertEquals(0, ejecutarObjetos(arrayOf("objetos", "firmar", "$json", "$privada", "$publica", "objetos-1", "1")))
            assertTrue(Files.isRegularFile(raiz.resolve("objetos_perdidos.json.sig")))
            assertEquals(0, ejecutarObjetos(arrayOf("objetos", "verificar", "$json", "$publica", "objetos-1")))
            assertEquals(1, ejecutarObjetos(arrayOf("objetos", "verificar", "$json", "$publica", "otra")))
            Files.writeString(json, "$contenido\n")
            assertEquals(1, ejecutarObjetos(arrayOf("objetos", "verificar", "$json", "$publica", "objetos-1")))
        } finally { raiz.toFile().deleteRecursively() }
    }
}
