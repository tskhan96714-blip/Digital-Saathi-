import os,tempfile,subprocess,shutil,json,zipfile,re
import xml.etree.ElementTree as ET
from pathlib import Path
from fastapi import FastAPI,UploadFile,File,Form,HTTPException
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse,PlainTextResponse
from starlette.background import BackgroundTask
import fitz,pikepdf,pdfplumber,requests
from pdf2docx import Converter
from openpyxl import Workbook

TMP=Path("/tmp/digital-saathi"); TMP.mkdir(exist_ok=True)
app=FastAPI(title="Digital Saathi Processing API",version="0.1.0")
app.add_middleware(CORSMiddleware,allow_origins=[x.strip() for x in os.getenv("CORS_ORIGINS","*").split(",")],allow_credentials=False,allow_methods=["*"],allow_headers=["*"])
MAX=int(os.getenv("MAX_UPLOAD_MB","40"))*1024*1024
def rm(p):
 try: os.remove(p)
 except OSError: pass
async def save(up):
 name=Path(up.filename or "upload.pdf").name; fd,p=tempfile.mkstemp(dir=TMP,suffix=Path(name).suffix or ".pdf"); size=0
 try:
  with os.fdopen(fd,"wb") as f:
   while True:
    b=await up.read(1048576)
    if not b: break
    size+=len(b)
    if size>MAX: raise HTTPException(413,"Upload limit exceeded")
    f.write(b)
  return p,name
 except: rm(p); raise
def send(p,n,m="application/octet-stream"): return FileResponse(p,filename=n,media_type=m,background=BackgroundTask(rm,p))
def cmd(args):
 try: r=subprocess.run(args,capture_output=True,text=True,timeout=300)
 except FileNotFoundError: raise HTTPException(503,"Required server engine is missing: "+args[0])
 except subprocess.TimeoutExpired: raise HTTPException(408,"Processing timeout")
 if r.returncode: raise HTTPException(422,(r.stderr or r.stdout)[-1500:])
def make_word2007_docx(pdf_path, output_path):
 # Preserve page layout, tables, images and text using pdf2docx.
 # Then remove Office 2010+ extension metadata for legacy Word compatibility.
 from pdf2docx import Converter
 import tempfile
 from lxml import etree

 cv = Converter(pdf_path)
 try:
  cv.convert(str(output_path))
 finally:
  cv.close()

 # Word 2007 is more reliable when unsupported w14 metadata is stripped.
 tmp = str(output_path) + ".compat"
 ns = {
  "w": "http://schemas.openxmlformats.org/wordprocessingml/2006/main",
  "w14": "http://schemas.microsoft.com/office/word/2010/wordml",
  "mc": "http://schemas.openxmlformats.org/markup-compatibility/2006",
 }
 etree.register_namespace("w", ns["w"])
 etree.register_namespace("r", "http://schemas.openxmlformats.org/officeDocument/2006/relationships")
 etree.register_namespace("a", "http://schemas.openxmlformats.org/drawingml/2006/main")
 etree.register_namespace("wp", "http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing")
 etree.register_namespace("pic", "http://schemas.openxmlformats.org/drawingml/2006/picture")
 etree.register_namespace("v", "urn:schemas-microsoft-com:vml")
 etree.register_namespace("o", "urn:schemas-microsoft-com:office:office")
 etree.register_namespace("m", "http://schemas.openxmlformats.org/officeDocument/2006/math")
 etree.register_namespace("r", "http://schemas.openxmlformats.org/officeDocument/2006/relationships")

 with zipfile.ZipFile(output_path, "r") as zin, zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED) as zout:
  for item in zin.infolist():
   data = zin.read(item.filename)
   if item.filename.endswith((".xml", ".rels")):
    try:
     root = etree.fromstring(data)
     # Remove Word 2010 extension attributes/elements and MC declarations.
     for node in root.iter():
      for attr in list(node.attrib):
       if attr.startswith("{"+ns["w14"]+"}") or attr == "{"+ns["mc"]+"}Ignorable":
        del node.attrib[attr]
      for child in list(node):
       if child.tag.startswith("{"+ns["w14"]+"}"):
        node.remove(child)
      # Word 2007 uses physical left/right table margins. Newer
      # logical start/end tags can trigger an XML error in Word 2007.
      if node.tag == "{"+ns["w"]+"}start":
       node.tag = "{"+ns["w"]+"}left"
      elif node.tag == "{"+ns["w"]+"}end":
       node.tag = "{"+ns["w"]+"}right"
      for attr in list(node.attrib):
       if attr == "{"+ns["w"]+"}start":
        node.attrib["{"+ns["w"]+"}left"] = node.attrib.pop(attr)
       elif attr == "{"+ns["w"]+"}end":
        node.attrib["{"+ns["w"]+"}right"] = node.attrib.pop(attr)
      if node.tag in ("{"+ns["w"]+"}jc", "{"+ns["w"]+"}tblJc"):
       v = "{"+ns["w"]+"}val"
       if node.get(v) == "start": node.set(v, "left")
       elif node.get(v) == "end": node.set(v, "right")
     data = etree.tostring(root, xml_declaration=True, encoding="UTF-8", standalone=True)
    except Exception as exc:
     raise ValueError("DOCX XML compatibility cleanup failed for "+item.filename+": "+str(exc))
   zout.writestr(item, data)
 os.replace(tmp, output_path)
 validate_docx_package(output_path)
