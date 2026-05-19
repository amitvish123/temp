package com.examcontest.qpc.utils;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.function.LongConsumer;

/**
 * OutputStream wrapper that tallies the number of bytes written and forwards
 * the running total to a callback after every write. Used by the streaming
 * export to drive ProgressTracker without coupling the controller to Redis
 * directly. The callback is expected to be lightweight and do its own
 * throttling (ProgressTracker.reportBytes does).
 */
public final class CountingOutputStream extends FilterOutputStream {

    private final LongConsumer onProgress;
    private long count = 0L;

    public CountingOutputStream(OutputStream out, LongConsumer onProgress) {
        super(out);
        this.onProgress = onProgress;
    }

    @Override
    public void write(int b) throws IOException {
        out.write(b);
        count++;
        onProgress.accept(count);
    }

    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        out.write(b, off, len);
        count += len;
        onProgress.accept(count);
    }

    public long getCount() {
        return count;
    }
}
