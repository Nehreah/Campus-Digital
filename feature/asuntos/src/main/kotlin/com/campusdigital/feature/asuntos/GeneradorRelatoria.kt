package com.campusdigital.feature.asuntos

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDate
import java.time.LocalTime
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

/** Contrato del recurso interno relatoria_marcadores.docx. No acepta plantillas externas. */
data class CampoRelatoria(val clave: String, val etiqueta: String, val limite: Int = 200, val multilinea: Boolean = false)

object EsquemaRelatoria {
    val generales = listOf(
        CampoRelatoria("ASAMBLEA", "Nombre de la asamblea"),
        CampoRelatoria("FECHA", "Fecha (AAAA-MM-DD)", 10),
        CampoRelatoria("LUGAR", "Lugar o modalidad"),
        CampoRelatoria("HORA_INICIO", "Hora de inicio (HH:mm)", 5),
        CampoRelatoria("HORA_FIN", "Hora de finalización (HH:mm)", 5),
        CampoRelatoria("MODERADOR", "Moderación (nombre o rol, opcional)"),
        CampoRelatoria("RELATOR", "Relatoría (nombre o rol, opcional)"),
        CampoRelatoria("QUORUM", "Quórum y criterio aplicado", 800, true),
    )
    val desarrollo = CampoRelatoria("DESARROLLO", "Desarrollo de la sesión", 12000, true)
    val varios = CampoRelatoria("VARIOS", "Proposiciones y varios", 4000, true)
    val agenda = listOf(CampoRelatoria("AGENDA_TEMA", "Tema", 500, true))
    val mociones = listOf(
        CampoRelatoria("MOCION_PROPONENTE", "Proponente (opcional)"),
        CampoRelatoria("MOCION_TEXTO", "Texto de la propuesta", 2000, true),
        CampoRelatoria("MOCION_FAVOR", "A favor (número o N/A)", 10),
        CampoRelatoria("MOCION_CONTRA", "En contra (número o N/A)", 10),
        CampoRelatoria("MOCION_ABSTENCIONES", "Abstenciones (número o N/A)", 10),
        CampoRelatoria("MOCION_RESULTADO", "Resultado según las reglas de la asamblea", 500, true),
    )
    val compromisos = listOf(
        CampoRelatoria("COMPROMISO_TEXTO", "Compromiso", 1000, true),
        CampoRelatoria("COMPROMISO_RESPONSABLE", "Responsable (rol o nombre opcional)"),
        CampoRelatoria("COMPROMISO_PLAZO", "Plazo"),
    )
    const val MAX_FILAS = 30
    private val reservado = Regex("\\{\\{[A-Z_]+}}")

    fun errores(acta: BorradorRelatoria): List<String> = buildList {
        fun revisar(datos: Map<String, String>, campos: List<CampoRelatoria>) {
            if (!campos.map { it.clave }.containsAll(datos.keys)) add("Campo desconocido.")
            for (campo in campos) {
                val valor = datos[campo.clave].orEmpty()
                if (valor.length > campo.limite) add("${campo.etiqueta}: supera ${campo.limite} caracteres.")
                if (reservado.containsMatchIn(valor) || !textoXmlValido(valor)) add("${campo.etiqueta}: contiene caracteres reservados o inválidos.")
                if (!campo.multilinea && ('\n' in valor || '\r' in valor)) add("${campo.etiqueta}: usa una sola línea.")
            }
        }
        revisar(acta.generales, generales + desarrollo + varios)
        if (acta.generales["ASAMBLEA"].isNullOrBlank()) add("Escribe el nombre de la asamblea.")
        val fecha = acta.generales["FECHA"].orEmpty().trim()
        if (!Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(fecha) || runCatching { LocalDate.parse(fecha) }.isFailure) add("Indica una fecha válida (AAAA-MM-DD).")
        for (clave in listOf("HORA_INICIO", "HORA_FIN")) {
            val hora = acta.generales[clave].orEmpty().trim()
            if (hora.isNotEmpty() && (!Regex("[0-9]{2}:[0-9]{2}").matches(hora) || runCatching { LocalTime.parse(hora) }.isFailure)) add("Usa HH:mm para las horas de inicio y cierre.")
        }
        fun filas(datos: List<Map<String, String>>, campos: List<CampoRelatoria>, principal: String) {
            if (datos.size > MAX_FILAS) add("Se permiten hasta $MAX_FILAS filas por sección.")
            for (fila in datos) {
                revisar(fila, campos)
                if (fila.values.any { it.isNotBlank() } && fila[principal].isNullOrBlank()) add("Completa el tema, propuesta o compromiso de cada fila utilizada.")
            }
        }
        filas(acta.agenda, agenda, "AGENDA_TEMA")
        filas(acta.mociones, mociones, "MOCION_TEXTO")
        filas(acta.compromisos, compromisos, "COMPROMISO_TEXTO")
        for (fila in acta.mociones) {
            for (clave in listOf("MOCION_FAVOR", "MOCION_CONTRA", "MOCION_ABSTENCIONES")) {
                val valor = fila[clave].orEmpty().trim()
                if (valor.isNotEmpty() && !valor.equals("N/A", true) && !Regex("[0-9]{1,9}").matches(valor)) add("Las votaciones deben ser números no negativos, N/A o quedar vacías.")
            }
        }
    }.distinct()

