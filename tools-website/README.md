# Digital Saathi Tools

Static GitHub Pages frontend. Browser tools process files locally where possible.

## Browser tools
Merge, Split, Extract, Remove Pages, Reorder, Reverse, Duplicate Pages, Add Blank Page, Rotate, JPG/PNG to PDF, PDF to JPG ZIP, lossy raster compression, Watermark, Page Numbers, Crop, Metadata, selectable-text extraction, Hindi/English OCR (Tesseract.js), text-based DOCX export, and extractive quick summary.

## Important limits
- OCR downloads Tesseract and Hindi/English language data from public CDNs; first run needs internet and may be slow.
- PDF to Word creates a simple text-based DOCX; it does not preserve complex layout, tables, or images.
- Compress PDF rasterizes pages and is lossy; output may occasionally be larger.
- PDF to Excel, Office to PDF, password encryption/decryption, robust repair, secure redaction, visual comparison, AI summary and translation require a trusted backend or external API. They remain disabled until integrated and tested.
- GitHub Pages is static hosting; it cannot run LibreOffice, QPDF, OCRmyPDF or server-side AI.
- Do not upload sensitive documents to third-party OCR services. This frontend does not upload the selected file to our own server.
