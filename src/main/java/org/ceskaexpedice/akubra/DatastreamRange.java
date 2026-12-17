/*
 * Copyright (C) 2025 Inovatika
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package org.ceskaexpedice.akubra;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

/** A bounded portion of a managed datastream and its position in that stream. */
public final class DatastreamRange implements AutoCloseable {
    private final long totalSize;
    private final long offset;
    private final long length;
    private final InputStream inputStream;

    public DatastreamRange(long totalSize, long offset, long length, InputStream inputStream) {
        if (totalSize < 0 || offset < 0 || length < 0 || offset > totalSize || length > totalSize - offset) {
            throw new IllegalArgumentException("Invalid datastream range");
        }
        this.totalSize = totalSize;
        this.offset = offset;
        this.length = length;
        this.inputStream = new BoundedInputStream(inputStream, length);
    }

    public long getTotalSize() { return totalSize; }
    public long getOffset() { return offset; }
    public long getLength() { return length; }
    public InputStream getInputStream() { return inputStream; }

    @Override
    public void close() throws IOException { inputStream.close(); }

    private static final class BoundedInputStream extends FilterInputStream {
        private long remaining;

        private BoundedInputStream(InputStream inputStream, long length) {
            super(inputStream);
            this.remaining = length;
        }

        @Override
        public int read() throws IOException {
            if (remaining == 0) return -1;
            int value = super.read();
            if (value >= 0) remaining--;
            return value;
        }

        @Override
        public int read(byte[] bytes, int offset, int length) throws IOException {
            if (length == 0) return 0;
            if (remaining == 0) return -1;
            int read = super.read(bytes, offset, (int) Math.min(length, remaining));
            if (read > 0) remaining -= read;
            return read;
        }
    }
}
