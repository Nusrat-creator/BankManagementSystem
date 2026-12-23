package com.bankapp.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/** Small RFC-4180-style CSV reader supporting quoted commas and escaped quotes. */
public final class CsvReader {

    private CsvReader() { }

    public static List<String[]> readAll(Reader source) throws IOException {
        BufferedReader reader = source instanceof BufferedReader buffered
                ? buffered : new BufferedReader(source);
        List<String[]> rows = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        int value;

        while ((value = reader.read()) != -1) {
            char current = (char) value;

            if (quoted) {
                if (current == '"') {
                    reader.mark(1);
                    int next = reader.read();
                    if (next == '"') {
                        field.append('"');
                    } else {
                        quoted = false;
                        if (next != -1) reader.reset();
                    }
                } else {
                    field.append(current);
                }
            } else if (current == '"' && field.length() == 0) {
                quoted = true;
            } else if (current == ',') {
                fields.add(field.toString());
                field.setLength(0);
            } else if (current == '\n' || current == '\r') {
                if (current == '\r') {
                    reader.mark(1);
                    int next = reader.read();
                    if (next != '\n' && next != -1) reader.reset();
                }
                fields.add(field.toString());
                field.setLength(0);
                if (!(fields.size() == 1 && fields.get(0).isEmpty())) {
                    rows.add(fields.toArray(String[]::new));
                }
                fields.clear();
            } else {
                field.append(current);
            }
        }

        if (quoted) {
            throw new IOException("CSV contains an unterminated quoted field");
        }
        if (field.length() > 0 || !fields.isEmpty()) {
            fields.add(field.toString());
            rows.add(fields.toArray(String[]::new));
        }
        return rows;
    }
}
