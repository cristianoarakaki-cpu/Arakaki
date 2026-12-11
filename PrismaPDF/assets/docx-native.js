'use strict';
// Transport only. Native engine executes in its own offline process.
(()=>{
 const bridge=window.PrismAndroid;
 if(!bridge||typeof bridge.docxSupported!=='function'||!bridge.docxSupported())return;
 let busy=false;
 const delay=ms=>new Promise(r=>setTimeout(r,ms));
 window.PrismaDocxEngine={available:true,async convert(file,{signal}={}){
  if(busy)throw Error('Aguarde a conversão atual.');busy=true;let id;
  const cancelled=()=>{if(signal?.aborted)throw Error('Conversão cancelada.');};
  const abort=()=>{if(id)bridge.docxClose(id);};
  try{cancelled();id=typeof bridge.officeBegin==='function'?bridge.officeBegin(/\.xlsx$/i.test(file.name)?'excel':'word'):bridge.docxBegin();signal?.addEventListener('abort',abort,{once:true});const data=new Uint8Array(await file.arrayBuffer());
   for(let offset=0;offset<data.length;offset+=196608){cancelled();let binary='';for(const byte of data.subarray(offset,offset+196608))binary+=String.fromCharCode(byte);if(!bridge.docxAppend(id,btoa(binary)))throw Error('Falha ao preparar o documento.');await delay(0);}
   bridge.docxStart(id);const deadline=Date.now()+120000;let state;
   for(;;){cancelled();if(Date.now()>deadline)throw Error('Tempo de conversão excedido.');state=JSON.parse(bridge.docxPoll(id));if(state.status==='ready')break;if(state.status==='error'||state.status==='cancelled')throw Error(state.error||'Conversão interrompida.');await delay(250);}
   if(!Number.isSafeInteger(state.size)||state.size<5)throw Error('PDF convertido inválido.');const pdf=new Uint8Array(state.size);
   for(let offset=0;offset<pdf.length;offset+=196608){cancelled();const encoded=bridge.docxRead(id,offset),chunk=Uint8Array.from(atob(encoded),c=>c.charCodeAt(0));if(chunk.length!==Math.min(196608,pdf.length-offset))throw Error('PDF convertido incompleto.');pdf.set(chunk,offset);await delay(0);}
   if(String.fromCharCode(...pdf.subarray(0,5))!=='%PDF-')throw Error('PDF convertido inválido.');return{pdf,cachedValues:!!state.cachedValues};
  }finally{signal?.removeEventListener('abort',abort);if(id)bridge.docxClose(id);busy=false;}
 }};
})();
