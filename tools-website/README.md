# Digital Saathi Tools

Static GitHub Pages frontend for the Digital Saathi Tools project. Browser-side PDF operations run locally where practical; advanced conversions use the FastAPI service in `tools-backend/`.

## Browser tools
- Merge, split, extract, remove, reorder, reverse and duplicate pages; add blank page; rotate.
- JPG/PNG to PDF; PDF to JPG ZIP.
- Watermark, page numbers, crop, PDF metadata, selectable-text extraction.
- Browser quick summary (extractive, not AI).

## Backend tools
- PDF to Word (pdf2docx conversion, followed by Word 2007 compatibility cleanup).
- PDF to Excel table extraction; Office to PDF.
- Hindi/English OCR to searchable PDF.
- PDF protect/unlock; QPDF repair; redaction by supplied page rectangles.
- PDF text comparison report; AI summary; translation; lossless/structural PDF compression.

## Deployment
- Frontend: GitHub Pages from the `tools-website/` folder (or publish the folder contents as the Pages artifact).
- Backend: Render Docker service using the root `render.yaml`; health endpoint is `/health`.
- Set the frontend Backend Server URL to the Render service origin, e.g. `https://digital-saathi-w5h5.onrender.com`.

## Required optional provider configuration
- AI Summary requires Render environment variable `OPENAI_API_KEY`; optionally set `OPENAI_MODEL` and `OPENAI_BASE_URL`.
- Translation requires `LIBRETRANSLATE_URL` pointing to a trusted LibreTranslate instance.
- These services intentionally return a clear unavailable response if their provider is not configured. Never put API secrets in frontend JavaScript.

## Word compatibility
PDF-to-Word output is generated with pdf2docx. The backend removes Word 2010-only extension metadata and maps logical `start/end` table margins to Word 2007 `left/right` margins. The DOCX package and XML are validated before download. This improves Word 2007 compatibility, but PDF conversion cannot guarantee pixel-perfect layout for every source PDF; complex scanned pages should be OCRed first.

## Known limitations / release checks
- PDF-to-Word may need layout adjustment for complex tables, multi-column pages, fonts, forms and scanned PDFs. It is not a pixel-perfect reconstruction.
- PDF-to-Excel extracts detected tables; complex or scanned tables need OCR/manual review.
- Compare PDF compares selectable text and page counts; it does not perform pixel-level image comparison.
- Redaction uses permanent PDF redaction annotations based on rectangle coordinates; it needs a proper visual selection interface before being advertised as a consumer-ready one-click tool.
- AI summary and translation require separately configured providers and may incur provider costs.
- Render free instances can sleep and have limited CPU/RAM and temporary storage. Do not use this free deployment for confidential or high-volume documents without an appropriate privacy, security, retention and capacity review.
- Run functional tests for every advertised tool on real PDFs, Office files and mobile browsers before public launch.
