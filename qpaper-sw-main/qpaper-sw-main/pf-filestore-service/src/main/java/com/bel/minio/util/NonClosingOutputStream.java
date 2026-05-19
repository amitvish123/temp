package com.bel.minio.util;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Wraps an OutputStream so close() flushes but does NOT close the underlying stream.
 * Used by the streaming bucket-download path so that closing the inner ZipOutputStream
 * (which writes the central directory) does not close the caller-owned response stream.
 */
public final class NonClosingOutputStream extends FilterOutputStream {

    public NonClosingOutputStream(OutputStream out) {
        super(out);
    }

    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        out.write(b, off, len);
    }

    @Override
    public void close() throws IOException {
        flush();
    }
}
