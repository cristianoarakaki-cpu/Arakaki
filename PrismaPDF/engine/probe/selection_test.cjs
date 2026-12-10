// Real native-engine output enters the existing PDF review boundary explicitly.
// This does not simulate or claim production DOCX-to-JNI integration.
const fs=require('node:fs/promises'),path=require('node:path'),assert=require('node:assert/strict'),crypto=require('node:crypto');
const {chromium}=require(process.env.PRISMA_NODE_MODULES+'/playwright');
const {PDFDocument}=require(process.env.PRISMA_NODE_MODULES+'/pdf-lib');
(async()=>{
 const work=process.env.PRISMA_ENGINE_WORK,folder=path.join(work,'evidence'),pdf=await fs.readFile(path.join(folder,'result.pdf')),docx=await fs.readFile(path.join(work,'fixture/fixture.docx'));
 const hash=b=>crypto.createHash('sha256').update(b).digest('hex'),probe=JSON.parse(await fs.readFile(path.join(folder,'result.json')));
 assert.equal(probe.success,true);assert.equal(hash(pdf),probe.pdfSha256);assert.equal(hash(docx),probe.sourceSha256);
 const browser=await chromium.launch({headless:true,executablePath:process.env.CHROME_BIN||undefined,args:['--no-sandbox','--disable-dev-shm-usage']});
 try{
 const context=await browser.newContext({viewport:{width:412,height:915}}),remote=[],errors=[],root=path.resolve(__dirname,'../../assets');
 await context.route('**/*',async route=>{const u=new URL(route.request().url());if(u.hostname!=='appassets.androidplatform.net'){remote.push(u.href);return route.abort()}try{const target=path.resolve(root,'.'+(u.pathname==='/'?'/index.html':decodeURIComponent(u.pathname)));assert(target.startsWith(root+path.sep));const body=await fs.readFile(target);await route.fulfill({status:200,body,contentType:target.endsWith('.js')?'application/javascript':target.endsWith('.css')?'text/css':target.endsWith('.html')?'text/html':target.endsWith('.wasm')?'application/wasm':'application/octet-stream'})}catch{await route.fulfill({status:404,body:'Not found'})}});
 await context.addInitScript(()=>{window.saved=[];window.PrismAndroid={state:()=>JSON.stringify({version:'1.15.0',connected:false,onlineAllowed:false}),saveFile:(name,type,data)=>saved.push({name,type,data}),shareFile:(name,type,data)=>saved.push({name,type,data}),setAppearance:()=>{}}});
 const page=await context.newPage();page.on('pageerror',e=>errors.push(e.message));await page.goto('https://appassets.androidplatform.net/index.html');
 await page.locator('.tool').filter({has:page.getByText('Word para PDF — Extrair páginas',{exact:true})}).click();
 await page.locator('#input').setInputFiles({name:'fixture.docx',mimeType:'application/vnd.openxmlformats-officedocument.wordprocessingml.document',buffer:docx});
 assert.equal(await page.evaluate(()=>!!window.PrismaDocxEngine),false);
 await page.evaluate(async data=>PrismaWord.openPdf(Uint8Array.from(atob(data),c=>c.charCodeAt(0)),'fixture.docx'),pdf.toString('base64'));
 assert.equal(await page.locator('#wordPages .page-card').count(),3);assert.equal(await page.evaluate(()=>saved.length),0);
 async function save(button){const n=await page.evaluate(()=>saved.length);await button.click();await page.waitForFunction(n=>saved.length>n,n);return page.evaluate(()=>saved.at(-1))}
 async function check(file,pages){const bytes=Buffer.from(file.data,'base64'),d=await PDFDocument.load(bytes);assert.equal(d.getPageCount(),pages.length);const texts=await page.evaluate(async data=>{const d=await pdfjsLib.getDocument({data:Uint8Array.from(atob(data),c=>c.charCodeAt(0)),isEvalSupported:false}).promise;const r=[];for(let i=1;i<=d.numPages;i++){const p=await d.getPage(i),t=await p.getTextContent();r.push(t.items.map(i=>i.str).join(' '))}await d.destroy();return r},file.data);pages.forEach((n,i)=>{assert(texts[i].includes('PRISMA_DOCX_PG'+n),texts[i]);const s=d.getPage(i).getSize();assert.equal(s.width>s.height,n===3)});if(pages.includes(1)){const text=texts[pages.indexOf(1)];for(const marker of ['TABELA_A','VALOR_10','CAT_A','CAT_B'])assert(text.includes(marker),marker)}return d}
 const checks={};async function generate(pages){await page.locator('#wordGenerate').click();await page.waitForFunction(()=>!document.querySelector('#run').disabled);const f=await save(page.locator('#results .result').first().getByRole('button',{name:'Salvar',exact:true}));await check(f,pages)}
 await generate([1]);checks.first=true;await page.locator('#wordSelection').selectOption('last');await generate([3]);checks.last=true;
 await page.locator('#wordSelection').selectOption('all');await generate([1,2,3]);checks.all=true;
 await page.locator('#wordSelection').selectOption('pages');await page.locator('#wordSpecific').fill('1,3');await generate([1,3]);checks.specific=true;
 await page.locator('#wordSelection').selectOption('range');await page.locator('#wordFrom').fill('2');await page.locator('#wordTo').fill('3');await generate([2,3]);checks.range=true;
 await page.locator('#wordSelection').selectOption('first');await page.getByRole('checkbox',{name:'Selecionar página 3',exact:true}).check();assert.equal(await page.locator('#wordSelection').inputValue(),'thumbs');await generate([1,3]);checks.thumbnails=true;
 await page.getByRole('button',{name:'Ampliar página 3',exact:true}).click();await page.locator('#pageCounter').filter({hasText:'3 / 3'}).waitFor();await page.locator('#readerZoom').selectOption('2');await page.locator('#closeReader').click();assert(await page.locator('#wordReview').isVisible());checks.zoom=true;
 await page.locator('#wordSelection').selectOption('all');await page.locator('#wordOutput').selectOption('separate');await page.locator('#wordGenerate').click();await page.waitForFunction(()=>!document.querySelector('#run').disabled);assert.equal(await page.locator('#results .result').count(),3);
 for(let i=0;i<3;i++){const f=await save(page.locator('#results .result').nth(i).getByRole('button',{name:'Salvar',exact:true}));assert.equal(f.name,'word-pagina-'+(i+1)+'.pdf');await check(f,[i+1])}checks.individuals=true;
 await check(await save(page.locator('#results .result').first().getByRole('button',{name:'Compartilhar',exact:true})),[1]);checks.share_bridge_simulated=true;
 await page.locator('#results .result').first().getByRole('button',{name:'Guardar',exact:true}).click();await page.waitForFunction(async()=>(await dbAction('readonly',s=>s.getAll())).length===1);checks.library_indexeddb=true;
 for(const skin of ['prisma','neon','aurora','terminal','essential'])for(const mode of ['light','dark']){await page.evaluate(({skin,mode})=>{PrismaAppearance.setInterface(skin);PrismaAppearance.set(mode)},{skin,mode});await page.setViewportSize({width:320,height:915});assert(await page.locator('#wordReview').isVisible());assert(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1))}checks.five_interfaces_light_dark=true;
 await page.screenshot({path:path.join(folder,'selection.png'),fullPage:true});await page.reload();assert.equal(await page.evaluate(async()=>(await dbAction('readonly',s=>s.getAll())).length),1);checks.library_persistent=true;
 assert.deepEqual(remote,[]);assert.deepEqual(errors,[]);checks.no_external_requests=true;
 assert.equal(hash(await fs.readFile(path.join(work,'fixture/fixture.docx'))),probe.sourceSha256);assert.equal(hash(await fs.readFile(path.join(folder,'result.pdf'))),probe.pdfSha256);checks.original_files_unchanged=true;
 await fs.writeFile(path.join(folder,'selection-verification.json'),JSON.stringify({scope:'Native Android PDF tested through explicit PrismaWord.openPdf boundary; production DOCX adapter NOT integrated; save/share native bridge simulated',api:probe.api,pdfSha256:probe.pdfSha256,checks},null,2)+'\n');console.log(JSON.stringify(checks));
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exit(1)});
