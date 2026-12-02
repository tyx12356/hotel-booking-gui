package com.cjlu.hotel.db;

import com.cjlu.hotel.exception.PersistenceException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * The Apache Derby <em>embedded</em> database the whole application runs on.
 *
 * <p>Embedded mode means the database engine is a library inside this JVM: there is no
 * server to install, no service to start and no port to configure. Creating the database
 * is a side effect of opening the first connection ({@code ;create=true}), and the schema
 * is created by {@link SchemaInitializer} when it is missing, so a fresh checkout runs
 * with zero manual setup.</p>
 *
 * <p>The class is a <b>Singleton</b> in the running application - Derby may only boot one
 * instance of a given database per JVM, so a second connection factory pointing at the
 * same folder would fail - while {@link #open(Path)} builds an independent instance that
 * the tests use for their own throw-away databases.</p>
 */
public final class Database implements ConnectionSource, AutoCloseable {

    /** Folder name of the Derby database inside the application data directory. */
    public static final String DATABASE_FOLDER = "hoteldb";

    private static volatile Database instance;

    private final Path home;
    private final String url;

    private Connection connection;

    private Database(Path home) {
        this.home = home.toAbsolutePath().normalize();
        this.url = "jdbc:derby:" + this.home.resolve(DATABASE_FOLDER) + ";create=true";
    }

    /**
     * @return the database of the running application
     * @throws IllegalStateException when no database has been started yet
     */
    public static Database getInstance() {
        Database local = instance;
        if (local == null) {
            throw new IllegalStateException("The database has not been started yet.");
        }
        return local;
    }

    /**
     * Starts the application database in {@code dataDirectory}, or returns the one that is
     * already running.
     *
     * @param dataDirectory folder that holds the Derby files
     * @throws PersistenceException when the database cannot be created or opened
     */
    public static synchronized Database start(Path dataDirectory) throws PersistenceException {
        if (instance == null) {
            instance = new Database(dataDirectory);
            instance.boot();
        }
        return instance;
    }

    /**
     * Opens an independent database. Used by the tests so that each of them can work on a
     * fresh, disposable folder without touching the application singleton.
     *
     * @param dataDirectory folder that will hold the Derby files
     */
    public static Database open(Path dataDirectory) throws PersistenceException {
        Database database = new Database(dataDirectory);
        database.boot();
        return database;
    }

    private void boot() throws PersistenceException {
        try {
            Files.createDirectories(home);
        } catch (IOException failure) {
            throw new PersistenceException("Could not create the database folder " + home
                    + ": " + failure.getMessage(), failure);
        }

        // Derby writes derby.log into the working directory unless it is told otherwise.
        // Pointing it at the data folder keeps the project root clean and keeps the log
        // next to the database it describes.
        System.setProperty("derby.stream.error.file", home.resolve("derby.log").toString());

        try {
            connection = DriverManager.getConnection(url);
            connection.setAutoCommit(true);
            SchemaInitializer.createSchema(connection);
        } catch (SQLException failure) {
            throw new PersistenceException("Could not open the Derby database at " + home
                    + ": " + failure.getMessage(), failure);
        }
    }

    @Override
    public Connection connection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            throw new SQLException("The database connection is closed.");
        }
        return connection;
    }

    /**
     * @return the folder that holds the Derby files, shown in the window title and the
     *         About dialogue so the user can always find the data.
     */
    public Path home() {
        return home;
    }

    /**
     * @return the JDBC URL, for the diagnostics panel.
     */
    public String url() {
        return url;
    }

    /**
     * Shuts Derby down cleanly and stops the application singleton.
     *
     * <p>Derby reports a successful shutdown by throwing {@link SQLException} with state
     * {@code 08006} (database) or {@code XJ015} (system); that exception is the expected
     * outcome and is swallowed, while anything else is printed so that a real failure is
     * not hidden.</p>
     */
    @Override
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException ignored) {
            // closing a connection that Derby is about to shut down is not an error
        }
        try {
            DriverManager.getConnection(url + ";shutdown=true");
        } catch (SQLException expected) {
            String state = expected.getSQLState();
            if (!"08006".equals(state) && !"XJ015".equals(state)) {
                System.err.println("[db] Unexpected result while shutting down: "
                        + state + " " + expected.getMessage());
            }
        } finally {
            connection = null;
            synchronized (Database.class) {
                if (instance == this) {
                    instance = null;
                }
            }
        }
    }
}
