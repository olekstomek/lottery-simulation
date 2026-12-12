package lotto.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class AppInfoTest {

    @Test
    void versionComesFromTheBuild() {
        // the Gradle test task passes the project version, so a forgotten processResources expand fails here;
        // an IDE that runs the test without Gradle has no such property and skips it
        String expected = System.getProperty("lotto.expectedVersion");
        assumeTrue(expected != null, "run by Gradle only");
        assertEquals(expected, AppInfo.version());
    }

    @Test
    void issuesLinkPointsToThisRepository() {
        assertTrue(AppInfo.ISSUES_URL.startsWith("https://github.com/olekstomek/lottery-simulation"));
        assertTrue(AppInfo.ISSUES_URL.endsWith("/issues"));
    }

    @Test
    void descriptionFollowsTheGameRules() {
        assertTrue(AppInfo.DESCRIPTION.startsWith("Draws 6 unique numbers from 1 to 49 "), AppInfo.DESCRIPTION);
    }

    @Test
    void windowIconIsOnTheClassPath() {
        assertNotNull(AppInfo.class.getResource(AppInfo.ICON));
    }
}
