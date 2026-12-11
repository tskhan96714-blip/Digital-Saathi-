# Digital Saathi Processing Backend
Docker-based API source. It is not live until deployed to a Docker host.

## Local run
```bash
docker build -t digital-saathi-backend .
docker run --rm -p 8000:8000 -e CORS_ORIGINS="https://YOUR_GITHUB_PAGES_ORIGIN" digital-saathi-backend
```
Open /docs and /health.

## Real server endpoints
- /convert/pdf-to-docx (pdf2docx; complex layout may vary)
- /convert/pdf-to-xlsx (extracts detected tables; not guaranteed for every PDF)
- /convert/office-to-pdf (LibreOffice)
- /security/protect and /security/unlock (AES PDF encryption/decryption)
- /repair (qpdf rewrite/repair)
- /ocr (OCRmyPDF + Hindi/English Tesseract)
- /redact (permanent PyMuPDF redaction; POST rectangles_json as [{"page":1,"x0":40,"y0":50,"x1":180,"y1":90}] in PDF points)
- /compress (lossless stream/object optimization where possible)
- /ai/summary (requires server-side OPENAI_API_KEY; paid provider may cost money)
- /translate (requires LIBRETRANSLATE_URL)

GitHub Pages is static hosting and cannot run this API. Deployment needs a Docker-capable host, adequate memory and disk, HTTPS, rate limits and monitoring. Free hosts may sleep or impose limits; zero-cost always-on processing is not guaranteed. Set CORS_ORIGINS to the exact site origin. Never place provider keys in frontend code. Temporary uploads are deleted after the response. Validate output and test before production use.


## Render free deployment
The repository root includes `render.yaml`. In Render, create a new Blueprint and connect this repository. The free instance sleeps after 15 minutes idle, may restart, and has 512 MB RAM; OCR and LibreOffice can exceed this limit. Treat this as a demo only, not reliable production hosting. After deployment, copy the HTTPS service URL into the Backend Server URL field on the website. Do not upload confidential documents until security and load testing are complete.