    private fun textoXmlValido(texto: String): Boolean {
        var i = 0
        while (i < texto.length) {
            val cp = Character.codePointAt(texto, i)
            if (!(cp == 9 || cp == 10 || cp == 13 || cp in 0x20..0xD7FF || cp in 0xE000..0xFFFD || cp in 0x10000..0x10FFFF)) return false
            i += Character.charCount(cp)
        }
        return true
    }
}

data class BorradorRelatoria(
    val generales: Map<String, String>,
    val agenda: List<Map<String, String>> = emptyList(),
    val mociones: List<Map<String, String>> = emptyList(),
    val compromisos: List<Map<String, String>> = emptyList(),
)

object GeneradorRelatoria {
    const val RECURSO = "relatoria/relatoria_marcadores.docx"
    private const val W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
    private const val XML = "http://www.w3.org/XML/1998/namespace"
    private const val DOCUMENTO = "word/document.xml"
    private val marcador = Regex("\\{\\{([A-Z_]+)}}")

    /** Genera todo en memoria antes de abrir el destino SAF; no modifica la plantilla. */
    fun generar(plantilla: InputStream, acta: BorradorRelatoria): ByteArray {
        require(EsquemaRelatoria.errores(acta).isEmpty()) { "Formulario inválido" }
        val salida = ByteArrayOutputStream()
        var documento = false
        val nombres = mutableSetOf<String>()
        ZipInputStream(plantilla).use { entrada ->
            ZipOutputStream(salida).use { zip ->
                while (true) {
                    val parte = entrada.nextEntry ?: break
                    require(nombres.add(parte.name) && nombres.size <= 100) { "Plantilla inválida" }
                    val datos = entrada.readBytesLimitados()
                    zip.putNextEntry(ZipEntry(parte.name))
                    if (parte.name == DOCUMENTO) {
                        zip.write(rellenarXml(datos, acta))
                        documento = true
                    } else zip.write(datos)
                    zip.closeEntry()
                    entrada.closeEntry()
                }
            }
        }
        require(documento && "[Content_Types].xml" in nombres && "_rels/.rels" in nombres) { "Plantilla incompleta" }
        return salida.toByteArray()
    }

