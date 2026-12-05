package com.cjlu.hotel;

import com.cjlu.hotel.app.AppContext;
import com.cjlu.hotel.db.Database;
import org.junit.After;
import org.junit.Before;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Gives every test a private, throw-away Derby database.
 *
 * <p>Derby embedded refuses to boot the same database twice in one JVM, so sharing a
 * database between tests would make them order-dependent. Each test therefore gets its own
 * temporary folder, a freshly created schema and the standard seed data, and the folder is
 * deleted afterwards. Nothing in the tests ever touches the database of the application.</p>
 */
public abstract class DatabaseTestBase {

    /** Folder of the database used by the current test. */
    protected Path home;

    /** The open database. Reassigned by the restart test. */
    protected Database database;

    /** The wired application around that database. */
    protected AppContext context;

    @Before
    public void openFreshDatabase() throws Exception {
        home = Files.createTempDirectory("grand-palace-test-");
        database = Database.open(home);
        context = AppContext.open(database);
    }

    @After
    public void closeDatabaseAndDeleteFiles() throws Exception {
        if (database != null) {
            database.close();
            database = null;
        }
        deleteTree(home);
    }

    /**
     * Reopens the same folder, the way a restart of the application would.
     */
    protected void restart() throws Exception {
        database.close();
        database = Database.open(home);
        context = AppContext.open(database);
    }

    private static void deleteTree(Path root) throws IOException {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(root)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // a leftover Derby log file is not worth failing a test for
                }
            });
        }
    }
}
