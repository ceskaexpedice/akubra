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

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class DatastreamRangeTest {

    @Test
    void exposesMetadataAndLimitsTheInputStreamToRangeLength() throws Exception {
        byte[] content = "0123456789".getBytes(StandardCharsets.UTF_8);
        try (DatastreamRange range = new DatastreamRange(
                content.length, 3, 4,
                new ByteArrayInputStream("3456789".getBytes(StandardCharsets.UTF_8)))) {
            assertEquals(10, range.getTotalSize());
            assertEquals(3, range.getOffset());
            assertEquals(4, range.getLength());
            assertArrayEquals("3456".getBytes(StandardCharsets.UTF_8), range.getInputStream().readAllBytes());
        }
    }

    @Test
    void zeroLengthRangeReturnsAnEmptyStream() throws Exception {
        try (DatastreamRange range = new DatastreamRange(10, 10, 0, new ByteArrayInputStream(new byte[0]))) {
            assertEquals(0, range.getLength());
            assertEquals(-1, range.getInputStream().read());
        }
    }

    @Test
    void rejectsRangesOutsideTotalSize() {
        assertThrows(IllegalArgumentException.class,
                () -> new DatastreamRange(10, 8, 3, new ByteArrayInputStream(new byte[3])));
        assertThrows(IllegalArgumentException.class,
                () -> new DatastreamRange(10, -1, 1, new ByteArrayInputStream(new byte[1])));
    }
}