def validate_docx_package(docx_path):
 try:
  with zipfile.ZipFile(docx_path,"r") as z:
   bad=z.testzip()
   if bad: raise ValueError("Corrupt DOCX package entry: "+bad)
   names=set(z.namelist())
   required={"[Content_Types].xml","_rels/.rels","word/document.xml","word/styles.xml","word/_rels/document.xml.rels"}
   if not required.issubset(names): raise ValueError("Required DOCX package parts are missing")
   for name in names:
    if name.endswith((".xml",".rels")):
     root=ET.fromstring(z.read(name))
     wns="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
     if name.startswith("word/"):
      for node in root.iter():
       if node.tag in ("{"+wns+"}start","{"+wns+"}end"):
        raise ValueError("Word 2007-incompatible logical margin element in "+name)
       if any(k in ("{"+wns+"}start","{"+wns+"}end") for k in node.attrib):
        raise ValueError("Word 2007-incompatible logical margin attribute in "+name)
 except Exception as e:
  raise HTTPException(422,"DOCX compatibility validation failed: "+str(e))
def pdf(p):
 try:
  d=fitz.open(p)
  if not d.is_pdf: raise ValueError()
  d.close()
 except: raise HTTPException(400,"Invalid PDF")
@app.get("/")
def root(): return {"service":"Digital Saathi Processing API","status":"ok","docs":"/docs"}
@app.get("/health")
def health(): return {"status":"ok","engines":{x:bool(shutil.which(x)) for x in ["libreoffice","tesseract","ocrmypdf","qpdf"]},"providers":{"ai":bool(os.getenv("OPENAI_API_KEY")),"translation":bool(os.getenv("LIBRETRANSLATE_URL"))}}
@app.post("/convert/pdf-to-docx")
async def to_docx(file:UploadFile=File(...)):
 p,n=await save(file); pdf(p)
 work=Path(tempfile.mkdtemp(prefix="docx-",dir=TMP))
 final=work/"converted.docx"
 try:
  make_word2007_docx(p,final)
  if not final.exists() or final.stat().st_size<500: raise HTTPException(422,"DOCX generation failed")
  return FileResponse(str(final),filename=Path(n).stem+".docx",media_type="application/vnd.openxmlformats-officedocument.wordprocessingml.document",background=BackgroundTask(shutil.rmtree,work,ignore_errors=True))
 except:
  shutil.rmtree(work,ignore_errors=True)
  raise
 finally: rm(p)