    private fun InputStream.readBytesLimitados(): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = read(buffer)
            if (n < 0) break
            require(out.size() + n <= 4 * 1024 * 1024) { "Parte demasiado grande" }
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }

    private fun textos(nodo: Node): List<Element> {
        val lista = (nodo as? Element)?.getElementsByTagNameNS(W, "t") ?: return emptyList()
        return (0 until lista.length).map { lista.item(it) as Element }
    }

    private fun rellenarXml(bytes: ByteArray, acta: BorradorRelatoria): ByteArray {
        // El XML procede exclusivamente de un recurso empaquetado y conocido, UTF-8.
        val original = bytes.toString(Charsets.UTF_8)
        require(!original.contains("<!DOCTYPE", true) && !original.contains("<!ENTITY", true))
        val fabrica = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true; isExpandEntityReferences = false }
        val parser = fabrica.newDocumentBuilder().apply { setEntityResolver { _, _ -> error("Entidad externa prohibida") } }
        val doc = parser.parse(ByteArrayInputStream(bytes))
        val raiz = doc.documentElement
        val claves = textos(raiz).mapNotNull { marcador.matchEntire(it.textContent)?.groupValues?.get(1) }
        val esperadas = (EsquemaRelatoria.generales + EsquemaRelatoria.desarrollo + EsquemaRelatoria.varios +
            EsquemaRelatoria.agenda + EsquemaRelatoria.mociones + EsquemaRelatoria.compromisos).map { it.clave } +
            listOf("AGENDA_NUM", "FIRMA_MODERADOR", "FIRMA_RELATOR")
        require(claves.sorted() == esperadas.sorted()) { "Contrato de marcadores incompatible" }

        fun sustituir(nodo: Element, valores: Map<String, String>) {
            for (t in textos(nodo)) {
                val clave = marcador.matchEntire(t.textContent)?.groupValues?.get(1) ?: continue
                if (clave !in valores) continue
                val lineas = valores.getValue(clave).replace("\r\n", "\n").replace('\r', '\n').split('\n')
                t.textContent = lineas.first()
                t.setAttributeNS(XML, "xml:space", "preserve")
                // w:br dentro del mismo run conserva el estilo y los saltos de línea en Word.
                val padre = t.parentNode
                val siguiente = t.nextSibling
                for (linea in lineas.drop(1)) {
                    padre.insertBefore(doc.createElementNS(W, "w:br"), siguiente)
                    val nuevo = doc.createElementNS(W, "w:t")
                    nuevo.setAttributeNS(XML, "xml:space", "preserve")
                    nuevo.textContent = linea
                    padre.insertBefore(nuevo, siguiente)
                }
            }
        }
        fun expandir(clave: String, campos: List<String>, filas: List<Map<String, String>>, numerar: Boolean = false) {
            val t = textos(raiz).single { it.textContent == "{{$clave}}" }
            var fila: Node = t
            while (!(fila.namespaceURI == W && fila.localName == "tr")) fila = fila.parentNode ?: error("Fila ausente")
            val padre = fila.parentNode
            val activas = filas.filter { it.values.any(String::isNotBlank) }
            val registros = activas.ifEmpty { listOf(emptyMap()) }
            for ((i, datos) in registros.withIndex()) {
                val copia = fila.cloneNode(true) as Element
                val valores = campos.associateWith { datos[it].orEmpty().trim() }.toMutableMap()
                if (numerar) valores["AGENDA_NUM"] = if (activas.isEmpty()) "" else (i + 1).toString()
                sustituir(copia, valores)
                padre.insertBefore(copia, fila)
            }
            padre.removeChild(fila)
        }
        expandir("AGENDA_TEMA", listOf("AGENDA_TEMA"), acta.agenda, true)
        expandir("MOCION_TEXTO", EsquemaRelatoria.mociones.map { it.clave }, acta.mociones)
        expandir("COMPROMISO_TEXTO", EsquemaRelatoria.compromisos.map { it.clave }, acta.compromisos)
        val valores = (EsquemaRelatoria.generales + EsquemaRelatoria.desarrollo + EsquemaRelatoria.varios)
            .associate { it.clave to acta.generales[it.clave].orEmpty().trim() } +
            mapOf("FIRMA_MODERADOR" to "________________________", "FIRMA_RELATOR" to "________________________")
        sustituir(raiz, valores)
        require(textos(raiz).none { marcador.containsMatchIn(it.textContent) }) { "Marcador sin resolver" }
        return ByteArrayOutputStream().also { salida ->
            TransformerFactory.newInstance().newTransformer().transform(DOMSource(doc), StreamResult(salida))
        }.toByteArray()
    }
}
