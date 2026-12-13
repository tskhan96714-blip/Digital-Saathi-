const $=id=>document.getElementById(id);
const PAGES="https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.min.js";
const PDFJS_WORKER="https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.worker.min.js";
let category="All",active=null,files=[],second=null;
const catalog=[
["Organize PDF","Merge PDF","कई PDF को एक फाइल में जोड़ें","merge","🧩","ready"],
["Organize PDF","Split PDF","पेज रेंज के अनुसार अलग PDF बनाएँ","split","✂️","ready"],
["Organize PDF","Extract Pages","चुने हुए पेज निकालें","extract","📑","ready"],
["Organize PDF","Remove Pages","अनचाहे पेज हटाएँ","remove","🗑️","ready"],
["Organize PDF","Reorder Pages","पेज का क्रम बदलें","reorder","↕️","ready"],
["Organize PDF","Reverse Pages","पेज उल्टे क्रम में करें","reverse","🔃","ready"],
["Organize PDF","Duplicate Pages","चुने हुए पेज की कॉपी बनाएँ","duplicate","📋","ready"],
["Organize PDF","Add Blank Page","खाली पेज जोड़ें","blank","📄","ready"],
["Organize PDF","Rotate PDF","सभी पेज घुमाएँ","rotate","🔄","ready"],
["Convert PDF","JPG to PDF","JPG और PNG से PDF बनाएँ","images-pdf","🖼️","ready"],
["Convert PDF","PDF to JPG","PDF पेज JPG में डाउनलोड करें","pdf-jpg","🌄","ready"],
["Optimize PDF","Compress PDF","पेज को JPG में बदलकर PDF हल्की करें; गुणवत्ता घट सकती है","compress","🗜️","ready"],
["Edit PDF","Watermark PDF","हर पेज पर टेक्स्ट वॉटरमार्क लगाएँ","watermark","💧","ready"],
["Edit PDF","Page Numbers","PDF पर पेज नंबर लगाएँ","pagenum","🔢","ready"],
["Edit PDF","Crop PDF","सभी पेज के किनारे काटें","crop","📐","ready"],
["Edit PDF","PDF Metadata","Title और Author बदलें","metadata","ℹ️","ready"],
["Convert PDF","PDF to Text","चयन योग्य टेक्स्ट निकालें","text","📝","ready"],
["OCR","Hindi / English OCR","स्कैन PDF से टेक्स्ट पहचानें","ocr","🔎","ready"],
["Convert PDF","PDF to Word","PDF को editable DOCX में बदलें; layout best-effort, Word 2007 compatible","pdf-word","📃","ready"],
["PDF Intelligence","Quick Summary","PDF के टेक्स्ट का extractive सारांश","summary","✨","ready"],
["Convert PDF","PDF to Excel","टेबल पहचान और XLSX conversion","pdf-excel","📊","backend"],
["Convert PDF","Office to PDF","Word, Excel और PPT को PDF बनाएँ","office-pdf","📂","backend"],
["PDF Security","Protect PDF","पासवर्ड encryption","protect","🔐","backend"],
["PDF Security","Unlock PDF","पासवर्ड हटाएँ (अनुमति सहित)","unlock","🔓","backend"],
["Repair PDF","Repair PDF","खराब PDF सुधारें","repair","🛠️","backend"],
["PDF Security","Redact PDF","स्थायी व सुरक्षित टेक्स्ट हटाना","redact","🛡️","backend"],
["PDF Intelligence","AI Summarizer","AI आधारित सारांश","ai-summary","✨","backend"],
["PDF Intelligence","Translate PDF","PDF अनुवाद","translate","🌐","backend"],
["Compare PDF","Compare PDF","दो PDF में अंतर जाँचें","compare","⚖️","backend"]
];
function render(){
 const q=$("search").value.toLowerCase();
 const cats=["All",...new Set(catalog.map(x=>x[0]))];
 $("categories").innerHTML=cats.map(c=>'<button class="'+(c===category?'active':'')+'" data-cat="'+c+'">'+c+'</button>').join("");
 $("categories").querySelectorAll("button").forEach(b=>b.onclick=()=>{category=b.dataset.cat;render()});
 const shown=catalog.filter(t=>(category==="All"||t[0]===category)&&(t[1]+" "+t[2]).toLowerCase().includes(q));
 $("toolGrid").innerHTML=shown.map(t=>'<button class="tool" data-tool="'+t[3]+'"><span class="ico">'+t[4]+'</span><h3>'+t[1]+'</h3><p>'+t[2]+'</p><span class="state '+(t[5]==="ready"?"":"planned")+'">'+(t[5]==="ready"?"ब्राउज़र में उपलब्ध":"Backend जरूरी")+'</span></button>').join("");
 $("toolGrid").querySelectorAll("[data-tool]").forEach(b=>b.onclick=()=>openTool(b.dataset.tool));
}
function openTool(id){
 active=catalog.find(t=>t[3]===id);files=[];second=null;
 $("workspace").classList.remove("hidden");$("toolTitle").textContent=active[1];$("toolDescription").textContent=active[2];
 $("fileInput").value="";$("secondFile").value="";$("fileList").textContent="";$("secondFileWrap").classList.toggle("hidden",id!=="compare");
 $("optionsWrap").classList.toggle("hidden",!["split","extract","remove","reorder","duplicate","rotate","watermark","pagenum","crop","metadata","ocr","summary","pdf-word"].includes(id));
 const hints={split:"पेज रेंज लिखें, जैसे 1-3,5,8-10",extract:"पेज नंबर लिखें, जैसे 1,3,5-7",remove:"हटाने वाले पेज लिखें, जैसे 2,4",reorder:"पूरा नया क्रम लिखें, जैसे 3,1,2,4",duplicate:"कॉपी करने वाले पेज लिखें, जैसे 2,4",rotate:"90, 180 या 270",watermark:"वॉटरमार्क टेक्स्ट",pagenum:"नंबर का प्रारंभिक मान (जैसे 1)",crop:"चारों तरफ मार्जिन पॉइंट में, जैसे 20",metadata:"Title लिखें; Author अलग फील्ड में",ocr:"पेज रेंज (खाली छोड़ें तो पहले 3 पेज)",summary:"सारांश के लिए अधिकतम वाक्य (जैसे 8)", "pdf-word":"DOCX फाइल का नाम (जैसे output.docx)"};
 $("options").placeholder=hints[id]||"";$("options").value="";
 $("extraOptions").classList.toggle("hidden",id!=="metadata");
 $("author").value="";
 $("backendSecretWrap").classList.toggle("hidden",!["protect","unlock","redact"].includes(id));$("backendSecret").value="";$("backendUrl").value=localStorage.getItem("ds_backend_url")||"https://digital-saathi-w5h5.onrender.com";$("runTool").disabled=false;$("status").textContent=active[5]==="ready"?"फाइल चुनें और विकल्प भरकर टूल चलाएँ।":"Backend URL सेट करें; सर्वर deploy होना जरूरी है।";
 $("downloads").innerHTML="";$("workspace").scrollIntoView({behavior:"smooth"});
}
$("closeWorkspace").onclick=()=>$("workspace").classList.add("hidden");
$("search").addEventListener("input",render);
$("backendUrl").addEventListener("change",e=>{let v=e.target.value.trim();while(v.endsWith("/"))v=v.slice(0,-1);localStorage.setItem("ds_backend_url",v);});
$("fileInput").addEventListener("change",e=>{files=[...e.target.files];$("fileList").textContent=files.map(f=>f.name+" ("+(f.size/1024/1024).toFixed(2)+" MB)").join(" • ");$("runTool").disabled=!files.length});
$("secondFile").addEventListener("change",e=>{second=e.target.files[0]||null});
function parsePages(s,total){
 if(!s.trim())throw Error("पेज नंबर या रेंज लिखें।");
 const set=new Set();
 s.split(",").forEach(part=>{const p=part.trim();if(p.includes("-")){const a=p.split("-").map(Number);if(a.length!==2||!Number.isInteger(a[0])||!Number.isInteger(a[1])||a[0]<1||a[1]<a[0]||a[1]>total)throw Error("पेज रेंज गलत है: "+p);for(let n=a[0];n<=a[1];n++)set.add(n-1);}else{const n=Number(p);if(!Number.isInteger(n)||n<1||n>total)throw Error("पेज नंबर गलत है: "+p);set.add(n-1);}});
 return [...set].sort((a,b)=>a-b);
}
async function pdfLib(){if(!window.PDFLib)throw Error("PDF इंजन लोड नहीं हुआ। इंटरनेट कनेक्शन जाँचें।");return window.PDFLib;}
async function pdfJs(){if(!window.pdfjsLib){await loadScript(PAGES);};window.pdfjsLib.GlobalWorkerOptions.workerSrc=PDFJS_WORKER;return window.pdfjsLib;}
function loadScript(src){return new Promise((resolve,reject)=>{const s=document.createElement("script");s.src=src;s.onload=resolve;s.onerror=()=>reject(Error("जरूरी processing library लोड नहीं हुई: "+src));document.head.appendChild(s);});}
function result(blob,name){return {blob,name};}
async function mergePdf(fs){const P=await pdfLib(),out=await P.PDFDocument.create();for(const f of fs){if(!f.name.toLowerCase().endsWith(".pdf"))continue;const src=await P.PDFDocument.load(await f.arrayBuffer());(await out.copyPages(src,src.getPageIndices())).forEach(p=>out.addPage(p));}if(!out.getPageCount())throw Error("PDF फाइल चुनें।");return result(new Blob([await out.save()],{type:"application/pdf"}),"merged.pdf");}
async function pagesPdf(file,indices,name){const P=await pdfLib(),src=await P.PDFDocument.load(await file.arrayBuffer()),out=await P.PDFDocument.create();(await out.copyPages(src,indices)).forEach(p=>out.addPage(p));return result(new Blob([await out.save()],{type:"application/pdf"}),name);}
async function rotatePdf(file){const P=await pdfLib(),d=await P.PDFDocument.load(await file.arrayBuffer()),deg=Number($("options").value||90);if(![90,180,270].includes(deg))throw Error("90, 180 या 270 लिखें।");d.getPages().forEach(p=>p.setRotation(P.degrees((p.getRotation().angle+deg)%360)));return result(new Blob([await d.save()],{type:"application/pdf"}),"rotated.pdf");}
async function imagesPdf(fs){const P=await pdfLib(),d=await P.PDFDocument.create();for(const f of fs){const b=await f.arrayBuffer();let im;if(f.type==="image/png")im=await d.embedPng(b);else if(f.type==="image/jpeg")im=await d.embedJpg(b);else continue;const p=d.addPage([im.width,im.height]);p.drawImage(im,{x:0,y:0,width:im.width,height:im.height});}if(!d.getPageCount())throw Error("JPG या PNG चुनें।");return result(new Blob([await d.save()],{type:"application/pdf"}),"images.pdf");}
async function watermark(file){const P=await pdfLib(),d=await P.PDFDocument.load(await file.arrayBuffer()),font=await d.embedFont(P.StandardFonts.Helvetica),txt=$("options").value.trim();if(!txt)throw Error("वॉटरमार्क टेक्स्ट लिखें।");d.getPages().forEach(p=>{const s=p.getSize();p.drawText(txt,{x:35,y:s.height/2,size:34,font,color:P.rgb(.72,.72,.75),opacity:.35,rotate:P.degrees(-35)});});return result(new Blob([await d.save()],{type:"application/pdf"}),"watermarked.pdf");}
async function pageNums(file){const P=await pdfLib(),d=await P.PDFDocument.load(await file.arrayBuffer()),font=await d.embedFont(P.StandardFonts.Helvetica),start=Number($("options").value||1);if(!Number.isInteger(start))throw Error("शुरुआती नंबर सही लिखें।");d.getPages().forEach((p,i)=>{const s=p.getSize(),t=String(start+i);p.drawText(t,{x:s.width/2-5,y:18,size:10,font,color:P.rgb(.2,.2,.2)});});return result(new Blob([await d.save()],{type:"application/pdf"}),"numbered.pdf");}
async function cropPdf(file){const P=await pdfLib(),d=await P.PDFDocument.load(await file.arrayBuffer()),m=Number($("options").value||20);if(!Number.isFinite(m)||m<0)throw Error("मार्जिन 0 या उससे अधिक होना चाहिए।");d.getPages().forEach(p=>{const s=p.getSize();if(m*2>=Math.min(s.width,s.height))throw Error("मार्जिन बहुत बड़ा है।");p.setCropBox(m,m,s.width-2*m,s.height-2*m);});return result(new Blob([await d.save()],{type:"application/pdf"}),"cropped.pdf");}
async function metadata(file){const P=await pdfLib(),d=await P.PDFDocument.load(await file.arrayBuffer());d.setTitle($("options").value||"");d.setAuthor($("author").value||"");d.setModificationDate(new Date());return result(new Blob([await d.save()],{type:"application/pdf"}),"metadata-updated.pdf");}
async function renderPdfJpg(file,ocrMode){const J=await pdfJs(),doc=await J.getDocument({data:await file.arrayBuffer()}).promise,limit=ocrMode?Math.min(doc.numPages,10):doc.numPages,items=[];for(let n=1;n<=limit;n++){const page=await doc.getPage(n),vp=page.getViewport({scale:ocrMode?1.6:1.5}),canvas=document.createElement("canvas"),ctx=canvas.getContext("2d");canvas.width=vp.width;canvas.height=vp.height;await page.render({canvasContext:ctx,viewport:vp}).promise;items.push({n,canvas,viewport:vp});}return {doc,items};}
async function pdfJpg(file){const {items}=await renderPdfJpg(file,false);if(!window.JSZip)await loadScript("https://cdnjs.cloudflare.com/ajax/libs/jszip/3.10.1/jszip.min.js");const zip=new JSZip();items.forEach(x=>zip.file("page-"+x.n+".jpg",x.canvas.toDataURL("image/jpeg",.88).split(",")[1],{base64:true}));return result(await zip.generateAsync({type:"blob"}),"pdf-pages-jpg.zip");}
async function compressPdf(file){const P=await pdfLib(),{items}=await renderPdfJpg(file,false),out=await P.PDFDocument.create();for(const x of items){const data=x.canvas.toDataURL("image/jpeg",.58).split(",")[1],bin=atob(data),arr=new Uint8Array(bin.length);for(let i=0;i<bin.length;i++)arr[i]=bin.charCodeAt(i);const im=await out.embedJpg(arr),p=out.addPage([im.width,im.height]);p.drawImage(im,{x:0,y:0,width:im.width,height:im.height});}return result(new Blob([await out.save()],{type:"application/pdf"}),"compressed-raster.pdf");}
async function extractText(file){const J=await pdfJs(),doc=await J.getDocument({data:await file.arrayBuffer()}).promise,lines=[];for(let n=1;n<=doc.numPages;n++){const p=await doc.getPage(n),c=await p.getTextContent();lines.push("\n--- Page "+n+" ---\n"+c.items.map(x=>x.str).join(" "));}return lines.join("\n");}
async function ocrPdf(file){if(!window.Tesseract)await loadScript("https://cdn.jsdelivr.net/npm/tesseract.js@5/dist/tesseract.min.js");const {items}=await renderPdfJpg(file,true),range=$("options").value.trim(),chosen=range?parsePages(range,items.length):items.slice(0,3).map(x=>x.n-1),worker=await Tesseract.createWorker("eng+hin"),out=[];try{for(const i of chosen){const x=items.find(y=>y.n===i+1);if(!x)continue;$("status").textContent="OCR चल रहा है: पेज "+x.n;const r=await worker.recognize(x.canvas);out.push("\n--- Page "+x.n+" ---\n"+r.data.text);}}finally{await worker.terminate();}return result(new Blob([out.join("\n")],{type:"text/plain;charset=utf-8"}),"ocr-text.txt");}
async function wordText(file){const text=await extractText(file);if(!window.docx)await loadScript("https://unpkg.com/docx@8.5.0/build/index.umd.js");const D=window.docx,paragraphs=text.split("\n").map(t=>new D.Paragraph({children:[new D.TextRun(t)]})),doc=new D.Document({sections:[{children:paragraphs}]});const blob=await D.Packer.toBlob(doc);return result(blob,"pdf-text.docx");}
async function summary(file){const text=await extractText(file),sentences=text.replace(/\s+/g," ").split(/(?<=[.!?।])\s+/).filter(s=>s.length>35),limit=Math.max(3,Math.min(20,Number($("options").value)||8));const chosen=[];const step=Math.max(1,Math.floor(sentences.length/limit));for(let i=0;i<sentences.length&&chosen.length<limit;i+=step)chosen.push(sentences[i]);if(!chosen.length)throw Error("PDF में selectable text नहीं मिला। OCR टूल आज़माएँ।");return result(new Blob([chosen.join("\n\n")],{type:"text/plain;charset=utf-8"}),"quick-summary.txt");}
async function runBackend(id,file){let base=$("backendUrl").value.trim();while(base.endsWith("/"))base=base.slice(0,-1);if(!base)throw Error("पहले Backend Server URL डालें। Backend को Render पर deploy करना बाकी है।");const fd=new FormData();let endpoint="";if(id==="compare"){if(!second)throw Error("तुलना के लिए दूसरी PDF भी चुनें।");fd.append("file_a",file);fd.append("file_b",second);}else if(id!=="translate")fd.append("file",file);if(id==="compare")endpoint="/compare";else if(id==="pdf-word")endpoint="/convert/pdf-to-docx";else if(id==="pdf-excel")endpoint="/convert/pdf-to-xlsx";else if(id==="office-pdf")endpoint="/convert/office-to-pdf";else if(id==="protect"){endpoint="/security/protect";fd.append("password",$("backendSecret").value);}else if(id==="unlock"){endpoint="/security/unlock";fd.append("password",$("backendSecret").value);}else if(id==="repair")endpoint="/repair";else if(id==="redact"){endpoint="/redact";fd.append("rectangles_json",$("backendSecret").value);}else if(id==="ocr"){endpoint="/ocr";fd.append("language","eng+hin");}else if(id==="ai-summary"){endpoint="/ai/summary";fd.append("language","Hindi");}else if(id==="compress")endpoint="/compress";else if(id==="translate"){endpoint="/translate";fd.append("text",await extractText(file));fd.append("target","hi");}const response=await fetch(base+endpoint,{method:"POST",body:fd});if(!response.ok){let msg="Backend processing error";try{const j=await response.json();msg=j.detail||msg;}catch{}throw Error(msg);}if(id==="ai-summary"||id==="translate")return result(new Blob([await response.text()],{type:"text/plain;charset=utf-8"}),id+".txt");const blob=await response.blob();const fallbackNames={"pdf-word":"converted.docx","pdf-excel":"converted.xlsx","office-pdf":"converted.pdf","protect":"protected.pdf","unlock":"unlocked.pdf","repair":"repaired.pdf","redact":"redacted.pdf","ocr":"ocr.txt","compress":"compressed.pdf","compare":"pdf-comparison.txt"};let filename=fallbackNames[id]|| (id+".output");const disp=response.headers.get("content-disposition")||"";const m=disp.match(/filename="?([^";]+)"?/i);if(m)filename=m[1];return result(blob,filename);}
async function run(){
 if(!files.length)throw Error("पहले फाइल चुनें।");
 const id=active[3],f=files[0];if(["pdf-word","pdf-excel","office-pdf","protect","unlock","repair","redact","ocr","ai-summary","translate","compress","compare"].includes(id))return await runBackend(id,f);const P=await pdfLib();let r;
 if(id==="merge")r=await mergePdf(files);
 else if(id==="images-pdf")r=await imagesPdf(files);
 else if(id==="rotate")r=await rotatePdf(f);
 else if(id==="watermark")r=await watermark(f);
 else if(id==="pagenum")r=await pageNums(f);
 else if(id==="crop")r=await cropPdf(f);
 else if(id==="metadata")r=await metadata(f);
 else if(id==="pdf-jpg")r=await pdfJpg(f);
 else if(id==="compress")r=await compressPdf(f);
 else if(id==="ocr")r=await ocrPdf(f);
 else if(id==="text"){const t=await extractText(f);r=result(new Blob([t],{type:"text/plain;charset=utf-8"}),"extracted-text.txt");}
 else if(id==="pdf-word")r=await wordText(f);
 else if(id==="summary")r=await summary(f);
 else{
  const d=await P.PDFDocument.load(await f.arrayBuffer()),total=d.getPageCount(),opt=$("options").value.trim();
  if(id==="extract"||id==="split"){const ix=parsePages(opt,total);r=await pagesPdf(f,ix,id==="split"?"split-pages.pdf":"extracted-pages.pdf");}
  else if(id==="remove"){const remove=parsePages(opt,total),keep=Array.from({length:total},(_,i)=>i).filter(i=>!remove.includes(i));if(!keep.length)throw Error("सभी पेज हटाए नहीं जा सकते।");r=await pagesPdf(f,keep,"pages-removed.pdf");}
  else if(id==="reorder"){const ix=parsePages(opt,total);if(ix.length!==total)throw Error("Reorder में सभी पेज लिखें, जैसे 3,1,2,4।");r=await pagesPdf(f,opt.split(",").map(x=>Number(x.trim())-1),"reordered.pdf");}
  else if(id==="reverse"){r=await pagesPdf(f,Array.from({length:total},(_,i)=>total-1-i),"reversed.pdf");}
  else if(id==="duplicate"){const ix=parsePages(opt,total),all=[];for(let i=0;i<total;i++){all.push(i);if(ix.includes(i))all.push(i);}r=await pagesPdf(f,all,"duplicated-pages.pdf");}
  else if(id==="blank"){const out=await P.PDFDocument.load(await f.arrayBuffer()),last=out.getPages()[out.getPageCount()-1].getSize();out.addPage([last.width,last.height]);r=result(new Blob([await out.save()],{type:"application/pdf"}),"blank-page-added.pdf");}
  else throw Error("यह फीचर अभी चालू नहीं है।");
 }
 return r;
}
$("runTool").onclick=async()=>{try{$("runTool").disabled=true;$("status").textContent="प्रोसेसिंग शुरू…";$("downloads").innerHTML="";const r=await run(),url=URL.createObjectURL(r.blob),a=document.createElement("a");a.href=url;a.download=r.name;a.textContent="⬇ "+r.name+" डाउनलोड करें";$("downloads").appendChild(a);$("status").textContent="काम पूरा हुआ। फाइल डाउनलोड लिंक तैयार है।";}catch(e){$("status").textContent=e.message||"प्रोसेसिंग में समस्या आई।";}finally{$("runTool").disabled=false;}};
render();