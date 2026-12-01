package com.cjlu.hotel.util;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal CSV reader/writer for the data files.
 *
 * <p>The data files are plain text so that a marker can open them, and so that no
 * external library is needed (the project must build with no manual setup). Fields that
 * contain a comma, a double quote or a line break are quoted and their inner quotes are
 * doubled, following RFC&nbsp;4180.</p>
 */
public final class CsvCodec {

    /** Field separator used by every data file. */
    public static final char SEPARATOR = ',';

    private CsvCodec() {
        // utility class: no instances
    }

    /**
     * Encodes one record.
     *
     * @param fields the column values, in order; {@code null} is written as an empty field
     * @return a single CSV line without the trailing line break
     */
    public static String encode(String... fields) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) {
                line.append(SEPARATOR);
            }
            line.append(encodeField(fields[i]));
        }
        return line.toString();
    }

    private static String encodeField(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.indexOf(SEPARATOR) >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0
                || value.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return value;
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }

    /**
     * Decodes one CSV line into its fields.
     *
     * @param line a raw line, with or without a trailing carriage return
     * @return the decoded fields; an empty line yields an empty array
     */
    public static String[] decode(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        int index = 0;
        while (index < line.length()) {
            char character = line.charAt(index);
            if (inQuotes) {
                if (character == '"') {
                    if (index + 1 < line.length() && line.charAt(index + 1) == '"') {
                        current.append('"');
                        index += 2;
                        continue;
                    }
                    inQuotes = false;
                    index++;
                    continue;
                }
                current.append(character);
                index++;
            } else {
                if (character == '"' && current.length() == 0) {
                    inQuotes = true;
                    index++;
                    continue;
                }
                if (character == SEPARATOR) {
                    fields.add(current.toString());
                    current.setLength(0);
                    index++;
                    continue;
                }
                current.append(character);
                index++;
            }
        }
        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }

    /**
     * Safe accessor used by the repositories when a file has fewer columns than expected.
     *
     * @return the field at {@code index}, or an empty string when it is missing
     */
    public static String field(String[] fields, int index) {
        return index >= 0 && index < fields.length && fields[index] != null ? fields[index] : "";
    }
}
