import com.campusdigital.core.model.memoria.*
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.feature.historia.iniciarHuellasMemoria
fun main() {
 var n=0
 fun t(v:Boolean){check(v){"Fallo ${n+1}"};n++}
 fun id(v:String)=IdMemoria(v)
 val ok=RevisionMemoria(estado=EstadoEditorial.APROBADO)
 val no=RevisionMemoria(estado=EstadoEditorial.RETENIDO)
 val f=FuenteMemoria(id("f"),"Fixture",listOf("Autor"),TipoFuente.LIBRO,"APA de prueba",revision=ok)
 fun fecha(a:Int,m:Int?=null,d:Int?=null)=FechaHistorica("$a/$m/$d",FechaParcial(a,m,d))
 val fechas=listOf(fecha(1990),fecha(1991,2,3),fecha(1991,2,3),fecha(1992,2),fecha(1993))
 val ev=fechas.mapIndexed{i,fe->AcontecimientoMemoria(id("e$i"),fe,TerritorioMemoria.COLOMBIA,"Fixture $i",revision=ok)}
 val af=ev.mapIndexed{i,e->AfirmacionMemoria(id("a$i"),e.id,TipoAfirmacion.HECHO,"Fecha de prueba $i",ok)}
 val evid=af.map{EvidenciaMemoria(it.id,f.id,PapelEvidencia.RESPALDA,"p. 1",revision=ok)}
 val c=CatalogoMemoria(acontecimientos=ev,afirmaciones=af,fuentes=listOf(f),evidencias=evid)
 val b=ev.mapIndexed{i,e->FechaRevisadaHuellas(e.id,ok,1,1,e.fecha,af[i].id,1,f.id,1,1,"p. 1")}
 fun s(cat:CatalogoMemoria=c,banco:List<FechaRevisadaHuellas> = b,seed:Long=2,cantidad:Int=5)=MotorHuellasDelTiempo.iniciar(cat,banco,seed,cantidad)
 val ses=s();val orden=ev.map{it.id}
 t(ses.tarjetas.size==5);t(ses.ordenInicial.toSet()==orden.toSet());t(ses.comprobar(orden)?.ordenValido==true)
 t(ses.comprobar(listOf(orden[0],orden[2],orden[1],orden[3],orden[4]))?.ordenValido==true)
 t(ses.comprobar(orden.reversed())?.ordenValido==false);t(ses.comprobar(orden.drop(1))==null)
 t(ses.comprobar(orden.dropLast(1)+orden.first())==null);t(ses.comprobar(orden.dropLast(1)+id("ausente"))==null)
 t(ses.mover(orden,orden[0],1)==listOf(orden[1],orden[0])+orden.drop(2));t(ses.mover(orden,orden[0],-1)==orden)
 t(ses.mover(orden,orden.last(),1)==orden);t(ses.mover(orden,orden[0],Int.MAX_VALUE)==orden.drop(1)+orden.first());t(ses.mover(orden,id("ausente"),1)==orden)
 t(ses.mover(orden.drop(1),orden[1],1)==orden.drop(1));t(ses.comprobar(orden)?.explicaciones?.map{it.fecha}==fechas.map{it.etiqueta})
 t(ses.comprobar(orden)?.explicaciones?.all{it.cita.referenciaApa==f.referenciaApa && it.cita.localizador=="p. 1"}==true)
 t(s(c.copy(acontecimientos=ev.reversed()),b.reversed()).ordenInicial==ses.ordenInicial)
 t((1L..20L).map{s(seed=it).ordenInicial}.distinct().size>1);t(s(cantidad=2).tarjetas.size==2)
 t(iniciarHuellasMemoria(c,2).tarjetas.isEmpty());t(s(banco=b.take(1)).tarjetas.isEmpty());t(s(c.copy(revisionContenido=2)).tarjetas.isEmpty())
 fun excluida(cat:CatalogoMemoria=c,banco:List<FechaRevisadaHuellas> = b)=s(cat,banco).tarjetas.none{it.id==ev[0].id}
 t(excluida(banco=listOf(b[0].copy(revision=no))+b.drop(1)))
 t(excluida(cat=c.copy(acontecimientos=listOf(ev[0].copy(revision=no))+ev.drop(1))))
 t(excluida(banco=listOf(b[0].copy(revisionEvento=2))+b.drop(1)))
 t(excluida(banco=listOf(b[0].copy(fecha=fecha(1989)))+b.drop(1)))
 t(excluida(cat=c.copy(afirmaciones=listOf(af[0].copy(tipo=TipoAfirmacion.INTERPRETACION))+af.drop(1))))
 t(excluida(cat=c.copy(evidencias=listOf(evid[0].copy(papel=PapelEvidencia.CONTEXTUALIZA))+evid.drop(1))))
 t(excluida(banco=listOf(b[0].copy(localizador="otro"))+b.drop(1)))
 t(excluida(banco=b+b[0]));t(excluida(cat=c.copy(acontecimientos=ev+ev[0])))
 fun sustituir(fe:FechaHistorica)=s(c.copy(acontecimientos=listOf(ev[0].copy(fecha=fe))+ev.drop(1)),listOf(b[0].copy(fecha=fe))+b.drop(1))
 t(sustituir(fechas[0].copy(aproximada=true)).tarjetas.none{it.id==ev[0].id})
 t(sustituir(FechaHistorica("Sin fecha")).tarjetas.none{it.id==ev[0].id})
 t(sustituir(fechas[0].copy(fin=FechaParcial(1991))).tarjetas.none{it.id==ev[0].id})
 val ambiguo=sustituir(fecha(1991));t(!(ev[0].id in ambiguo.ordenInicial && (ev[1].id in ambiguo.ordenInicial || ev[2].id in ambiguo.ordenInicial)))
 t(s(c.copy(fuentes=listOf(f.copy(revision=no)))).tarjetas.isEmpty());t(s(c.copy(versionEsquema=2)).tarjetas.isEmpty());t(s(c.copy(evidencias=emptyList())).tarjetas.isEmpty())
 println("$n comprobaciones Kotlin Huellas aprobadas")
}
