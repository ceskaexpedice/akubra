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

import org.ceskaexpedice.akubra.config.RepositoryConfiguration;
import org.ceskaexpedice.akubra.utils.DomUtils;
import org.ceskaexpedice.testutils.AkubraTestsUtils;
import org.ceskaexpedice.testutils.IntegrationTestsUtils;
import org.dom4j.Document;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

import static org.ceskaexpedice.testutils.AkubraTestsUtils.PID_TITLE_PAGE;
import static org.ceskaexpedice.testutils.AkubraTestsUtils.TEST_REPOSITORY;
import static org.junit.jupiter.api.Assertions.*;

public class DatastreamReadTest {
    private static AkubraRepository akubraRepository;
    private static Properties testsProperties;

    @BeforeAll
    static void beforeAll() {
        testsProperties = IntegrationTestsUtils.loadProperties();
        RepositoryConfiguration config = AkubraTestsUtils.createRepositoryConfig(TEST_REPOSITORY.toFile().getAbsolutePath(), testsProperties, null);
        akubraRepository = AkubraRepositoryFactory.createRepository(config);
    }

    @AfterAll
    static void afterAll() {
        akubraRepository.shutdown();
    }

    @Test
    void testDatastreamExists() {
        boolean exists = akubraRepository.datastreamExists(PID_TITLE_PAGE, KnownDatastreams.BIBLIO_DC);
        assertTrue(exists);
    }

    @Test
    void testGetDatastreamMetadata() {
        DatastreamMetadata datastreamMetadata = akubraRepository.getDatastreamMetadata(PID_TITLE_PAGE, KnownDatastreams.BIBLIO_DC);
        assertNotNull(datastreamMetadata);

        assertEquals("DC", datastreamMetadata.getId());
        assertEquals("text/xml", datastreamMetadata.getMimetype());
        assertEquals("X", datastreamMetadata.getControlGroup());
        assertNull(datastreamMetadata.getLocation());
        assertNotNull(datastreamMetadata.getLastModified());
        assertNotNull(datastreamMetadata.getCreateDate());
    }

    @Test
    void testGetDatastreamContent_asStream() {
        InputStream imgThumb = akubraRepository.getDatastreamContent(PID_TITLE_PAGE, KnownDatastreams.IMG_THUMB).asInputStream();
        assertNotNull(imgThumb);
    }

    @Test
    void testGetDatastreamContentRange_matchesFullDatastreamAtEndOfFile() throws Exception {
        byte[] fullContent;
        try (InputStream input = akubraRepository
                .getDatastreamContent(PID_TITLE_PAGE, KnownDatastreams.IMG_THUMB)
                .asInputStream()) {
            fullContent = input.readAllBytes();
        }

        assertTrue(fullContent.length > 5);
        long offset = fullContent.length - 5;
        try (DatastreamRange range = akubraRepository.getDatastreamContentRange(
                PID_TITLE_PAGE, KnownDatastreams.IMG_THUMB, offset, 20)) {
            assertEquals(fullContent.length, range.getTotalSize());
            assertEquals(offset, range.getOffset());
            assertEquals(5, range.getLength());
            assertArrayEquals(Arrays.copyOfRange(fullContent, (int) offset, fullContent.length),
                    range.getInputStream().readAllBytes());
        }
    }

    @Test
    void testGetDatastreamContentRangeRejectsInlineXmlDatastream() {
        assertThrows(UnsupportedOperationException.class,
                () -> akubraRepository.getDatastreamContentRange(
                        PID_TITLE_PAGE, KnownDatastreams.BIBLIO_DC, 0, 10));
    }

    @Test
    void testGetDatastreamContentRangeRejectsOffsetPastEnd() throws Exception {
        byte[] fullContent;
        try (InputStream input = akubraRepository
                .getDatastreamContent(PID_TITLE_PAGE, KnownDatastreams.IMG_THUMB)
                .asInputStream()) {
            fullContent = input.readAllBytes();
        }

        assertThrows(RepositoryException.class,
                () -> akubraRepository.getDatastreamContentRange(
                        PID_TITLE_PAGE, KnownDatastreams.IMG_THUMB, fullContent.length + 1L, 1));
    }

    @Test
    void testGetDatastreamContent_asXmlDom() {
        org.w3c.dom.Document xmlDom = akubraRepository.getDatastreamContent(PID_TITLE_PAGE, KnownDatastreams.BIBLIO_DC).asDom(false);
        assertNotNull(xmlDom);
        IntegrationTestsUtils.debugPrint(DomUtils.toString(xmlDom.getDocumentElement(), true), testsProperties);
    }

    @Test
    void testGetDatastreamContent_asXmlDom4j() {
        Document xmlDom4j = akubraRepository.getDatastreamContent(PID_TITLE_PAGE, KnownDatastreams.BIBLIO_DC).asDom4j(true);
        assertNotNull(xmlDom4j);
        IntegrationTestsUtils.debugPrint(xmlDom4j.asXML(), testsProperties);
    }

    @Test
    void testGetDatastreamContent_asString() {
        String dc = akubraRepository.getDatastreamContent(PID_TITLE_PAGE, KnownDatastreams.BIBLIO_DC).asString();
        assertNotNull(dc);
        IntegrationTestsUtils.debugPrint(dc, testsProperties);
    }

    @Test
    void testGetDatastreamNames() {
        List<String> datastreamNames = akubraRepository.getDatastreamNames(PID_TITLE_PAGE);
        assertEquals(9, datastreamNames.size());
        IntegrationTestsUtils.debugPrint(String.join(", ", datastreamNames), testsProperties);
    }

}
