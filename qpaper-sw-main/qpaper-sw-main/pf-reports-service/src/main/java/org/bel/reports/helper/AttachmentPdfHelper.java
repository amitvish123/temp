package org.bel.reports.helper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimplePdfExporterConfiguration;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;
import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles two PDF-related responsibilities:
 *
 *  1. Converting each page of a PDF attachment into a JasperPrint page
 *     (PDF → BufferedImage per page → imageWrapperReport fill)
 *
 *  2. Merging multiple exported chunk PDFs into one final PDF
 *     (used only in the chunked path for large N records)
 *
 * Page dimensions are LANDSCAPE to match exam_objections_report_studio.jrxml:
 *   pageWidth=842, pageHeight=595
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AttachmentPdfHelper {

    // Page dimensions matching your JRXML landscape orientation
    private static final int PAGE_WIDTH  = 842;
    private static final int PAGE_HEIGHT = 595;

    /**
     * DPI for PDF→image rendering.
     *
     * 150 DPI  → ~500 KB/page,  good readability for A4 text
     * 200 DPI  → ~900 KB/page,  better for small-font documents
     * 300 DPI  → ~2   MB/page,  print-quality (use only if page count is small)
     *
     * Change via application.properties: report.pdf.render.dpi=150
     */
    @Value("${report.pdf.render.dpi:150}")
    private float renderDpi;

    // =========================================================
    // PDF ATTACHMENT → JASPER PAGES
    // =========================================================

    /**
     * Converts every page of a PDF attachment into individual JasperPrint objects.
     * Each JasperPrint contains exactly one page (one PDF page rendered as image).
     *
     * The caller appends each returned JasperPrint's pages to the master.
     *
     * @param pdfBytes           raw bytes of the PDF attachment
     * @param imageWrapperReport pre-compiled image_wrapper JasperReport
     * @return list of JasperPrint, one per PDF page
     */
    public List<JasperPrint> toJasperPrintPages(byte[] pdfBytes, JasperReport imageWrapperReport)
            throws Exception {

        List<JasperPrint> pages = new ArrayList<>();

        try (PDDocument pdfDoc = Loader.loadPDF(pdfBytes)) {
            int pageCount = pdfDoc.getNumberOfPages();
            log.debug("Converting PDF attachment: {} pages at {} DPI", pageCount, renderDpi);

            PDFRenderer renderer = new PDFRenderer(pdfDoc);

            for (int pageIndex = 0; pageIndex < pageCount; pageIndex++) {
                // RGB is sufficient for most documents; use ARGB only if transparency needed
                BufferedImage image = renderer.renderImageWithDPI(pageIndex, renderDpi, ImageType.RGB);

                Map<String, Object> params = new HashMap<>();
                params.put("ATTACHMENT_IMAGE",    image);
                params.put("PAGE_WIDTH",          PAGE_WIDTH);
                params.put("PAGE_HEIGHT",         PAGE_HEIGHT);
                params.put("PLACEHOLDER_MESSAGE", "");

                JasperPrint filled = JasperFillManager.fillReport(
                        imageWrapperReport, params, new JREmptyDataSource());

                pages.add(filled);
            }
        }

        return pages;
    }

    // =========================================================
    // JASPERPRINT → TEMP FILE  (used in chunked path)
    // =========================================================

    /**
     * Exports a JasperPrint to a temporary file on disk.
     * Used in the chunked path to avoid holding all pages in heap simultaneously.
     *
     * @param jasperPrint the assembled chunk JasperPrint
     * @param chunkIndex  index for temp file naming (for logging)
     * @return temp File on disk (caller is responsible for deletion)
     */
    public File exportChunkToTempFile(JasperPrint jasperPrint, int chunkIndex)
            throws JRException, IOException {

        File tempFile = File.createTempFile("objections_chunk_" + chunkIndex + "_", ".pdf");
        log.debug("Exporting chunk {} to temp file: {}", chunkIndex, tempFile.getAbsolutePath());

        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            JRPdfExporter exporter = buildExporter();
            exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(fos));
            exporter.exportReport();
        }

        log.debug("Chunk {} written: {} bytes", chunkIndex, tempFile.length());
        return tempFile;
    }

    // =========================================================
    // MERGE CHUNK PDFs → FINAL PDF  (used in chunked path)
    // =========================================================

    /**
     * Merges a list of chunk PDF files into one final PDF byte array.
     * Uses PDFBox PDFMergerUtility — preserves page order exactly.
     *
     * Temp files are NOT deleted here; caller handles cleanup in finally block.
     *
     * @param chunkFiles ordered list of chunk PDF files to merge
     * @return merged PDF as byte array
     */
    public byte[] mergeChunkFiles(List<File> chunkFiles) throws Exception {
        log.info("Merging {} chunk PDF files into final output...", chunkFiles.size());

        PDFMergerUtility merger = new PDFMergerUtility();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        merger.setDestinationStream(out);

        for (File chunkFile : chunkFiles) {
            merger.addSource(chunkFile);
        }

        // PDFBox 3.x: mergeDocuments() takes no argument (MemoryUsageSetting removed)
        merger.mergeDocuments(null);

        log.info("Merge complete. Final PDF size: {} bytes", out.size());
        return out.toByteArray();
    }

    // =========================================================
    // EXPORT HELPER  (also used by ReportsService for in-memory path)
    // =========================================================

    /**
     * Exports a JasperPrint directly to a byte array.
     * Used for the in-memory (small N) path.
     *
     * @param jasperPrint the fully assembled master JasperPrint
     * @return PDF bytes
     */
    public byte[] exportToBytes(JasperPrint jasperPrint) throws JRException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        JRPdfExporter exporter = buildExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(out));
        exporter.exportReport();
        return out.toByteArray();
    }

    // =========================================================
    // PRIVATE: BUILD EXPORTER WITH STANDARD CONFIG
    // =========================================================

    private JRPdfExporter buildExporter() {
        JRPdfExporter exporter = new JRPdfExporter();

        SimplePdfExporterConfiguration config = new SimplePdfExporterConfiguration();
        config.setCompressed(true);                  // 30–60% output size reduction
        config.setCreatingBatchModeBookmarks(true);  // bookmarks in merged PDF

        exporter.setConfiguration(config);
        return exporter;
    }
}