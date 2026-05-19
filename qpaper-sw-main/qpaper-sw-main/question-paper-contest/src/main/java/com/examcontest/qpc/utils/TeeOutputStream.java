package com.examcontest.qpc.utils;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Writes every byte to two underlying OutputStreams. Used by the export endpoint
 * to send the ZIP to the HTTP response and to local disk simultaneously without
 * buffering the whole archive in memory.
 *
 * Both streams are closed by {@link #close()}; if either close throws, the other
 * is still attempted and the first failure is rethrown.
 */
public final class TeeOutputStream extends OutputStream {

    private final OutputStream primary;
    private final OutputStream secondary;

    public TeeOutputStream(OutputStream primary, OutputStream secondary) {
        this.primary = primary;
        this.secondary = secondary;
    }

    @Override
    public void write(int b) throws IOException {
        primary.write(b);
        secondary.write(b);
    }

    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        primary.write(b, off, len);
        secondary.write(b, off, len);
    }

    @Override
    public void flush() throws IOException {
        IOException first = null;
        try { primary.flush(); } catch (IOException e) { first = e; }
        try { secondary.flush(); } catch (IOException e) { if (first == null) first = e; else first.addSuppressed(e); }
        if (first != null) throw first;
    }

    @Override
    public void close() throws IOException {
        IOException first = null;
        try { primary.close(); } catch (IOException e) { first = e; }
        try { secondary.close(); } catch (IOException e) { if (first == null) first = e; else first.addSuppressed(e); }
        if (first != null) throw first;
    }
}
