'use strict';
((root,factory)=>{const api=factory();if(typeof module==='object'&&module.exports)module.exports=api;else root.PrismaLargeFixtures=api})(globalThis,()=>({
 docx(original){
  const data=new Uint8Array(original),read=new DataView(data.buffer,data.byteOffset,data.byteLength);let end=-1;for(let i=data.length-22;i>=Math.max(0,data.length-65557);i--)if(read.getUint32(i,true)===0x06054b50){end=i;break}if(end<0)throw Error('Fixture ZIP missing end record');
  const offset=read.getUint32(end+16,true),size=read.getUint32(end+12,true),count=read.getUint16(end+10,true),name=new TextEncoder().encode('word/prisma-size-fixture.xml'),payload=new Uint8Array(26*1048576).fill(32);payload.set(new TextEncoder().encode('<prisma>'));payload.set(new TextEncoder().encode('</prisma>'),payload.length-9);
  const local=new Uint8Array(30+name.length),l=new DataView(local.buffer);l.setUint32(0,0x04034b50,true);l.setUint16(4,20,true);l.setUint32(14,4266928957,true);l.setUint32(18,payload.length,true);l.setUint32(22,payload.length,true);l.setUint16(26,name.length,true);local.set(name,30);
  const central=new Uint8Array(46+name.length),c=new DataView(central.buffer);c.setUint32(0,0x02014b50,true);c.setUint16(4,20,true);c.setUint16(6,20,true);c.setUint32(16,4266928957,true);c.setUint32(20,payload.length,true);c.setUint32(24,payload.length,true);c.setUint16(28,name.length,true);c.setUint32(42,offset,true);central.set(name,46);
  const tail=data.slice(end),t=new DataView(tail.buffer);t.setUint16(8,count+1,true);t.setUint16(10,count+1,true);t.setUint32(12,size+central.length,true);t.setUint32(16,offset+local.length+payload.length,true);
  const parts=[data.subarray(0,offset),local,payload,data.subarray(offset,end),central,tail],out=new Uint8Array(parts.reduce((n,p)=>n+p.length,0));let at=0;for(const p of parts){out.set(p,at);at+=p.length}return out;
 }
}));
