import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*

fun main() {
    fun id(s: String) = IdMemoria(s)
    val ok = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    val hold = RevisionMemoria(estado = EstadoEditorial.RETENIDO)
    val f = FuenteMemoria(id("f"), "Fixture", listOf("Autor"), TipoFuente.ARCHIVO, "APA sintética", revision = ok)
    val g = f.copy(id = id("g"), referenciaApa = "APA segunda")
    val es = (1..4).map { AcontecimientoMemoria(id("e$it"), FechaHistorica("199$it"), TerritorioMemoria.COLOMBIA, "Fixture $it", revision = ok) }
    val cs = (1..2).map { ConceptoMemoria(id("c$it"), "Concepto $it", "Definición sintética", f.id, ok) }
    val asr = es.take(2).mapIndexed { i,e -> AfirmacionMemoria(id("a$i"), e.id, if(i==0) TipoAfirmacion.HECHO else TipoAfirmacion.INTERPRETACION, "Afirmación $i", ok) }
    val vs = cs.flatMap { c -> asr.map { a -> VinculoConceptoMemoria(a.acontecimientoId,c.id,a.id,"Conexión sintética ${a.id}",ok) } }
    val ev = asr.map { EvidenciaMemoria(it.id,f.id,PapelEvidencia.RESPALDA,"p. 1",revision=ok) }
    val cat = CatalogoMemoria(acontecimientos=es,fuentes=listOf(f,g),afirmaciones=asr,evidencias=ev,conceptos=cs,vinculosConceptos=vs)
    fun start(c: CatalogoMemoria = cat, seed: Long = 1) = MotorConexionesVivas.iniciar(c,seed)
    var n=0
    fun test(label: String, assertion: Boolean) { check(assertion) { label }; n++ }
    fun documented(c: CatalogoMemoria, e: Int = 0): Boolean = start(c).responder(cs[0].id,es[e].id)?.documentada == true
    val s=start()
    test("dos conceptos",s.tarjetas.size==2)
    test("cuatro opciones",s.tarjetas.all { it.opciones.size==4 })
    test("primera válida",documented(cat))
    test("segunda válida",documented(cat,1))
    test("ausente no documentada",s.responder(cs[0].id,es[2].id)?.documentada==false)
    test("todas las alternativas",s.responder(cs[0].id,es[0].id)?.conexiones?.size==2)
    test("concepto desconocido",s.responder(id("x"),es[0].id)==null)
    test("evento desconocido",s.responder(cs[0].id,id("x"))==null)
    test("definición citada",s.tarjetas.all { it.referenciaConcepto==f.referenciaApa })
    val r=s.responder(cs[0].id,es[0].id)!!
    test("tipo conservado",r.conexiones.flatMap{it.evidencias}.map{it.tipo}.toSet()==setOf(TipoAfirmacion.HECHO,TipoAfirmacion.INTERPRETACION))
    test("localizador",r.conexiones.all{it.evidencias.single().localizador=="p. 1"})
    test("repetición",s.responder(cs[0].id,es[0].id)==r)
    test("semilla reproducible",s.tarjetas==start().tarjetas)
    test("orden de entrada irrelevante",s.tarjetas==start(cat.copy(acontecimientos=es.reversed(),conceptos=cs.reversed(),vinculosConceptos=vs.reversed(),evidencias=ev.reversed())).tarjetas)
    test("variación",(2L..20L).any{start(seed=it).tarjetas!=s.tarjetas})
    test("sin catálogo",start(CatalogoMemoria()).tarjetas.isEmpty())
    test("sin aristas",start(cat.copy(vinculosConceptos=emptyList())).tarjetas.isEmpty())
    test("esquema incompatible",start(cat.copy(versionEsquema=2)).tarjetas.isEmpty())
    test("concepto retenido",start(cat.copy(conceptos=listOf(cs[0].copy(revision=hold),cs[1]))).tarjetas.none{it.concepto.id==cs[0].id})
    test("fuente retenida",start(cat.copy(fuentes=listOf(f.copy(revision=hold),g))).tarjetas.isEmpty())
    test("evento retenido",start(cat.copy(acontecimientos=listOf(es[0].copy(revision=hold))+es.drop(1))).tarjetas.all{t->t.opciones.none{it.id==es[0].id}})
    test("afirmación retenida",!documented(cat.copy(afirmaciones=listOf(asr[0].copy(revision=hold),asr[1]))))
    test("arista retenida",!documented(cat.copy(vinculosConceptos=vs.map{if(it.afirmacionId==asr[0].id)it.copy(revision=hold) else it})))
    test("evidencia retenida",!documented(cat.copy(evidencias=listOf(ev[0].copy(revision=hold),ev[1]))))
    test("evidencia contradice",!documented(cat.copy(evidencias=listOf(ev[0].copy(papel=PapelEvidencia.CONTRADICE),ev[1]))))
    test("evidencia contextualiza",!documented(cat.copy(evidencias=listOf(ev[0].copy(papel=PapelEvidencia.CONTEXTUALIZA),ev[1]))))
    test("sin localizador",!documented(cat.copy(evidencias=listOf(ev[0].copy(localizador=""),ev[1]))))
    test("arista cruzada",!documented(cat.copy(vinculosConceptos=vs.map{if(it.acontecimientoId==es[0].id)it.copy(afirmacionId=asr[1].id) else it})))
    test("sin explicación",!documented(cat.copy(vinculosConceptos=vs.map{if(it.acontecimientoId==es[0].id)it.copy(explicacion="") else it})))
    test("duplicado evento",!documented(cat.copy(acontecimientos=es+es[0])))
    test("duplicado afirmación",!documented(cat.copy(afirmaciones=asr+asr[0])))
    test("duplicado evidencia",!documented(cat.copy(evidencias=ev+ev[0])))
    test("duplicado arista",!documented(cat.copy(vinculosConceptos=vs+vs[0])))
    test("duplicado concepto",start(cat.copy(conceptos=cs+cs[0])).tarjetas.none{it.concepto.id==cs[0].id})
    test("fuente duplicada",start(cat.copy(fuentes=listOf(f,g,f))).tarjetas.isEmpty())
    test("fuentes múltiples",start(cat.copy(evidencias=ev+ev[0].copy(fuenteId=g.id))).responder(cs[0].id,es[0].id)!!.conexiones.first{it.evento.id==es[0].id}.evidencias.size==2)
    test("una opción insuficiente",start(cat.copy(acontecimientos=es.take(1))).tarjetas.isEmpty())
    test("límite rondas",MotorConexionesVivas.iniciar(cat,1,1).tarjetas.size==1)
    test("límite inválido",runCatching{MotorConexionesVivas.iniciar(cat,1,0)}.isFailure)
    println("$n comprobaciones Kotlin aprobadas")
}
