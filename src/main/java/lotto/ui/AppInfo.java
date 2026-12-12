package lotto.ui;

import lotto.domain.Ticket;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** What the About window shows: name, version, author and where to report problems. */
final class AppInfo {
    static final String NAME = "Lotto simulator";
    static final String AUTHOR = "olekstomek";
    static final String REPOSITORY_URL = "https://github.com/olekstomek/lottery-simulation";
    static final String ISSUES_URL = REPOSITORY_URL + "/issues";
    static final String DESCRIPTION = """
            Draws %d unique numbers from %d to %d until they match your numbers, \
            and compares how often each number of hits came up with the odds."""
            .formatted(Ticket.PICK, Ticket.MIN, Ticket.MAX);

    /** The window icon, next to this class; the packages use the same picture from src/packaging/icons. */
    static final String ICON = "icon.png";

    private static final String UNKNOWN_VERSION = "unknown";

    /**
     * The version Gradle wrote into app.properties at build time, so it is set in one place
     * (build.gradle.kts) and is right under {@code ./gradlew run} as well as in a distribution.
     */
    static String version() {
        try (InputStream in = AppInfo.class.getResourceAsStream("app.properties")) {
            if (in == null) {
                return UNKNOWN_VERSION;
            }
            Properties properties = new Properties();
            properties.load(in);
            String version = properties.getProperty("version", "").strip();
            // an unexpanded placeholder means the file was not processed by Gradle, e.g. run from an IDE build
            return version.isEmpty() || version.startsWith("${") ? UNKNOWN_VERSION : version;
        } catch (IOException e) {
            return UNKNOWN_VERSION;   // the About window should still open
        }
    }

    private AppInfo() {
    }
}
