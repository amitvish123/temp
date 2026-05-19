package org.bel.reports.helper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Handles conversion of raw image bytes (jpg/png/gif/bmp/tiff)
 * into a single JasperPrint page using the image_wrapper.jrxml template.
 *
 * Page dimensions are LANDSCAPE to match exam_objections_report_studio.jrxml:
 *   pageWidth=842, pageHeight=595
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AttachmentImageHelper {

    // Page dimensions matching your JRXML landscape orientation
    // pageWidth=842, pageHeight=595, margins=20 each side
    // Usable area: width=802, height=555
    private static final int PAGE_WIDTH  = 842;
    private static final int PAGE_HEIGHT = 595;

    private static final java.util.Set<String> IMAGE_MIME_TYPES = java.util.Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/gif",
            "image/bmp", "image/tiff", "image/tif", "image/webp"
    );

    private static final java.util.Set<String> IMAGE_EXTENSIONS = java.util.Set.of(
            "jpg", "jpeg", "png", "gif", "bmp", "tiff", "tif", "webp"
    );

    /**
     * Converts raw image bytes into a JasperPrint (single page).
     *
     * @param imageBytes       raw bytes of the image file
     * @param imageWrapperReport pre-compiled image_wrapper JasperReport (injected from ReportsService)
     * @return JasperPrint with exactly one page containing the image
     */
    public JasperPrint toJasperPrint(byte[] imageBytes, JasperReport imageWrapperReport)
            throws Exception {

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));

        if (image == null) {
            throw new IllegalArgumentException(
                    "Could not decode image bytes — unsupported or corrupt image format");
        }

        Map<String, Object> params = new HashMap<>();
        params.put("ATTACHMENT_IMAGE",    image);
        params.put("PAGE_WIDTH",          PAGE_WIDTH);
        params.put("PAGE_HEIGHT",         PAGE_HEIGHT);
        params.put("PLACEHOLDER_MESSAGE", "");   // not a placeholder

        return JasperFillManager.fillReport(imageWrapperReport, params, new JREmptyDataSource());
    }

    /**
     * Generates a placeholder JasperPrint page (no image) with a descriptive message.
     * Used when a file download fails or content is unreadable.
     *
     * @param message            text to display on the placeholder page
     * @param imageWrapperReport pre-compiled image_wrapper JasperReport
     * @return JasperPrint with one placeholder page
     */
    public JasperPrint toPlaceholderPrint(String message, JasperReport imageWrapperReport)
            throws JRException {

        Map<String, Object> params = new HashMap<>();
        params.put("ATTACHMENT_IMAGE",    null);
        params.put("PAGE_WIDTH",          PAGE_WIDTH);
        params.put("PAGE_HEIGHT",         PAGE_HEIGHT);
        params.put("PLACEHOLDER_MESSAGE", message != null ? message : "[ Attachment not available ]");

        return JasperFillManager.fillReport(imageWrapperReport, params, new JREmptyDataSource());
    }

    /**
     * Checks if a MIME type corresponds to a supported image type.
     */
    public boolean isImageMimeType(String mimeType) {
        if (mimeType == null) return false;
        return IMAGE_MIME_TYPES.contains(mimeType.toLowerCase().trim());
    }

    /**
     * Checks if a file extension corresponds to a supported image type.
     */
    public boolean isImageExtension(String extension) {
        if (extension == null) return false;
        return IMAGE_EXTENSIONS.contains(extension.toLowerCase().trim());
    }

    /**
     * Resolves the effective file type from fileType field or fileName fallback.
     * Returns lowercase extension string (e.g. "jpg", "pdf") or "unknown".
     */
    public String resolveFileType(String fileType, String fileName) {
        // Prefer fileType field if present
        if (fileType != null && !fileType.isBlank()) {
            String normalized = fileType.toLowerCase().trim();
            // Handle MIME types like "image/jpeg" → extract subtype
            if (normalized.contains("/")) {
                String subType = normalized.split("/")[1].replace("jpeg", "jpg");
                return subType;
            }
            return normalized;
        }

        // Fallback: derive from filename extension
        if (fileName != null) {
            String lower = fileName.toLowerCase();
            int dot = lower.lastIndexOf('.');
            if (dot >= 0 && dot < lower.length() - 1) {
                return lower.substring(dot + 1);
            }
        }

        return "unknown";
    }
}