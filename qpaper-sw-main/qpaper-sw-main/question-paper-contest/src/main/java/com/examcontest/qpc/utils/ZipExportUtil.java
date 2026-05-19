// util/ZipExportUtil.java
package com.examcontest.qpc.utils;

import net.lingala.zip4j.io.inputstream.ZipInputStream;
import net.lingala.zip4j.io.outputstream.ZipOutputStream;
import net.lingala.zip4j.model.LocalFileHeader;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.AesKeyStrength;
import net.lingala.zip4j.model.enums.CompressionLevel;
import net.lingala.zip4j.model.enums.CompressionMethod;
import net.lingala.zip4j.model.enums.EncryptionMethod;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class ZipExportUtil {

    /**
     * Callback that writes one or more entries into an open ZipOutputStream.
     * The caller is responsible for {@code zos.putNextEntry(params)} and
     * {@code zos.closeEntry()} around each entry, using {@link #encryptedParams(String)}.
     */
    @FunctionalInterface
    public interface ZipBodyWriter {
        void write(ZipOutputStream zos) throws IOException;
    }

    /**
     * Opens a password-protected AES-256 ZIP onto the given sink and lets the writer
     * stream entries directly. Memory usage is independent of total archive size.
     * The sink is NOT closed by this method (so callers can tee/wrap it freely);
     * the ZipOutputStream itself is closed via try-with-resources to flush the
     * central directory.
     */
    public void writeStreamingZip(OutputStream sink, String password, ZipBodyWriter writer) throws IOException {
        try (ZipOutputStream zos = new ZipOutputStream(
                new NonClosingOutputStream(sink), password.toCharArray())) {
            writer.write(zos);
        }
    }

    /**
     * Default AES-256 + DEFLATE entry parameters used by the streaming export.
     */
    public ZipParameters encryptedParams(String entryName) {
        ZipParameters params = new ZipParameters();
        params.setCompressionMethod(CompressionMethod.DEFLATE);
        params.setCompressionLevel(CompressionLevel.NORMAL);
        params.setEncryptFiles(true);
        params.setEncryptionMethod(EncryptionMethod.AES);
        params.setAesKeyStrength(AesKeyStrength.KEY_STRENGTH_256);
        params.setFileNameInZip(entryName);
        return params;
    }

    /**
     * Wraps raw bytes (e.g. JSON) into a password-protected AES-256 ZIP.
     *
     * @param fileContent   the bytes to zip
     * @param entryFileName the name of the file inside the zip
     * @param password      the password to protect the zip
     * @return              the zip file as a byte array
     */
    public byte[] createPasswordProtectedZip(
            byte[] fileContent,
            String entryFileName,
            String password) throws IOException {

        return createPasswordProtectedZipFromEntries(
                Map.of(entryFileName, fileContent), password);
    }

    /**
     * Packs multiple named byte arrays into a single password-protected AES-256 ZIP.
     * Each map entry becomes one file inside the ZIP (key = filename, value = bytes).
     *
     * @param entries  map of entryFileName → fileContent
     * @param password the password to protect the zip
     * @return         the zip file as a byte array
     */
    public byte[] createPasswordProtectedZipFromEntries(
            Map<String, byte[]> entries,
            String password) throws IOException {

        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        try (ZipOutputStream zos = new ZipOutputStream(baos, password.toCharArray())) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                ZipParameters params = new ZipParameters();
                params.setCompressionMethod(CompressionMethod.DEFLATE);
                params.setCompressionLevel(CompressionLevel.NORMAL);
                params.setEncryptFiles(true);
                params.setEncryptionMethod(EncryptionMethod.AES);
                params.setAesKeyStrength(AesKeyStrength.KEY_STRENGTH_256);
                params.setFileNameInZip(entry.getKey());
                params.setEntrySize(entry.getValue().length);

                zos.putNextEntry(params);
                zos.write(entry.getValue());
                zos.closeEntry();
            }
        }

        return baos.toByteArray();
    }

    /**
     * Extracts all entries from a password-protected AES-256 ZIP into a map.
     *
     * @param zipBytes ZIP file content as bytes
     * @param password the ZIP password
     * @return map of entryFileName → fileBytes (directories are skipped)
     */
    public Map<String, byte[]> extractEntriesFromPasswordProtectedZip(
            byte[] zipBytes, String password) throws IOException {

        Map<String, byte[]> entries = new LinkedHashMap<>();

        try (ZipInputStream zis = new ZipInputStream(
                new ByteArrayInputStream(zipBytes), password.toCharArray())) {

            LocalFileHeader header;
            while ((header = zis.getNextEntry()) != null) {
                if (header.isDirectory()) continue;

                ByteArrayOutputStream entryBaos = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int len;
                while ((len = zis.read(buffer)) != -1) {
                    entryBaos.write(buffer, 0, len);
                }
                entries.put(header.getFileName(), entryBaos.toByteArray());
            }
        }

        return entries;
    }
}