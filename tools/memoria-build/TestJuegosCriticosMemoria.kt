import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.iniciarJuegoCriticoMemoria
fun main() {
    var n=0
    fun t(v:Boolean) { check(v) { "Fallo ${n+1}" }; n++ }
    fun id(s:String)=IdMemoria(s)
    val ok=RevisionMemoria(estado=EstadoEditorial.APROBADO); val no=RevisionMemoria(estado=EstadoEditorial.RETENIDO)
    val e=AcontecimientoMemoria(id("e"),FechaHistorica("1990",FechaParcial(1990)),TerritorioMemoria.COLOMBIA,"Escena ficticia",revision=ok)
    val fs=(1..4).map { FuenteMemoria(id("f$it"),"Fuente $it",listOf("Autor $it"),TipoFuente.LIBRO,"APA $it",revision=ok) }
    val a=AfirmacionMemoria(id("a"),e.id,TipoAfirmacion.HECHO,"Afirmación sintética",ok)
    val ev=fs.zip(listOf(PapelEvidencia.RESPALDA,PapelEvidencia.RESPALDA,PapelEvidencia.CONTEXTUALIZA,PapelEvidencia.CONTRADICE)).map { (f,p)-> EvidenciaMemoria(a.id,f.id,p,"p. 1",revision=ok) }
    val cs=(1..3).map { ConceptoMemoria(id("c$it"),"Concepto $it","Definición $it",fs[it-1].id,ok) }
    val links=cs.take(2).map { VinculoConceptoMemoria(e.id,it.id,a.id,"Fundamento ${it.titulo}",ok) }
    val c=CatalogoMemoria(acontecimientos=listOf(e),fuentes=fs,afirmaciones=listOf(a),evidencias=ev,conceptos=cs,vinculosConceptos=links)
    val m=MotorJuegosCriticosMemoria; val cl=JuegoMemoriaII.CLASIFICAR; val fu=JuegoMemoriaII.FUENTES; val an=JuegoMemoriaII.ANATOMIA
    val p=PreguntaEducativa(id("p"),ok,1,a.id,1,fs[0].id,1,1,"p. 1","Pregunta",TipoAfirmacion.entries.map { OpcionEducativa(m.idTipo(it),m.etiquetaTipo(it)) },setOf(m.idTipo(a.tipo)),listOf("Pista"),"Explicación")
    val fc=FichaJuegoII.Clasificar(p,1)
    val ff=FichaJuegoII.Fuentes(p.copy(opciones=fs.map{OpcionEducativa(it.id,it.referenciaApa)},correctas=fs.take(2).map{it.id}.toSet()),1,fs.associate{it.id to 1},fs.associate{it.id to 1},fs.associate{it.id to "Síntesis ${it.titulo}"})
    val fa=FichaJuegoII.Anatomia(p.copy(opciones=cs.map{OpcionEducativa(it.id,it.titulo)},correctas=cs.take(2).map{it.id}.toSet()),1,cs.associate{it.id to 1},cs.associate{it.id to 1},links.associate{it.conceptoId to 1})
    fun s(modo:JuegoMemoriaII,f:FichaJuegoII,cat:CatalogoMemoria=c,seed:Long=1)=m.iniciar(cat,modo,1,listOf(f),seed)
    fun bad(modo:JuegoMemoriaII,f:FichaJuegoII,cat:CatalogoMemoria=c)=s(modo,f,cat).sesion.tarjetas.isEmpty()
    for(tipo in TipoAfirmacion.entries) {
        val x=s(cl,fc.copy(pregunta=p.copy(correctas=setOf(m.idTipo(tipo)))),c.copy(afirmaciones=listOf(a.copy(tipo=tipo))))
        t(x.sesion.tarjetas.size==1);t(x.sesion.responder(p.id,m.idTipo(tipo))?.correcta==true);t(m.definicionTipo(tipo) in x.sesion.responder(p.id,m.idTipo(tipo))!!.explicacion)
    }
    t(bad(cl,fc.copy(pregunta=p.copy(correctas=setOf(m.idTipo(TipoAfirmacion.HIPOTESIS))))));t(bad(cl,fc.copy(pregunta=p.copy(opciones=p.opciones.dropLast(1)))));t(bad(cl,fc.copy(revisionEvento=2)));t(bad(fu,fc));t(bad(cl,fc,c.copy(afirmaciones=listOf(a.copy(revision=no)))));t(bad(cl,fc,c.copy(revisionContenido=2)))
    val f=s(fu,ff);t(f.sesion.tarjetas.size==1);t(f.sesion.responder(p.id,fs[0].id)?.correcta==true);t(f.sesion.responder(p.id,fs[1].id)?.correcta==true);t(f.sesion.responder(p.id,fs[2].id)?.correcta==false);t(f.sesion.responder(p.id,fs[3].id)?.correcta==false)
    val refs=f.contextoTrasRespuesta(p.id,fs[1].id)!!.referencias;t(refs.map{it.papel}==ev.map{it.papel});t(refs.all{it.localizador=="p. 1"});t(refs.all{it.sintesis.startsWith("Síntesis")});t(f.contextoTrasRespuesta(p.id,id("fuera"))==null)
    t(bad(fu,ff.copy(pregunta=ff.pregunta.copy(correctas=setOf(fs[0].id)))));t(bad(fu,ff.copy(revisionesFuentes=emptyMap())));t(bad(fu,ff.copy(revisionesEvidencias=emptyMap())));t(bad(fu,ff.copy(sintesisRevisadas=emptyMap())));t(bad(fu,ff.copy(sintesisRevisadas=ff.sintesisRevisadas+ (fs[2].id to " "))));t(bad(fu,ff,c.copy(evidencias=ev+ev[2])));t(bad(fu,ff,c.copy(evidencias=ev.map{if(it.fuenteId==fs[2].id) it.copy(revision=no) else it})));t(bad(fu,ff,c.copy(fuentes=fs.map{if(it.id==fs[2].id) it.copy(revision=no) else it})))
    val j=s(an,fa);t(j.sesion.tarjetas.size==1);val ctx=j.contextoTrasRespuesta(p.id,cs[2].id)!!;t(ctx.lecturas.size==3);t(ctx.lecturas.count{it.fundamento!=null}==2);t(ctx.lecturas.last().fundamento==null);t(ctx.lecturas.first().fuente.id==fs[0].id);t(j.contextoTrasRespuesta(p.id,cs[0].id)==ctx);t(j.contextoTrasRespuesta(p.id,id("fuera"))==null)
    t(bad(an,fa.copy(revisionesVinculos=emptyMap())));t(bad(an,fa.copy(revisionesConceptos=emptyMap())));t(bad(an,fa.copy(revisionesFuentesConceptos=emptyMap())));t(bad(an,fa,c.copy(vinculosConceptos=links+links[0])));t(bad(an,fa,c.copy(vinculosConceptos=links.map{it.copy(revision=no)})));t(bad(an,fa,c.copy(conceptos=cs.map{if(it.id==cs[2].id) it.copy(revision=no) else it})));t(bad(an,fa,c.copy(afirmaciones=listOf(a.copy(tipo=TipoAfirmacion.HIPOTESIS)))));t(bad(an,fa.copy(pregunta=fa.pregunta.copy(correctas=setOf(cs[0].id)))))
    t(m.iniciar(c,cl,1,listOf(fc,fc),1).sesion.tarjetas.isEmpty());t(s(fu,ff,seed=9).sesion.tarjetas==s(fu,ff,seed=9).sesion.tarjetas);t(f.sesion.repetir().tarjetas==f.sesion.tarjetas);t(f.sesion.pista(p.id,0)=="Pista")
    for(modo in JuegoMemoriaII.entries) t(iniciarJuegoCriticoMemoria(c,modo,1).sesion.tarjetas.isEmpty())
    println("$n comprobaciones Kotlin Juegos adicionales II aprobadas")
}
