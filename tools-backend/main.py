import os,tempfile,subprocess,shutil,json,zipfile,re\nimport xml.etree.ElementTree as ET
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
def force_word2007_compat(docx_path):
 # Word 2007 is Office 12. LibreOffice writes compatibilityMode=15
 # (Word 2013); downgrade the setting and remove Word-2013-only flags.
 src=Path(docx_path); tmp=src.with_suffix(".word2007.tmp")
 try:
  with zipfile.ZipFile(src,"r") as zin, zipfile.ZipFile(tmp,"w",zipfile.ZIP_DEFLATED) as zout:
   for item in zin.infolist():
    data=zin.read(item.filename)
    if item.filename=="word/settings.xml":
     xml=data.decode("utf-8")
     xml=re.sub(r'(<w:compatSetting\b(?=[^>]*\bw:name="compatibilityMode")[^>]*\bw:val=")15(")',r'\g<1>12\2',xml)
     xml=re.sub(r'<w:compatSetting\b(?=[^>]*\bw:name="(?:useWord2013TrackBottomHyphenation|allowHyphenationAtTrackBottom)")[^>]*/>','',xml)
     data=xml.encode("utf-8")
    zout.writestr(item,data)
  os.replace(tmp,src)
 except Exception:
  rm(str(tmp))
  raise
def validate_docx_package(docx_path):
 # Validate the DOCX ZIP package and every XML part before offering it.
 try:
  with zipfile.ZipFile(docx_path,"r") as z:
   bad=z.testzip()
   if bad: raise ValueError("Corrupt DOCX package entry: "+bad)
   names=set(z.namelist())
   required={"[Content_Types].xml","_rels/.rels","word/document.xml","word/_rels/document.xml.rels"}
   if not required.issubset(names): raise ValueError("Required DOCX package parts are missing")
   for name in names:
    if name.endswith((".xml",".rels")):
     ET.fromstring(z.read(name))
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
def health(): return {"status":"ok","engines":{x:bool(shutil.which(x)) for x in ["libreoffice","tesseract","ocrmypdf","qpdf"]}}
@app.post("/convert/pdf-to-docx")
async def to_docx(file:UploadFile=File(...)):
 p,n=await save(file); pdf(p)
 work=Path(tempfile.mkdtemp(prefix="docx-",dir=TMP))
 raw=work/"source.docx"; odtdir=work/"odt"; outdir=work/"out"
 odtdir.mkdir(); outdir.mkdir()
 odt=odtdir/"source.odt"; final=outdir/"source.docx"
 profile="file:///tmp/lo-docx-"+work.name
 try:
  c=Converter(p); c.convert(str(raw)); c.close()
  # Force a real LibreOffice round-trip through ODT; a DOCX-to-DOCX
  # conversion can be treated as a no-op by LibreOffice.
  cmd(["libreoffice","-env:UserInstallation="+profile,"--headless","--convert-to","odt","--outdir",str(odtdir),str(raw)])
  if not odt.exists(): raise HTTPException(422,"DOCX intermediate conversion failed")
  cmd(["libreoffice","-env:UserInstallation="+profile,"--headless","--convert-to","docx:Office Open XML Text","--outdir",str(outdir),str(odt)])
  if not final.exists() or final.stat().st_size<500: raise HTTPException(422,"Final DOCX generation failed")
  force_word2007_compat(final)
  validate_docx_package(final)
  return FileResponse(str(final),filename=Path(n).stem+".docx",media_type="application/vnd.openxmlformats-officedocument.wordprocessingml.document",background=BackgroundTask(shutil.rmtree,work,ignore_errors=True))
 except:
  shutil.rmtree(work,ignore_errors=True)
  raise
 finally:
  rm(p)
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
