package org.ceskaexpedice.akubra.core.repository.impl;

import org.ceskaexpedice.akubra.RepositoryException;
import org.ceskaexpedice.akubra.config.RepositoryConfiguration;
import org.ceskaexpedice.fedoramodel.DigitalObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.ceskaexpedice.testutils.AkubraTestsUtils.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * A failed unmarshal must not remove an unmarshaller from the pool (pool of 50).
 * Malformed bytes are fed in memory; the test repository is only read.
 */
public class AkubraDOManagerPoolTest {

    // Larger than UNMARSHALLER_POOL_CAPACITY (50)
    private static final int FAILED_PARSES = 60;

    private static final byte[] MALFORMED_FOXML =
            "<foxml:digitalObject xmlns:foxml=\"info:fedora/fedora-system:def/foxml#\"><foxml:objectProperties>"
                    .getBytes(StandardCharsets.UTF_8);

    private AkubraDOManager manager;

    @BeforeEach
    void setUp() {
        String repoPath = TEST_REPOSITORY.toFile().getAbsolutePath() + "/";
        RepositoryConfiguration config = new RepositoryConfiguration.Builder()
                .objectStorePath(repoPath + "objectStore")
                .objectStorePattern("##/##")
                .datastreamStorePath(repoPath + "datastreamStore")
                .datastreamStorePattern("##/##")
                .build();
        manager = new AkubraDOManager(config);
    }

    @Test
    void testReadAfterFailedUnmarshalls() {
        // Before the fix, call 51 blocks in unmarshallerPool.take(),
        // so the whole test runs under a timeout.
        DigitalObject object = assertTimeoutPreemptively(
                Duration.ofSeconds(10), () -> {
                    for (int i = 0; i < FAILED_PARSES; i++) {
                        assertThrows(
                                RepositoryException.class,
                                () -> manager.unmarshallObject(new ByteArrayInputStream(MALFORMED_FOXML))
                        );
                    }
                    return manager.readObjectFromStorage(PID_MONOGRAPH);
                }
        );
        assertNotNull(object);
        assertEquals(PID_MONOGRAPH, object.getPID());
    }
}
