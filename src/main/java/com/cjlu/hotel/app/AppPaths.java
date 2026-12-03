package com.cjlu.hotel.app;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Works out where the application keeps its data, without ever relying on the directory the
 * program was started from.
 *
 * <p>The rule is: the data folder belongs to the <em>program</em>, not to the command
 * prompt. It is therefore looked for next to the running program - in the project folder
 * that owns {@code pom.xml} when the classes were loaded from a build, and beside the jar
 * otherwise. The whole project can be renamed, copied to another disk or moved to another
 * machine and the database still lands in the same place whatever the working directory
 * is.</p>
 *
 * <p>If that location is not writable (a read-only share, for instance) the working
 * directory is tried, and only after that the temporary directory. Both entry points - the
 * Swing window and the console - share this class, so they always agree on where the data
 * is.</p>
 */
public final class AppPaths {

    /** Folder, relative to the application home, that holds the Derby database. */
    public static final String DEFAULT_DATA_DIRECTORY = "data";

    /** Command-line tokens of the console demonstration modes; not data directories. */
    private static final Set<String> OPTION_ARGUMENTS = Set.of("resume", "resume-main");

    /** Build file whose presence marks the root of the project. */
    private static final String PROJECT_MARKER = "pom.xml";

    /** How many parent folders are inspected while the project root is looked for. */
    private static final int ROOT_SEARCH_DEPTH = 4;

    private AppPaths() {
        // utility class: no instances
    }

    /**
     * @param args the command line arguments; {@code args[0]}, when present and not an
     *             option of the console demo mode, is the data directory to use
     * @return the directory that will hold the database
     */
    public static Path resolveDataDirectory(String[] args) {
        if (args != null && args.length > 0 && args[0] != null && !args[0].isBlank()
                && !OPTION_ARGUMENTS.contains(args[0].trim().toLowerCase(Locale.ROOT))) {
            return Paths.get(args[0].trim());
        }
        List<Path> candidates = defaultCandidates();
        for (Path candidate : candidates) {
            if (isUsable(candidate)) {
                return candidate;
            }
        }
        // Nothing at all could be written to: hand the preferred folder back so that the
        // database reports the real reason instead of the program failing silently.
        return candidates.get(0);
    }

    private static List<Path> defaultCandidates() {
        List<Path> candidates = new ArrayList<>(3);
        candidates.add(applicationHome().resolve(DEFAULT_DATA_DIRECTORY));
        candidates.add(Paths.get(DEFAULT_DATA_DIRECTORY).toAbsolutePath().normalize());
        String temporary = System.getProperty("java.io.tmpdir");
        if (temporary != null && !temporary.isBlank()) {
            candidates.add(Paths.get(temporary).resolve("hotel-booking-data"));
        }
        return candidates;
    }

    /**
     * @return the folder the program is installed in: the project folder that owns
     *         {@value #PROJECT_MARKER} when the classes were loaded from a build,
     *         otherwise the folder that holds the jar, otherwise the working directory.
     */
    public static Path applicationHome() {
        Path workingDirectory = Paths.get("").toAbsolutePath().normalize();
        Path location = codeSourceLocation();
        if (location == null) {
            return workingDirectory;
        }
        // Started from a jar: the jar file. Started from a build output: the folder that
        // holds the classes. Either way the location itself is not the home we want.
        Path start = Files.isRegularFile(location) ? location.getParent() : location;
        if (start == null) {
            return workingDirectory;
        }
        Path projectRoot = findProjectRoot(start);
        return projectRoot != null ? projectRoot : start;
    }

    private static Path findProjectRoot(Path start) {
        Path current = start;
        for (int level = 0; level <= ROOT_SEARCH_DEPTH && current != null; level++) {
            if (Files.isRegularFile(current.resolve(PROJECT_MARKER))) {
                return current;
            }
            current = current.getParent();
        }
        return null;
    }

    private static Path codeSourceLocation() {
        try {
            CodeSource source = AppPaths.class.getProtectionDomain().getCodeSource();
            if (source == null || source.getLocation() == null) {
                return null;
            }
            return Paths.get(source.getLocation().toURI()).toAbsolutePath().normalize();
        } catch (URISyntaxException | RuntimeException undisclosed) {
            return null;
        }
    }

    /**
     * @return {@code true} when {@code directory} exists or can be created and a file can
     *         really be written into it. {@link Files#isWritable} is deliberately not
     *         consulted because Windows reports a directory as writable even when it is
     *         not.
     */
    private static boolean isUsable(Path directory) {
        try {
            Files.createDirectories(directory);
            Path probe = Files.createTempFile(directory, ".hotel-write-test", ".tmp");
            Files.delete(probe);
            return true;
        } catch (IOException | RuntimeException notUsable) {
            return false;
        }
    }
}
