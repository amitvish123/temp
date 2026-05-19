package com.examcontest.qpc.utils;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.LongConsumer;

/**
 * InputStream wrapper that tallies the number of bytes read and forwards the
 * running total to a callback after every read. Used by the streaming import
 * to drive ProgressTracker as the multipart upload (or local-disk fallback)
 * is consumed.
 */
public final class CountingInputStream extends FilterInputStream {

    private final LongConsumer onProgress;
    private long count = 0L;

    public CountingInputStream(InputStream in, LongConsumer onProgress) {
        super(in);
        this.onProgress = onProgress;
    }

    @Override
    public int read() throws IOException {
        int b = in.read();
        if (b != -1) {
            count++;
            onProgress.accept(count);
        }
        return b;
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        int n = in.read(b, off, len);
        if (n > 0) {
            count += n;
            onProgress.accept(count);
        }
        return n;
    }

    public long getCount() {
        return count;
    }
}