@app.post("/convert/pdf-to-xlsx")
async def to_xlsx(file:UploadFile=File(...)):
 p,n=await save(file); pdf(p); o=str(TMP/(Path(p).stem+".xlsx"))
 try:
  w=Workbook(); s=w.active
  with pdfplumber.open(p) as d:
   row=1
   for i,page in enumerate(d.pages,1):
    s.cell(row,1,f"Page {i}"); row+=1
    for table in page.extract_tables() or []:
     for line in table:
      for col,v in enumerate(line,1): s.cell(row,col,v)
      row+=1
  w.save(o); return send(o,Path(n).stem+".xlsx","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
 finally: rm(p)
@app.post("/convert/office-to-pdf")
async def office_to_pdf(file:UploadFile=File(...)):
 p,n=await save(file); od=TMP/(Path(p).stem+"-out"); od.mkdir(exist_ok=True)
 try:
  cmd(["libreoffice","--headless","--convert-to","pdf","--outdir",str(od),p]); o=od/(Path(p).stem+".pdf")
  if not o.exists(): raise HTTPException(422,"Office conversion failed")
  return send(str(o),Path(n).stem+".pdf","application/pdf")
 finally: rm(p)
@app.post("/security/protect")
async def protect(file:UploadFile=File(...),password:str=Form(...)):
 if len(password)<6: raise HTTPException(400,"Password must have 6+ characters")
 p,n=await save(file); o=str(TMP/(Path(p).stem+"-protected.pdf"))
 try:
  with pikepdf.open(p) as d: d.save(o,encryption=pikepdf.Encryption(owner=password,user=password,R=6))
  return send(o,Path(n).stem+"-protected.pdf","application/pdf")
 finally: rm(p)
@app.post("/security/unlock")
async def unlock(file:UploadFile=File(...),password:str=Form(...)):
 p,n=await save(file); o=str(TMP/(Path(p).stem+"-unlocked.pdf"))
 try:
  with pikepdf.open(p,password=password) as d: d.save(o)
  return send(o,Path(n).stem+"-unlocked.pdf","application/pdf")
 except pikepdf.PasswordError: raise HTTPException(401,"Incorrect password")
 finally: rm(p)
@app.post("/repair")
async def repair(file:UploadFile=File(...)):
 p,n=await save(file); o=str(TMP/(Path(p).stem+"-repaired.pdf"))
 try: cmd(["qpdf","--warning-exit-0",p,o]); return send(o,Path(n).stem+"-repaired.pdf","application/pdf")
 finally: rm(p)
@app.post("/ocr")
async def ocr(file:UploadFile=File(...),language:str=Form("eng+hin")):
 if language not in ["eng","hin","eng+hin"]: raise HTTPException(400,"Supported languages: eng, hin, eng+hin")
 p,n=await save(file); pdf(p); o=str(TMP/(Path(p).stem+"-ocr.pdf"))
 try: cmd(["ocrmypdf","--skip-text","--deskew","--rotate-pages","-l",language,p,o]); return send(o,Path(n).stem+"-searchable.pdf","application/pdf")
 finally: rm(p)
@app.post("/redact")
async def redact(file:UploadFile=File(...),rectangles_json:str=Form(...)):
 p,n=await save(file); pdf(p); o=str(TMP/(Path(p).stem+"-redacted.pdf"))
 try:
  try: specs=json.loads(rectangles_json)
  except: raise HTTPException(400,"Invalid rectangles_json")
  if not isinstance(specs,list) or not specs: raise HTTPException(400,"Add at least one rectangle")
  d=fitz.open(p)
  for x in specs:
   i=int(x["page"])-1
   if i<0 or i>=len(d): raise HTTPException(400,"Invalid page")
   r=fitz.Rect(float(x["x0"]),float(x["y0"]),float(x["x1"]),float(x["y1"]))
   if not r.is_valid or r.is_empty: raise HTTPException(400,"Invalid rectangle")
   d[i].add_redact_annot(r,fill=(0,0,0))
  for pg in d: pg.apply_redactions(images=2,graphics=1,text=0)
  d.save(o,garbage=4,deflate=True,clean=True); d.close()
  return send(o,Path(n).stem+"-redacted.pdf","application/pdf")
 finally: rm(p)
@app.post("/compare")
async def compare_pdfs(file_a:UploadFile=File(...),file_b:UploadFile=File(...)):
 import difflib
 pa,na=await save(file_a); pb,nb=await save(file_b)
 out=str(TMP/(Path(pa).stem+"-comparison.txt"))
 try:
  pdf(pa); pdf(pb)
  da=fitz.open(pa); db=fitz.open(pb)
  a=[page.get_text("text").splitlines() for page in da]
  b=[page.get_text("text").splitlines() for page in db]
  da.close(); db.close()
  lines=["DIGITAL SAATHI TOOLS - PDF COMPARISON",na+"  VS  "+nb,""]
  maxpages=max(len(a),len(b))
  for i in range(maxpages):
   aa=a[i] if i<len(a) else []
   bb=b[i] if i<len(b) else []
   if aa!=bb:
    lines += ["===== PAGE "+str(i+1)+" ====="]
    lines += list(difflib.unified_diff(aa,bb,fromfile="Original",tofile="Compared",lineterm=""))
  if len(a)!=len(b): lines.append("Page count differs: "+str(len(a))+" vs "+str(len(b)))
  if len(lines)==3: lines.append("No selectable-text differences found. Image-only or visual differences are not detected.")
  Path(out).write_text("\n".join(lines),encoding="utf-8")
  return send(out,"pdf-comparison.txt","text/plain; charset=utf-8")
 finally:
  rm(pa); rm(pb)
@app.post("/compress")
async def compress(file:UploadFile=File(...)):
 p,n=await save(file); pdf(p); o=str(TMP/(Path(p).stem+"-compressed.pdf"))
 try:
  with pikepdf.open(p) as d: d.save(o,compress_streams=True,object_stream_mode=pikepdf.ObjectStreamMode.generate,recompress_flate=True)
  return send(o,Path(n).stem+"-compressed.pdf","application/pdf")
 finally: rm(p)
@app.post("/ai/summary")
async def ai_summary(file:UploadFile=File(...),language:str=Form("Hindi")):
 key=os.getenv("OPENAI_API_KEY")
 if not key: raise HTTPException(503,"AI provider not configured on server")
 p,n=await save(file); pdf(p)
 try:
  d=fitz.open(p); txt="\n".join(x.get_text() for x in d); d.close()
  if not txt.strip(): raise HTTPException(422,"No text found; run OCR first")
  body={"model":os.getenv("OPENAI_MODEL","gpt-4o-mini"),"messages":[{"role":"system","content":"Summarize faithfully; do not invent facts."},{"role":"user","content":"Summarize in "+language+":\n"+txt[:60000]}]}
  r=requests.post(os.getenv("OPENAI_BASE_URL","https://api.openai.com/v1")+"/chat/completions",headers={"Authorization":"Bearer "+key},json=body,timeout=90)
  if not r.ok: raise HTTPException(502,"AI provider error")
  return PlainTextResponse(r.json()["choices"][0]["message"]["content"])
 finally: rm(p)
@app.post("/translate")
async def translate(text:str=Form(...),target:str=Form("hi")):
 url=os.getenv("LIBRETRANSLATE_URL")
 if not url: raise HTTPException(503,"Translation provider not configured")
 r=requests.post(url.rstrip("/")+"/translate",data={"q":text[:20000],"source":"auto","target":target,"format":"text"},timeout=90)
 if not r.ok: raise HTTPException(502,"Translation provider error")
 return PlainTextResponse(r.json().get("translatedText",""))
