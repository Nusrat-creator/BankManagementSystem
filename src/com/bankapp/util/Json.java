package com.bankapp.util;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Minimal JSON reader/writer for this project, using only the Java standard library. */
public final class Json {

    private Json() { }

    public static Object parse(String source) {
        if (source == null) throw new IllegalArgumentException("JSON body is missing");
        Parser parser = new Parser(source);
        Object value = parser.readValue();
        parser.skipWhitespace();
        if (!parser.isAtEnd()) throw parser.error("Unexpected characters after JSON value");
        return value;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String source) {
        Object parsed = parse(source);
        if (!(parsed instanceof Map<?, ?>)) {
            throw new IllegalArgumentException("JSON body must be an object");
        }
        return (Map<String, Object>) parsed;
    }

    public static String stringify(Object value) {
        StringBuilder result = new StringBuilder();
        writeValue(result, value);
        return result.toString();
    }

    private static void writeValue(StringBuilder output, Object value) {
        if (value == null) {
            output.append("null");
        } else if (value instanceof String string) {
            writeString(output, string);
        } else if (value instanceof Number || value instanceof Boolean) {
            output.append(value);
        } else if (value instanceof Map<?, ?> map) {
            output.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!(entry.getKey() instanceof String key)) {
                    throw new IllegalArgumentException("JSON object keys must be strings");
                }
                if (!first) output.append(',');
                first = false;
                writeString(output, key);
                output.append(':');
                writeValue(output, entry.getValue());
            }
            output.append('}');
        } else if (value instanceof Iterable<?> values) {
            output.append('[');
            boolean first = true;
            for (Object item : values) {
                if (!first) output.append(',');
                first = false;
                writeValue(output, item);
            }
            output.append(']');
        } else {
            throw new IllegalArgumentException("Unsupported JSON value: " + value.getClass().getName());
        }
    }

    private static void writeString(StringBuilder output, String value) {
        output.append('"');
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            switch (current) {
                case '"' -> output.append("\\\"");
                case '\\' -> output.append("\\\\");
                case '\b' -> output.append("\\b");
                case '\f' -> output.append("\\f");
                case '\n' -> output.append("\\n");
                case '\r' -> output.append("\\r");
                case '\t' -> output.append("\\t");
                default -> {
                    if (current < 0x20) {
                        output.append(String.format("\\u%04x", (int) current));
                    } else {
                        output.append(current);
                    }
                }
            }
        }
        output.append('"');
    }

    private static final class Parser {
        private final String source;
        private int position;

        private Parser(String source) { this.source = source; }

        private Object readValue() {
            skipWhitespace();
            if (isAtEnd()) throw error("Expected a JSON value");
            return switch (source.charAt(position)) {
                case '{' -> readObject();
                case '[' -> readArray();
                case '"' -> readString();
                case 't' -> readLiteral("true", Boolean.TRUE);
                case 'f' -> readLiteral("false", Boolean.FALSE);
                case 'n' -> readLiteral("null", null);
                default -> readNumber();
            };
        }

        private Map<String, Object> readObject() {
            position++;
            skipWhitespace();
            Map<String, Object> object = new LinkedHashMap<>();
            if (consume('}')) return object;

            while (true) {
                skipWhitespace();
                if (isAtEnd() || source.charAt(position) != '"') {
                    throw error("Expected a quoted object key");
                }
                String key = readString();
                skipWhitespace();
                expect(':');
                Object value = readValue();
                if (object.containsKey(key)) throw error("Duplicate object key: " + key);
                object.put(key, value);
                skipWhitespace();
                if (consume('}')) return object;
                expect(',');
            }
        }

        private List<Object> readArray() {
            position++;
            skipWhitespace();
            List<Object> array = new ArrayList<>();
            if (consume(']')) return array;
            while (true) {
                array.add(readValue());
                skipWhitespace();
                if (consume(']')) return array;
                expect(',');
            }
        }

        private String readString() {
            expect('"');
            StringBuilder value = new StringBuilder();
            while (!isAtEnd()) {
                char current = source.charAt(position++);
                if (current == '"') return value.toString();
                if (current == '\\') {
                    if (isAtEnd()) throw error("Incomplete string escape");
                    char escaped = source.charAt(position++);
                    switch (escaped) {
                        case '"', '\\', '/' -> value.append(escaped);
                        case 'b' -> value.append('\b');
                        case 'f' -> value.append('\f');
                        case 'n' -> value.append('\n');
                        case 'r' -> value.append('\r');
                        case 't' -> value.append('\t');
                        case 'u' -> value.append(readUnicodeEscape());
                        default -> throw error("Invalid string escape");
                    }
                } else {
                    if (current < 0x20) throw error("Unescaped control character in string");
                    value.append(current);
                }
            }
            throw error("Unterminated string");
        }

        private char readUnicodeEscape() {
            if (position + 4 > source.length()) throw error("Incomplete Unicode escape");
            String hex = source.substring(position, position + 4);
            try {
                char result = (char) Integer.parseInt(hex, 16);
                position += 4;
                return result;
            } catch (NumberFormatException e) {
                throw error("Invalid Unicode escape");
            }
        }

        private Object readNumber() {
            int start = position;
            consume('-');
            if (consume('0')) {
                // A leading zero is a complete integer part.
            } else {
                readDigits();
            }
            if (consume('.')) readDigits();
            if (consume('e') || consume('E')) {
                if (!consume('+')) consume('-');
                readDigits();
            }
            if (start == position) throw error("Expected a JSON number");
            try {
                return new BigDecimal(source.substring(start, position));
            } catch (NumberFormatException e) {
                throw error("Invalid JSON number");
            }
        }

        private void readDigits() {
            int start = position;
            while (!isAtEnd() && Character.isDigit(source.charAt(position))) position++;
            if (start == position) throw error("Expected a digit");
        }

        private Object readLiteral(String literal, Object value) {
            if (!source.startsWith(literal, position)) throw error("Invalid JSON value");
            position += literal.length();
            return value;
        }

        private void skipWhitespace() {
            while (!isAtEnd() && Character.isWhitespace(source.charAt(position))) position++;
        }

        private boolean consume(char expected) {
            if (!isAtEnd() && source.charAt(position) == expected) {
                position++;
                return true;
            }
            return false;
        }

        private void expect(char expected) {
            if (!consume(expected)) throw error("Expected '" + expected + "'");
        }

        private boolean isAtEnd() { return position >= source.length(); }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " at JSON character " + position);
        }
    }
}
