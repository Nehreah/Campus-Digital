import com.campusdigital.core.model.memoria.*
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.feature.historia.iniciarDetectiveMemoria
fun main() {
 var n=0
 fun t(v:Boolean){check(v){"Fallo ${n+1}"};n++}
 fun id(s:String)=IdMemoria(s)
 val ok=RevisionMemoria(estado=EstadoEditorial.APROBADO)
 val no=RevisionMemoria(estado=EstadoEditorial.RETENIDO)
 val f=FuenteMemoria(id("f"),"Fixture",listOf("Autor"),TipoFuente.ARCHIVO,"APA sintética",revision=ok)
 val es=(1..3).map{AcontecimientoMemoria(id("e$it"),FechaHistorica("199$it"),TerritorioMemoria.COLOMBIA,"Fixture $it",revision=ok)}
 val a=AfirmacionMemoria(id("a"),es[0].id,TipoAfirmacion.HECHO,"Hecho sintético",ok)
 val e=EvidenciaMemoria(a.id,f.id,PapelEvidencia.RESPALDA,"p. 1",revision=ok)
 val m=MedioMemoria(id("m"),es[0].id,f.id,"memoria/test.webp","Descripción sintética","Pie sintético","Autor","1991","CC0",DerechosMedio.DOMINIO_PUBLICO,"a".repeat(64),100,100,revision=ok)
 val c=CatalogoMemoria(acontecimientos=es,fuentes=listOf(f),afirmaciones=listOf(a),evidencias=listOf(e),medios=listOf(m))
 val p=PreguntaEducativa(id("p"),ok,1,a.id,1,f.id,1,1,"p. 1","Identifica el hecho",es.map{OpcionEducativa(it.id,it.titulo)},setOf(es[0].id),listOf("Pista sintética"),"Explicación sintética")
 val r=ExpedienteDetective(p,es.associate{it.id to 1},m.id,1)
 fun s(cat:CatalogoMemoria=c,banco:List<ExpedienteDetective> = listOf(r),semilla:Long=1)=MotorDetectiveDeArchivo.iniciar(cat,1,banco,semilla)
 fun rechaza(cat:CatalogoMemoria=c,exp:ExpedienteDetective=r)=s(cat,listOf(exp)).tarjetas.isEmpty()
 val ses=s();t(ses.tarjetas.size==1);t(ses.tarjetas.single().opciones.map{it.id}.toSet()==es.map{it.id}.toSet());t(ses.pista(p.id,0)==p.pistas[0]);t(ses.pista(p.id,1)=="Descripción del archivo visual: ${m.alt}");t(ses.pista(p.id,2)==null)
 t(ses.responder(p.id,es[0].id)?.correcta==true);t(ses.responder(p.id,es[1].id)?.correcta==false);t(ses.responder(p.id,id("otro"))==null);t(ses.responder(id("otra"),es[0].id)==null)
 val respuesta=ses.responder(p.id,es[1].id)!!;t(respuesta.cita.acontecimientoId==es[0].id);t(respuesta.cita.referenciaApa==f.referenciaApa);t(respuesta.cita.localizador=="p. 1")
 t(ses.repetir().tarjetas==ses.tarjetas);t(s(c.copy(acontecimientos=es.reversed()),listOf(r.copy(pregunta=p.copy(opciones=p.opciones.reversed())))).tarjetas==ses.tarjetas);t((1L..30L).map{s(semilla=it).tarjetas.single().opciones}.distinct().size>1)
 t(iniciarDetectiveMemoria(c,1).tarjetas.isEmpty());t(s(banco=listOf(r,r)).tarjetas.isEmpty());t(rechaza(exp=r.copy(pregunta=p.copy(correctas=setOf(es[1].id)))));t(rechaza(exp=r.copy(pregunta=p.copy(correctas=setOf(es[0].id,es[1].id)))))
 t(rechaza(exp=r.copy(revisionesEventos=mapOf(es[0].id to 1))));t(rechaza(exp=r.copy(revisionesEventos=r.revisionesEventos+(es[1].id to 2))));t(rechaza(c.copy(acontecimientos=listOf(es[0],es[1].copy(revision=no),es[2]))));t(rechaza(c.copy(acontecimientos=es+es[1])))
 t(rechaza(exp=r.copy(pregunta=p.copy(opciones=p.opciones.map{it.copy(texto="Fixture 1")}))));t(rechaza(c.copy(afirmaciones=listOf(a.copy(tipo=TipoAfirmacion.INTERPRETACION)))));t(rechaza(c.copy(fuentes=listOf(f.copy(revision=no)))));t(rechaza(c.copy(evidencias=listOf(e.copy(papel=PapelEvidencia.CONTRADICE)))));t(rechaza(c.copy(revisionContenido=2)))
 t(rechaza(exp=r.copy(pregunta=p.copy(revision=no))));t(rechaza(exp=r.copy(pregunta=p.copy(pistas=emptyList()))));t(rechaza(c.copy(medios=listOf(m.copy(derechos=DerechosMedio.RESTRINGIDO)))));t(rechaza(c.copy(medios=listOf(m.copy(revision=no)))));t(rechaza(c.copy(medios=listOf(m.copy(alt="")))));t(rechaza(c.copy(medios=listOf(m.copy(acontecimientoId=es[1].id)))));t(rechaza(c.copy(medios=listOf(m.copy(fuenteId=id("otra"))))));t(rechaza(c.copy(medios=listOf(m,m))));t(rechaza(exp=r.copy(revisionMedio=2)));t(rechaza(exp=r.copy(medioId=null)))
 val texto=s(banco=listOf(r.copy(medioId=null,revisionMedio=null)));t(texto.tarjetas.size==1);t(texto.pista(p.id,1)==null)
 println("$n comprobaciones Kotlin Detective aprobadas")
}
