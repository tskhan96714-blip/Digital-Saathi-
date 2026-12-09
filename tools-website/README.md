# Digital Saathi Tools (Web)

This is a separate web product inside the existing Android repository. It does not modify the Android app.

## Current stage
- Static frontend intended for GitHub Pages.
- Browser-side PDF tools are implemented where the browser can safely process files.
- Server-dependent tools are shown as planned/integration-required until a real backend is deployed and tested.
- No API keys or uploaded documents are stored by this static site.

## Deploy frontend for free
1. In GitHub open Settings → Pages.
2. Under Build and deployment choose GitHub Actions.
3. The workflow at .github/workflows/digital-saathi-tools-pages.yml deploys only this folder.
4. The public URL appears in Settings → Pages after the first successful workflow.

## Important limitations
GitHub Pages serves static files only. It cannot run LibreOffice, Tesseract, OCRmyPDF, QPDF, or AI models on the server. Office conversion, OCR of PDFs, repair, password operations, redaction, and AI features need a separate processing backend. Do not enter secrets into this frontend.

## Next backend stage
Use a separately hosted container service with LibreOffice, Tesseract (Hindi + English), OCRmyPDF, qpdf, and a Python API. A zero-cost always-on server is not guaranteed; free compute is usually limited or sleeps.
