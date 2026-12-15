/* Editor offline del catálogo. Sin dependencias ni llamadas de red. */
(function (root) {
  'use strict';
  const fields = ['nombreCompleto','edificioPrincipal','nombrePropio','nomenclaturaPrevia','descripcion','dependencias','dependenciasLeyenda','categorias','ubicacion','fuentes'];
  const categories = ['deporte','arte_cultura','academico','salud','investigacion','servicios'];
  const clone = v => JSON.parse(JSON.stringify(v));
  const fail = msg => { throw new Error(msg); };
  const isObj = x => x !== null && typeof x === 'object' && !Array.isArray(x);
  const nonempty = x => typeof x === 'string' && x.trim().length > 0;
  const url = x => typeof x === 'string' && /^https?:\/\/[^\s]+$/i.test(x);
  const list = x => Array.isArray(x) && x.every(nonempty) && new Set(x).size === x.length;
  function validateField(k,v) {
    if (['nombreCompleto','edificioPrincipal','descripcion'].includes(k)) { if (!nonempty(v)) fail(k+': texto obligatorio'); }
    else if (['nombrePropio','nomenclaturaPrevia'].includes(k)) { if (v !== null && !nonempty(v)) fail(k+': texto o null'); }
    else if (['dependencias','dependenciasLeyenda','categorias','fuentes'].includes(k)) {
      if (!list(v)) fail(k+': lista de textos únicos no vacíos');
      if (k==='categorias' && (!v.length || !v.every(x=>categories.includes(x)))) fail('Categorías desconocidas o vacías');
      if (k==='fuentes' && !v.every(url)) fail('Fuentes: únicamente enlaces HTTP(S)');
    } else if (k==='ubicacion') {
      if (v===null) return;
      if (!isObj(v) || Object.keys(v).sort().join(',')!=='latitud,longitud,metodo,precision' ||
        !Number.isFinite(v.latitud) || !Number.isFinite(v.longitud) || v.latitud<3.35 || v.latitud>3.41 || v.longitud< -76.56 || v.longitud> -76.50 ||
        typeof v.precision!=='string' || typeof v.metodo!=='string') fail('Ubicación: ambas coordenadas dentro de Meléndez y metadatos de texto');
    } else fail('Campo no editable: '+k);
  }
  function validateCatalog(c) {
    if (!isObj(c) || c.schema!==1 || !Array.isArray(c.edificios) || !c.edificios.length || c.totalRegistros!==c.edificios.length) fail('Se requiere edificios.json generado, schema 1 y conteo válido');
    const seen = new Set();
    for (const e of c.edificios) {
      if (!isObj(e) || typeof e.codigo!=='string' || !/^[A-E]\d{1,3}$/.test(e.codigo) || seen.has(e.codigo) || e.zona!==e.codigo[0] || !Number.isInteger(e.numero) || e.numero!==Number(e.codigo.slice(1)) || !nonempty(e.nombreZona)) fail('Identidad inválida o duplicada: '+e?.codigo);
      seen.add(e.codigo);
      if (![e.estado,e.estadoSegunCarpetas].every(x=>['Existente','Proyectado'].includes(x))) fail('Estado desconocido: '+e.codigo);
      for (const k of fields) validateField(k,e[k]??null);
    }
    return clone(c);
  }
  function validatePatch(p,c) {
    if (!isObj(p) || p.schema!==1 || !isObj(p.correcciones) || Object.keys(p).sort().join(',')!=='correcciones,schema') fail('Correcciones: schema 1 requerido');
    const codes=new Set(c.edificios.map(e=>e.codigo));
    for (const [code,changes] of Object.entries(p.correcciones)) {
      if (!codes.has(code) || !isObj(changes) || !Object.keys(changes).length) fail('Corrección inválida: '+code);
      for (const [k,v] of Object.entries(changes)) validateField(k,v);
    }
    return clone(p);
  }
  const emptyPatch=()=>({schema:1,correcciones:{}});
  const effective=(e,p)=>({...clone(e),...clone(p.correcciones[e.codigo]||{})});
  const same=(a,b)=>JSON.stringify(a??null)===JSON.stringify(b??null);
  function saveChanges(base,previous,edited) {
    const next=clone(previous); const current=effective(base,previous);
    for (const k of fields) {
      const v=edited[k]??null; validateField(k,v);
      if (!same(current[k],v)) {
        next.correcciones[base.codigo]??={};
        next.correcciones[base.codigo][k]=clone(v);
      }
    }
    return next;
  }
  const api={fields,categories,validateCatalog,validatePatch,emptyPatch,effective,saveChanges,validateField};
  if (typeof module==='object' && module.exports) module.exports=api; else root.Catalogo=api;
})(typeof globalThis!=='undefined'?globalThis:this);
