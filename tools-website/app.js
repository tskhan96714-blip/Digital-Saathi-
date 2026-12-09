const tools=[
["Organize PDF","Merge PDF","कई PDF को एक फाइल में जोड़ें","merge","🧩","ready"],
["Organize PDF","Extract Pages","चुने हुए पेज अलग PDF में निकालें","extract","📑","ready"],
["Organize PDF","Rotate PDF","PDF के सभी पेज घुमाएँ","rotate","🔄","ready"],
["Convert PDF","JPG to PDF","तस्वीरों से PDF बनाएँ","images-pdf","🖼️","ready"],
["Convert PDF","PDF to JPG","PDF पेज को JPG में बदलें","pdf-jpg","🌄","backend"],
["Optimize PDF","Compress PDF","PDF का आकार कम करें","compress","🗜️","backend"],
["Convert PDF","PDF to Word","PDF को editable Word में बदलें","pdf-word","📝","backend"],
["Convert PDF","PDF to Excel","टेबल को Excel में बदलें","pdf-excel","📊","backend"],
["Convert PDF","Office to PDF","Word, Excel और PPT को PDF बनाएँ","office-pdf","📂","backend"],
["OCR","Hindi / English OCR","स्कैन से टेक्स्ट पहचानें","ocr","🔎","backend"],
["PDF Security","Protect PDF","पासवर्ड से PDF सुरक्षित करें","protect","🔐","backend"],
["PDF Security","Unlock PDF","अधिकृत पासवर्ड से PDF खोलें","unlock","🔓","backend"],
["Repair PDF","Repair PDF","खराब PDF को सुधारने का प्रयास","repair","🛠️","backend"],
["Edit PDF","Watermark / Page numbers","पेज पर टेक्स्ट व नंबर जोड़ें","edit","✍️","backend"],
["PDF Intelligence","AI Summarizer","PDF का सारांश बनाएँ","summary","✨","backend"],
["PDF Intelligence","Translate PDF","PDF के टेक्स्ट का अनुवाद करें","translate","🌐","backend"],
["PDF Security","Redact PDF","संवेदनशील टेक्स्ट स्थायी रूप से हटाएँ","redact","🛡️","backend"],
["Compare PDF","Compare PDF","दो PDF में बदलाव खोजें","compare","⚖️","backend"]
];
let activeCategory="All",selectedTool=null,selectedFiles=[];
const $=id=>document.getElementById(id);
function render(){const q=$("search").value.toLowerCase();const cats=["All",...new Set(tools.map(t=>t[0]))];$("categories").innerHTML=cats.map(c=>`<button class="${c===activeCategory?"active":""}" data-cat="${c}">${c}</button>`).join("");$("categories").querySelectorAll("button").forEach(b=>b.onclick=()=>{activeCategory=b.dataset.cat;render()});const shown=tools.filter(t=>(activeCategory==="All"||t[0]===activeCategory)&&t[1].toLowerCase().includes(q));$("toolGrid").innerHTML=shown.map(t=>`<button class="tool" data-tool="${t[3]}"><span class="ico">${t[4]}</span><h3>${t[1]}</h3><p>${t[2]}</p><span class="state ${t[5]==="ready"?"":"planned"}">${t[5]==="ready"?"ब्राउज़र में उपलब्ध":"Backend जरूरी"}</span></button>`).join("");$("toolGrid").querySelectorAll("[data-tool]").forEach(b=>b.onclick=()=>openTool(b.dataset.tool))}
function openTool(id){selectedTool=tools.find(t=>t[3]===id);$("workspace").classList.remove("hidden");$("toolTitle").textContent=selectedTool[1];$("toolDescription").textContent=selectedTool[2];$("runTool").disabled=selectedTool[5]!=="ready";$("status").textContent=selectedTool[5]==="ready"?"फाइल चुनें और टूल चलाएँ।":"यह फीचर असली backend जुड़ने के बाद चालू होगा।";$("downloads").innerHTML="";$("workspace").scrollIntoView({behavior:"smooth"})}
$("closeWorkspace").onclick=()=>$("workspace").classList.add("hidden");
$("search").addEventListener("input",render);
$("fileInput").addEventListener("change",e=>{selectedFiles=[...e.target.files];$("fileList").textContent=selectedFiles.map(f=>f.name).join(" • ");$("runTool").disabled=!selectedFiles.length||selectedTool?.[5]!=="ready";});
$("runTool").onclick=async()=>{try{$("runTool").disabled=true;$("status").textContent="प्रोसेस हो रहा है…";let result;if(selectedTool[3]==="merge")result=await mergePdfs(selectedFiles);else if(selectedTool[3]==="extract")result=await extractPdf(selectedFiles[0]);else if(selectedTool[3]==="rotate")result=await rotatePdf(selectedFiles[0]);else if(selectedTool[3]==="images-pdf")result=await imagesToPdf(selectedFiles);else throw new Error("इस टूल के लिए अभी processing उपलब्ध नहीं है।");const url=URL.createObjectURL(result.blob);$("downloads").innerHTML=`<a download="${result.name}" href="${url}">⬇ ${result.name} डाउनलोड करें</a>`;$("status").textContent="काम पूरा हुआ।";}catch(e){$("status").textContent=e.message||"फाइल प्रोसेस नहीं हो सकी।";}finally{$("runTool").disabled=false}};
async function needPdf(){if(!window.PDFLib)throw new Error("PDF engine लोड नहीं हुआ। इंटरनेट कनेक्शन जाँचें।");return window.PDFLib;}
async function mergePdfs(files){const P=await needPdf();const out=await P.PDFDocument.create();for(const f of files){if(!f.name.toLowerCase().endsWith(".pdf"))continue;const src=await P.PDFDocument.load(await f.arrayBuffer());const pages=await out.copyPages(src,src.getPageIndices());pages.forEach(p=>out.addPage(p));}if(!out.getPageCount())throw new Error("कम से कम एक PDF चुनें।");return{blob:new Blob([await out.save()],{type:"application/pdf"}),name:"merged.pdf"}}
async function extractPdf(file){const P=await needPdf();const src=await P.PDFDocument.load(await file.arrayBuffer());const out=await P.PDFDocument.create();const pages=await out.copyPages(src,[0]);out.addPage(pages[0]);return{blob:new Blob([await out.save()],{type:"application/pdf"}),name:"page-1.pdf"}}
async function rotatePdf(file){const P=await needPdf();const doc=await P.PDFDocument.load(await file.arrayBuffer());doc.getPages().forEach(p=>p.setRotation(P.degrees((p.getRotation().angle+90)%360)));return{blob:new Blob([await doc.save()],{type:"application/pdf"}),name:"rotated.pdf"}}
async function imagesToPdf(files){const P=await needPdf();const doc=await P.PDFDocument.create();for(const f of files){const b=await f.arrayBuffer();let img;if(f.type==="image/png")img=await doc.embedPng(b);else if(f.type==="image/jpeg")img=await doc.embedJpg(b);else continue;const page=doc.addPage([img.width,img.height]);page.drawImage(img,{x:0,y:0,width:img.width,height:img.height});}if(!doc.getPageCount())throw new Error("JPG या PNG चुनें।");return{blob:new Blob([await doc.save()],{type:"application/pdf"}),name:"images.pdf"}}
render();