package com.bel.minio.util;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Enforces a 1MB size limit on all multipart upload endpoints EXCEPT
 * the bucket ZIP upload endpoints (/{bucket}/uploadZip and /{bucket}/uploadZipStream),
 * which allow up to 50GB to support exam-archive imports. The streaming endpoint
 * commonly arrives with chunked encoding (contentLength = -1) and bypasses this
 * size check entirely; the cap below only triggers when a Content-Length header
 * is present.
 *
 * This filter runs before Spring's multipart resolver to intercept oversized
 * requests early.
 */
@Component
@Order(1)
public class FileSizeValidationFilter extends OncePerRequestFilter {

    private static final long MAX_SIZE_REGULAR_BYTES = 1024L * 1024L;            // 1 MB
    private static final long MAX_SIZE_ZIP_UPLOAD_BYTES = 50L * 1024 * 1024 * 1024; // 50 GB

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String uri = request.getRequestURI();
        long contentLength = request.getContentLengthLong();

        boolean isZipUpload = uri.matches(".*/[^/]+/uploadZip(Stream)?$");

        if (contentLength > 0) {
            if (isZipUpload && contentLength > MAX_SIZE_ZIP_UPLOAD_BYTES) {
                rejectWithError(response,
                        "ZIP_TOO_LARGE",
                        "ZIP file size exceeds the allowed limit of 50GB.");
                return;
            }

            if (!isZipUpload && contentLength > MAX_SIZE_REGULAR_BYTES) {
                rejectWithError(response,
                        "FILE_TOO_LARGE",
                        "File size exceeds the allowed limit of 1MB.");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private void rejectWithError(HttpServletResponse response,
                                  String code,
                                  String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                String.format("{\"code\":\"%s\",\"message\":\"%s\"}", code, message)
        );
    }
}
