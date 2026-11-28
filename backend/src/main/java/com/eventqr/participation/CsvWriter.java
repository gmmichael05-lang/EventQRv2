package com.eventqr.participation;

import java.nio.charset.StandardCharsets;
import java.util.List;

/** RFC 4180 CSV. Cells that a spreadsheet would run as a formula get a leading apostrophe. */
public final class CsvWriter {
    private final StringBuilder out = new StringBuilder();

    public CsvWriter row(List<?> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(cell(cells.get(i)));
        }
        out.append("\r\n");
        return this;
    }

    public byte[] bytes() {
        // A byte order mark lets Excel read names with accents correctly.
        return ("﻿" + out).getBytes(StandardCharsets.UTF_8);
    }

    static String cell(Object value) {
        String s = value == null ? "" : value.toString();
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0 && !(value instanceof Number)) {
            s = "'" + s;
        }
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            s = "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
