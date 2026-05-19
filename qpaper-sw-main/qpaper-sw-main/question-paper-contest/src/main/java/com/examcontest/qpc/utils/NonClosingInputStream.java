package com.examcontest.qpc.utils;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Wraps an InputStream so close() is a no-op. Used by the streaming /import path
 * so that Jackson (which closes its source on readValue) and the filestore POST
 * (whose RestTemplate copy closes its source) do not close the outer
 * ZipInputStream we still need to keep reading the next entry from.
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
