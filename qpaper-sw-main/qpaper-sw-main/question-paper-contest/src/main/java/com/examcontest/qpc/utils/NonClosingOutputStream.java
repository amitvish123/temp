package com.examcontest.qpc.utils;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Wraps an OutputStream so close() flushes but does NOT close the underlying stream.
 * Used when handing a child writer (Jackson JsonGenerator, StreamUtils.copy, etc.)
 * a stream we still want to keep open for further entries.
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
