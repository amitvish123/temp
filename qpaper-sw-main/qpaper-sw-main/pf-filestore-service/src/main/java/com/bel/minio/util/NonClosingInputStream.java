package com.bel.minio.util;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Wraps an InputStream so close() is a no-op. Used by the streaming bucket-upload
 * path so that MinIO's putObject (which closes the stream when its part-upload
 * completes) does not also close the outer ZipInputStream we still need to keep
 * reading the next entry from.
 */
public final class NonClosingInputStream extends FilterInputStream {

    public NonClosingInputStream(InputStream in) {
        super(in);
    }

    @Override
    public void close() throws IOException {
        // intentionally empty — caller owns the underlying stream
    }
}
