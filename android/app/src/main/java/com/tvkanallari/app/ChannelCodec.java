package com.tvkanallari.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

/** Masaüstü yedekleri, hedef sıraları ve CSV çıktılarıyla ortak dosya biçimi. */
public final class ChannelCodec {
    private ChannelCodec() {}

    public static ChannelDocument parse(String text) throws JSONException {
        String value = text.replaceFirst("^\\uFEFF", "").trim();
        if (value.isEmpty()) throw new IllegalArgumentException("Empty file");
        return value.startsWith("{") || value.startsWith("[") ? fromJson(value) : fromCsv(value);
    }

    private static ChannelDocument fromJson(String text) throws JSONException {
        JSONObject root = text.startsWith("[") ? new JSONObject().put("channels", new JSONArray(text)) : new JSONObject(text);
        JSONArray rows = root.getJSONArray("channels");
        if (rows.length() == 0 || rows.length() > 10000) throw new IllegalArgumentException("Invalid channel count (1–10000)");
        ArrayList<Channel> channels = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            String field = row.has("number") ? "number" : "oldNumber";
            Integer number = row.isNull(field) ? null : exactInt(row.get(field));
            long id = row.has("id") ? exactLong(row.get("id")) : i + 1;
            Boolean scrambled = row.has("scrambled") && !row.isNull("scrambled") ? row.getBoolean("scrambled") : null;
            channels.add(new Channel(id, row.getString("name"), number, scrambled));
        }
        ChannelDocument doc = new ChannelDocument(root.optString("device", "Imported file"), root.optString("source", "file"), root.optString("readAt", Instant.now().toString()), channels);
        if (root.has("order")) {
            JSONArray order = root.getJSONArray("order");
            HashMap<Long, Channel> byId = new HashMap<>();
            for (Channel c : channels) byId.put(c.id, c);
            ArrayList<Channel> next = new ArrayList<>();
            HashSet<Long> seen = new HashSet<>();
            for (int i = 0; i < order.length(); i++) {
                long id = exactLong(order.get(i));
                if (!byId.containsKey(id) || !seen.add(id)) throw new IllegalArgumentException("Invalid order");
                next.add(byId.get(id));
            }
            if (next.size() != channels.size()) throw new IllegalArgumentException("Order must contain all channels");
            doc = doc.reordered(next);
        }
        return doc;
    }

    private static long exactLong(Object value) {
        if (value instanceof Boolean || !(value instanceof Number || value instanceof String)) throw new IllegalArgumentException("Invalid integer");
        try { return Long.parseLong(value.toString()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Invalid integer", e); }
    }

    private static int exactInt(Object value) {
        long n = exactLong(value);
        if (n < 0 || n > 99999) throw new IllegalArgumentException("Invalid channel number");
        return (int) n;
    }

    public static String json(ChannelDocument doc) throws JSONException {
        JSONArray channels = new JSONArray();
        JSONArray order = new JSONArray();
        for (Channel c : doc.baseline()) {
            JSONObject row = new JSONObject().put("id", c.id).put("name", c.name)
                .put("number", c.number == null ? JSONObject.NULL : c.number)
                .put("numberSource", c.number == null ? "unknown" : "exact");
            if (c.scrambled != null) row.put("scrambled", c.scrambled);
            channels.put(row);
        }
        for (Channel c : doc.channels) order.put(c.id);
        return new JSONObject().put("schemaVersion", 1).put("device", doc.device).put("source", doc.source)
            .put("readAt", doc.readAt).put("channels", channels).put("order", order).put("warnings", new JSONArray()).toString(2);
    }

    public static String csv(ChannelDocument doc) {
        StringBuilder out = new StringBuilder("\uFEFFsira;yeni_numara;kanal_adi;kanal_id;eski_numara;sifreli\r\n");
        int index = 1;
        for (Channel c : doc.channels) {
            out.append(index).append(';').append(index++).append(';').append(quote(c.name)).append(';').append(c.id).append(';')
                .append(c.number == null ? "" : c.number).append(';')
                .append(c.scrambled == null ? "" : c.scrambled ? "evet" : "hayir").append("\r\n");
        }
        return out.toString();
    }

    private static String quote(String s) { return "\"" + s.replace("\"", "\"\"") + "\""; }

    private static ChannelDocument fromCsv(String text) {
        String first = text.split("\\r?\\n", 2)[0];
        char separator = first.contains(";") ? ';' : first.contains("\t") ? '\t' : ',';
        List<List<String>> rows = csvRows(text, separator);
        List<String> header = rows.remove(0);
        int name = column(header, "kanal_adi", "name", "ad");
        int id = column(header, "kanal_id", "id");
        int number = column(header, "eski_numara", "mevcut_numara", "number", "oldnumber");
        int scrambled = column(header, "sifreli", "scrambled");
        if (name < 0) throw new IllegalArgumentException("CSV requires kanal_adi or name");
        ArrayList<Channel> channels = new ArrayList<>();
        for (List<String> row : rows) {
            String num = cell(row, number), key = cell(row, id), encrypted = cell(row, scrambled);
            Boolean locked = encrypted.isEmpty() ? null : encrypted.equalsIgnoreCase("evet") || encrypted.equalsIgnoreCase("true") || encrypted.equals("1");
            channels.add(new Channel(key.isEmpty() ? channels.size() + 1 : exactLong(key), cell(row, name), num.isEmpty() ? null : exactInt(num), locked));
        }
        return new ChannelDocument("Imported CSV", "file", Instant.now().toString(), channels);
    }

    private static String cell(List<String> row, int at) { return at < 0 || at >= row.size() ? "" : row.get(at).trim(); }
    private static int column(List<String> header, String... names) {
        for (String name : names) for (int i = 0; i < header.size(); i++) if (header.get(i).trim().equalsIgnoreCase(name)) return i;
        return -1;
    }

    static List<List<String>> csvRows(String text, char separator) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false, closed = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') { value.append('"'); i++; }
                    else { quoted = false; closed = true; }
                } else value.append(c);
            } else if (c == separator || c == '\n' || c == '\r') {
                row.add(value.toString()); value.setLength(0); closed = false;
                if (c != separator) {
                    if (row.stream().anyMatch(s -> !s.trim().isEmpty())) rows.add(row);
                    if (rows.size() > 10001) throw new IllegalArgumentException("Too many CSV rows");
                    row = new ArrayList<>();
                    if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') i++;
                }
            } else if (c == '"' && value.length() == 0 && !closed) quoted = true;
            else {
                if (closed && !Character.isWhitespace(c)) throw new IllegalArgumentException("Invalid CSV quoting");
                value.append(c);
            }
        }
        if (quoted) throw new IllegalArgumentException("Unclosed CSV quote");
        row.add(value.toString());
        if (row.stream().anyMatch(s -> !s.trim().isEmpty())) rows.add(row);
        if (rows.isEmpty()) throw new IllegalArgumentException("Empty CSV");
        return rows;
    }
}
