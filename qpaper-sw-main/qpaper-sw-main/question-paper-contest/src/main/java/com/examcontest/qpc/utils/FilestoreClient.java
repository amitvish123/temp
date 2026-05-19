package com.examcontest.qpc.utils;

import com.examcontest.qpc.dto.export.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import java.util.function.LongConsumer;

@Component
@Slf4j
public class FilestoreClient {

    @Value("${pf.filestore.host}")
    private String filestoreHost;

    @Value("${pf.filestore.ctx}")
    private String filestoreCtx;

    // Stream the request body instead of buffering it in heap. With the default
    // RestTemplate (bufferRequestBody=true), streamUploadZip would accumulate the
    // entire inner files-zip in memory before sending — fine for small payloads,
    // but causes OutOfMemoryError once the inner zip exceeds free heap. Disabling
    // buffering switches the upload to chunked transfer encoding so bytes flow
    // straight to the socket as they're read.
    private final RestTemplate restTemplate;

    public FilestoreClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setBufferRequestBody(false);
        factory.setOutputStreaming(true);
        factory.setReadTimeout(0);      // no read timeout — bucket streaming can take minutes for large exports
        factory.setConnectTimeout(10_000); // 10 s connect timeout
        this.restTemplate = new RestTemplate(factory);
    }

    /**
     * Calls GET /filestore/{bucket}/downloadAll on the filestore service and returns
     * the raw ZIP bytes. Returns null if the bucket does not exist or is unreachable,
     * so the caller can decide whether to skip the files section gracefully.
     *
     * @param bucketName MinIO bucket name (should be lower-cased, matches examIdentifier)
     * @return ZIP bytes, or null if unavailable
     */
    public byte[] downloadBucketAsZip(String bucketName) {
        return downloadBucketAsZip(bucketName, null, null);
    }

    /**
     * Same as {@link #downloadBucketAsZip(String)} but optionally filters files by date range
     * (filestore filters by object last-modified date). If both fromDate and toDate are null/blank,
     * exports all files; otherwise only files within the range are included.
     *
     * @param bucketName MinIO bucket name
     * @param fromDate   optional ISO-8601 date/datetime (e.g. 2024-01-02 or 2024-01-02T00:00:00), or null
     * @param toDate     optional ISO-8601 date/datetime, or null
     * @return ZIP bytes, or null if unavailable
     */
    public byte[] downloadBucketAsZip(String bucketName, String fromDate, String toDate) {
        String baseUrl = filestoreHost + filestoreCtx + "filestore/" + bucketName + "/downloadAll";
        String url = baseUrl;
        if ((fromDate != null && !fromDate.isBlank()) || (toDate != null && !toDate.isBlank())) {
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(baseUrl);
            if (fromDate != null && !fromDate.isBlank()) builder.queryParam("fromDate", fromDate.trim());
            if (toDate != null && !toDate.isBlank()) builder.queryParam("toDate", toDate.trim());
            url = builder.build().toUriString();
        }
        log.info("Fetching bucket ZIP from filestore: {}", url);
        try {
            ResponseEntity<byte[]> response = restTemplate.getForEntity(url, byte[].class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                log.info("Bucket '{}' downloaded successfully ({} bytes)", bucketName, response.getBody().length);
                return response.getBody();
            }
            log.warn("Filestore returned no body for bucket '{}'", bucketName);
            return null;
        } catch (HttpClientErrorException.NotFound e) {
            log.warn("Bucket '{}' not found in filestore — files section will be skipped", bucketName);
            return null;
        } catch (Exception e) {
            log.warn("Could not reach filestore for bucket '{}': {} — files section will be skipped",
                    bucketName, e.getMessage());
            return null;
        }
    }

    /**
     * Asks filestore for the total byte size and object count in the bucket
     * (with the same date filter as /downloadAll). Returns {0, 0} when the
     * bucket is missing or the call fails — callers use this purely to size
     * progress bars, so a zero result means "show indeterminate progress".
     *
     * @return long[] { totalBytes, fileCount }
     */
    public long[] getBucketSize(String bucketName, String fromDate, String toDate) {
        String baseUrl = filestoreHost + filestoreCtx + "filestore/" + bucketName + "/size";
        String url = baseUrl;
        if ((fromDate != null && !fromDate.isBlank()) || (toDate != null && !toDate.isBlank())) {
            UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(baseUrl);
            if (fromDate != null && !fromDate.isBlank()) builder.queryParam("fromDate", fromDate.trim());
            if (toDate != null && !toDate.isBlank()) builder.queryParam("toDate", toDate.trim());
            url = builder.build().toUriString();
        }
        try {
            ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<?, ?> body = response.getBody();
                long bytes = body.get("totalBytes") instanceof Number ? ((Number) body.get("totalBytes")).longValue() : 0L;
                long count = body.get("fileCount") instanceof Number ? ((Number) body.get("fileCount")).longValue() : 0L;
                return new long[] { bytes, count };
            }
        } catch (Exception e) {
            log.warn("Could not fetch bucket size for '{}': {}", bucketName, e.getMessage());
        }
        return new long[] { 0L, 0L };
    }

    /**
     * Streams the bucket ZIP from filestore directly into the given OutputStream.
     * Heap usage stays bounded by StreamUtils' 8 KB buffer regardless of bucket size.
     * Returns true if a 2xx body was streamed, false if the bucket was missing or
     * the filestore was unreachable (so the caller can decide whether to skip
     * the entry, matching the lenient behaviour of {@link #downloadBucketAsZip}).
     *
     * Note: the {@code sink} is NOT closed by this method.
     */
    public boolean streamBucketDownload(String bucketName, String fromDate, String toDate, OutputStream sink) {
        return streamBucketDownload(bucketName, fromDate, toDate, sink, null, null);
    }

    public boolean streamBucketDownload(String bucketName, String fromDate, String toDate,
                                         OutputStream sink, LongConsumer onProgress) {
        return streamBucketDownload(bucketName, fromDate, toDate, sink, onProgress, null);
    }

    /**
     * Streams the bucket ZIP from filestore with byte-level progress tracking.
     *
     * @param onProgress      called with cumulative bytes read on every buffer flush
     * @param onContentLength called once with the response Content-Length before streaming
     *                        starts — lets the caller correct the progress denominator to
     *                        the actual ZIP size rather than the raw MinIO byte total from
     *                        getBucketSize (which can differ when files are stored compressed).
     *                        Not called if the response uses chunked encoding (Content-Length = -1).
     */
    public boolean streamBucketDownload(String bucketName, String fromDate, String toDate,
                                         OutputStream sink, LongConsumer onProgress,
                                         LongConsumer onContentLength) {
        String url = buildDownloadUrl(bucketName, fromDate, toDate);
        log.info("Streaming bucket from filestore: {}", url);
        try {
            Boolean ok = restTemplate.execute(url, HttpMethod.GET,
                    req -> { },
                    resp -> {
                        if (!resp.getStatusCode().is2xxSuccessful()) {
                            log.warn("Filestore returned {} for bucket '{}'", resp.getStatusCode(), bucketName);
                            return false;
                        }
                        long contentLength = resp.getHeaders().getContentLength();
                        if (onContentLength != null && contentLength > 0) {
                            log.info("Filestore Content-Length for bucket '{}': {} bytes", bucketName, contentLength);
                            onContentLength.accept(contentLength);
                        }
                        InputStream body = onProgress != null
                                ? new CountingInputStream(resp.getBody(), onProgress)
                                : resp.getBody();
                        StreamUtils.copy(body, sink);
                        return true;
                    });
            return Boolean.TRUE.equals(ok);
        } catch (HttpClientErrorException.NotFound e) {
            log.warn("Bucket '{}' not found in filestore — files section will be skipped", bucketName);
            return false;
        } catch (Exception e) {
            log.warn("Could not stream filestore bucket '{}': {} — files section will be skipped",
                    bucketName, e.getMessage());
            return false;
        }
    }

    private String buildDownloadUrl(String bucketName, String fromDate, String toDate) {
        String baseUrl = filestoreHost + filestoreCtx + "filestore/" + bucketName + "/downloadAll";
        if ((fromDate == null || fromDate.isBlank()) && (toDate == null || toDate.isBlank())) {
            return baseUrl;
        }
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(baseUrl);
        if (fromDate != null && !fromDate.isBlank()) builder.queryParam("fromDate", fromDate.trim());
        if (toDate != null && !toDate.isBlank()) builder.queryParam("toDate", toDate.trim());
        return builder.build().toUriString();
    }

    /**
     * Uploads a password-protected files ZIP to the given MinIO bucket via the filestore service.
     * Calls POST /filestore/{bucket}/uploadZip (multipart/form-data, part name "file").
     *
     * @param zipBytes   the ZIP bytes to upload (already AES-256 encrypted by the filestore service)
     * @param bucketName target MinIO bucket (= examIdentifier lower-cased)
     * @return number of files extracted and stored, or 0 on failure
     */
    public int uploadZipToBucket(byte[] zipBytes, String bucketName) {
        String url = filestoreHost + filestoreCtx + "filestore/" + bucketName + "/uploadZip";
        log.info("Restoring files ZIP to filestore bucket '{}': {}", bucketName, url);
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            final String fileName = bucketName + "-files.zip";
            ByteArrayResource resource = new ByteArrayResource(zipBytes) {
                @Override
                public String getFilename() {
                    return fileName;
                }
            };

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", resource);

            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
            Map<?, ?> response = restTemplate.postForObject(url, requestEntity, Map.class);

            if (response != null && response.containsKey("uploadedFiles")) {
                int count = ((Number) response.get("uploadedFiles")).intValue();
                log.info("Restored {} file(s) to filestore bucket '{}'", count, bucketName);
                return count;
            }
            return 0;
        } catch (Exception e) {
            log.warn("Failed to restore ZIP to filestore bucket '{}': {}", bucketName, e.getMessage());
            return 0;
        }
    }

    /**
     * Streams a password-protected ZIP body to the filestore service via the
     * raw-body endpoint /filestore/{bucket}/uploadZipStream. The {@code zipStream}
     * is read once and forwarded chunked, so this caller never holds the full
     * archive in heap.
     *
     * The {@code zipStream} is NOT closed by this method — the caller (typically
     * an outer ZipInputStream that still has more entries to read) owns it.
     *
     * @return number of files extracted and stored, or 0 on failure
     */
    public int streamUploadZip(InputStream zipStream, String bucketName) {
        return streamUploadZip(zipStream, bucketName, null, null);
    }

    public int streamUploadZip(InputStream zipStream, String bucketName, LongConsumer onProgress) {
        return streamUploadZip(zipStream, bucketName, onProgress, null);
    }

    /**
     * Streams a ZIP body to filestore with optional byte-level and completion callbacks.
     *
     * @param onProgress   called with cumulative bytes after every read (throttle in caller)
     * @param onBytesSent  called once after all bytes are written to the socket — fires
     *                     before the server responds, so the caller can update progress to
     *                     a "waiting for server" state rather than stalling at the last
     *                     byte-counter tick while filestore processes the archive.
     */
    public int streamUploadZip(InputStream zipStream, String bucketName,
                                LongConsumer onProgress, Runnable onBytesSent) {
        String url = filestoreHost + filestoreCtx + "filestore/" + bucketName + "/uploadZipStream";
        log.info("Streaming files ZIP to filestore bucket '{}': {}", bucketName, url);
        InputStream tracked = onProgress != null
                ? new CountingInputStream(zipStream, onProgress)
                : zipStream;
        try {
            Map<?, ?> response = restTemplate.execute(url, HttpMethod.POST,
                    req -> {
                        req.getHeaders().setContentType(MediaType.parseMediaType("application/zip"));
                        StreamUtils.copy(tracked, req.getBody());
                        // All bytes are now in the socket buffer. Fire the callback so the
                        // caller can show a "waiting for server" state while filestore
                        // extracts and stores the files (which can take several seconds).
                        if (onBytesSent != null) onBytesSent.run();
                    },
                    resp -> {
                        if (!resp.getStatusCode().is2xxSuccessful()) {
                            log.warn("Filestore /uploadZipStream returned {} for bucket '{}'",
                                    resp.getStatusCode(), bucketName);
                            return null;
                        }
                        return new com.fasterxml.jackson.databind.ObjectMapper()
                                .readValue(resp.getBody(), Map.class);
                    });

            if (response != null && response.containsKey("uploadedFiles")) {
                int count = ((Number) response.get("uploadedFiles")).intValue();
                log.info("Streamed {} file(s) to filestore bucket '{}'", count, bucketName);
                return count;
            }
            return 0;
        } catch (Exception e) {
            log.warn("Failed to stream ZIP to filestore bucket '{}': {}", bucketName, e.getMessage());
            return 0;
        }
    }

    /**
     * Fetches table data (pf_filestore_dtls, pf_filestore_acs_tenant_user_roles) for the bucket.
     * GET /filestore/exportData?bucket=xyz
     */
    public FilestoreExportDataDto getExportData(String bucketName, String fromDate, String toDate) {
        if (bucketName == null || bucketName.isBlank()) {
            return FilestoreExportDataDto.builder()
                    .fileStoreDetails(List.of())
                    .fileStoreAccessTenantUserRoles(List.of())
                    .build();
        }
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromHttpUrl(filestoreHost + filestoreCtx + "filestore/exportData")
                .queryParam("bucket", bucketName);
        if (fromDate != null && !fromDate.isBlank()) builder.queryParam("fromDate", fromDate.trim());
        if (toDate != null && !toDate.isBlank()) builder.queryParam("toDate", toDate.trim());
        String url = builder.build().toUriString();
        log.info("Fetching filestore export data for bucket: {}", bucketName);
        try {
            ResponseEntity<FilestoreExportDataDto> response = restTemplate.getForEntity(url, FilestoreExportDataDto.class);
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                FilestoreExportDataDto body = response.getBody();
                log.info("Filestore export data: {} details, {} tenant user roles",
                        body.getFileStoreDetails() != null ? body.getFileStoreDetails().size() : 0,
                        body.getFileStoreAccessTenantUserRoles() != null ? body.getFileStoreAccessTenantUserRoles().size() : 0);
                return body;
            }
            return FilestoreExportDataDto.builder().fileStoreDetails(List.of()).fileStoreAccessTenantUserRoles(List.of()).build();
        } catch (Exception e) {
            log.warn("Could not fetch filestore export data for bucket '{}': {}", bucketName, e.getMessage());
            return FilestoreExportDataDto.builder().fileStoreDetails(List.of()).fileStoreAccessTenantUserRoles(List.of()).build();
        }
    }

    /**
     * Upserts table data (pf_filestore_dtls, pf_filestore_acs_tenant_user_roles). POST /filestore/importData
     */
    public void importData(List<FileStoreDetailsExportDto> fileStoreDetails,
                           List<FileStoreAccessTenantUserRoleExportDto> fileStoreAccessTenantUserRoles) {
        String url = filestoreHost + filestoreCtx + "filestore/importData";
        log.info("Sending filestore import data to: {}", url);
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> body = Map.of(
                    "fileStoreDetails", fileStoreDetails != null ? fileStoreDetails : List.of(),
                    "fileStoreAccessTenantUserRoles", fileStoreAccessTenantUserRoles != null ? fileStoreAccessTenantUserRoles : List.of()
            );
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            restTemplate.postForEntity(url, request, Map.class);
            log.info("Filestore import data sent successfully");
        } catch (Exception e) {
            log.warn("Failed to send filestore import data: {}", e.getMessage());
            throw new RuntimeException("Filestore import failed: " + e.getMessage(), e);
        }
    }
}
