package lotto.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppInfoTest {

    @Test
    void versionComesFromTheBuild() {
        // the test task passes the project version, so a forgotten processResources expand fails here
        assertEquals(System.getProperty("lotto.expectedVersion"), AppInfo.version());
    }

    @Test
    void issuesLinkPointsToThisRepository() {
        assertTrue(AppInfo.ISSUES_URL.startsWith("https://github.com/olekstomek/lottery-simulation"));
        assertTrue(AppInfo.ISSUES_URL.endsWith("/issues"));
    }
}
