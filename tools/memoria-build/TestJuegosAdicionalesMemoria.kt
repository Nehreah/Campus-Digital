import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.iniciarJuegoAdicionalMemoria
fun main() {
    var n = 0
    fun t(v: Boolean) { check(v) { "Fallo ${n+1}" }; n++ }
    fun id(s: String) = IdMemoria(s)
    val ok = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    val no = RevisionMemoria(estado = EstadoEditorial.RETENIDO)
    val es = (1..3).map { AcontecimientoMemoria(id("e$it"), FechaHistorica("199$it", FechaParcial(1990+it)), TerritorioMemoria.COLOMBIA, "Fixture $it", revision=ok) }
    val fs = (1..2).map { FuenteMemoria(id("f$it"), "Fuente ficticia $it", listOf("Autor ficticio"), TipoFuente.LIBRO, "APA ficticia $it", revision=ok) }
    val aser = listOf(AfirmacionMemoria(id("a1"),es[0].id,TipoAfirmacion.HECHO,"Texto alfa final",ok), AfirmacionMemoria(id("a2"),es[1].id,TipoAfirmacion.HECHO,"Otro texto",ok))
    val ev = aser.zip(fs).map { (a,f) -> EvidenciaMemoria(a.id,f.id,PapelEvidencia.RESPALDA,"p. 1",revision=ok) }
    val rel = RelacionMemoria(es[0].id,es[1].id,TipoRelacion.TEMATICA,"Fundamento ficticio",fs.map{it.id},ok)
    val c = CatalogoMemoria(acontecimientos=es,fuentes=fs,afirmaciones=aser,evidencias=ev,relaciones=listOf(rel))
    val p = PreguntaEducativa(id("p"),ok,1,aser[0].id,1,fs[0].id,1,1,"p. 1","Pregunta sintética",listOf(OpcionEducativa(id("a"),"alfa"),OpcionEducativa(id("b"),"beta")),setOf(id("a")),listOf("Pista"),"Explicación")
    val f = FichaJuegoI.Fragmento(p,1,"Texto ","alfa"," final")
    val d = listOf(1980,1990,2000)
    val ep = FichaJuegoI.Epoca(p.copy(opciones=d.map{OpcionEducativa(MotorJuegosAdicionalesMemoria.idDecada(it),MotorJuegosAdicionalesMemoria.etiquetaDecada(it))},correctas=setOf(id("decada_1990"))),1,d)
    val destino = p.copy(id=id("p2"),afirmacionId=aser[1].id,fuenteId=fs[1].id)
    val par = FichaJuegoI.Paralela(p.copy(opciones=es.drop(1).map{OpcionEducativa(it.id,it.titulo)},correctas=setOf(es[1].id)),1,es.drop(1).associate{it.id to 1},TipoRelacion.TEMATICA,1,destino)
    fun s(m: JuegoMemoriaI, ficha: FichaJuegoI, cat: CatalogoMemoria=c, seed: Long=1) = MotorJuegosAdicionalesMemoria.iniciar(cat,m,1,listOf(ficha),seed)
    val fm=JuegoMemoriaI.FRAGMENTOS; val em=JuegoMemoriaI.EPOCA; val pm=JuegoMemoriaI.PARALELAS
    fun rechaza(m: JuegoMemoriaI, ficha: FichaJuegoI, cat: CatalogoMemoria=c)=s(m,ficha,cat).sesion.tarjetas.isEmpty()
    val frag=s(fm,f).sesion
    t(frag.tarjetas.size==1);t("[…]" in frag.tarjetas.single().enunciado);t("no es una cita literal" in frag.tarjetas.single().enunciado);t("alfa" !in frag.tarjetas.single().enunciado)
    t(frag.responder(p.id,id("a"))?.correcta==true);t(frag.responder(p.id,id("b"))?.correcta==false);t(frag.pista(p.id,0)=="Pista");t(frag.repetir().tarjetas==frag.tarjetas)
    t(rechaza(fm,f.copy(respuesta="otra")));t(rechaza(fm,f.copy(pregunta=p.copy(correctas=setOf(id("b"))))));t(rechaza(fm,f.copy(pregunta=p.copy(opciones=p.opciones+OpcionEducativa(id("c")," ALFA ")))));t(rechaza(fm,f.copy(revisionEvento=2)))
    t(rechaza(fm,f,c.copy(afirmaciones=listOf(aser[0].copy(revision=no),aser[1]))));t(rechaza(fm,f,c.copy(revisionContenido=2)));t(rechaza(fm,f,c.copy(evidencias=listOf(ev[0].copy(papel=PapelEvidencia.CONTRADICE),ev[1]))));t(rechaza(em,f))
    val epo=s(em,ep).sesion
    t(epo.tarjetas.size==1);t(epo.responder(p.id,id("decada_1990"))?.correcta==true);t(epo.responder(p.id,id("decada_1980"))?.correcta==false);t("1991" in epo.responder(p.id,id("decada_1990"))!!.explicacion)
    fun fecha(fec: FechaHistorica)=c.copy(acontecimientos=listOf(es[0].copy(fecha=fec))+es.drop(1))
    t(rechaza(em,ep,fecha(FechaHistorica("desconocida"))));t(rechaza(em,ep,fecha(FechaHistorica("aproximada",FechaParcial(1991),aproximada=true))))
    t(rechaza(em,ep,fecha(FechaHistorica("intervalo",FechaParcial(1999),FechaParcial(2000)))));t(!rechaza(em,ep,fecha(FechaHistorica("intervalo",FechaParcial(1990),FechaParcial(1999)))))
    t(rechaza(em,ep,fecha(FechaHistorica("invertido",FechaParcial(1995),FechaParcial(1991)))));t(rechaza(em,ep,fecha(FechaHistorica("invertido",FechaParcial(1995,6,2),FechaParcial(1995,6,1)))))
    t(rechaza(em,ep.copy(decadas=d+1990)));t(rechaza(em,ep.copy(decadas=listOf(1985,1990,2000))));t(rechaza(em,ep.copy(pregunta=ep.pregunta.copy(correctas=setOf(id("decada_2000"))))))
    val paralelo=s(pm,par);val ses=paralelo.sesion
    t(ses.tarjetas.size==1);t(ses.responder(p.id,es[1].id)?.correcta==true);t(ses.responder(p.id,es[2].id)?.correcta==false)
    val ctx=paralelo.contextoTrasRespuesta(p.id,es[1].id)!!
    t(ctx.fundamento==rel.fundamento && ctx.tipo==rel.tipo);t(ctx.citaDestino.acontecimientoId==es[1].id);t(ctx.citaDestino.referenciaApa==fs[1].referenciaApa);t(paralelo.contextoTrasRespuesta(p.id,id("fuera"))==null)
    t(rechaza(pm,par,c.copy(relaciones=listOf(rel.copy(revision=no)))));t(rechaza(pm,par,c.copy(relaciones=listOf(rel,rel))));t(rechaza(pm,par,c.copy(relaciones=listOf(rel,rel.copy(haciaId=es[2].id)))));t(rechaza(pm,par,c.copy(relaciones=listOf(rel,rel.copy(desdeId=es[2].id,haciaId=es[0].id)))))
    t(rechaza(pm,par.copy(revisionRelacion=2)));t(rechaza(pm,par.copy(respaldoDestino=destino.copy(revisionFuente=2))));t(rechaza(pm,par,c.copy(relaciones=listOf(rel.copy(fuenteIds=listOf(fs[0].id))))));t(rechaza(pm,par,c.copy(acontecimientos=es.dropLast(1)+es.last().copy(revision=no))))
    t(rechaza(pm,par.copy(revisionesOpciones=mapOf(es[1].id to 1))));t(rechaza(pm,par.copy(pregunta=par.pregunta.copy(correctas=setOf(es[2].id)))));t(rechaza(pm,par.copy(respaldoDestino=destino.copy(afirmacionId=aser[0].id))))
    t(MotorJuegosAdicionalesMemoria.iniciar(c,fm,1,listOf(f,f),1).sesion.tarjetas.isEmpty());t(s(fm,f,seed=9).sesion.tarjetas==s(fm,f,seed=9).sesion.tarjetas)
    for(m in JuegoMemoriaI.entries) t(iniciarJuegoAdicionalMemoria(c,m,1).sesion.tarjetas.isEmpty())
    println("$n comprobaciones Kotlin Juegos adicionales I aprobadas")
}
