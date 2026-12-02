package com.tvkanallari.app;

import android.content.Context;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.JSONException;
import org.json.JSONObject;

public final class DocumentStore {
    private final File directory;
    public DocumentStore(Context context) { directory = context.getFilesDir(); }

    public synchronized ChannelDocument load() throws IOException, JSONException {
        AtomicFile file = new AtomicFile(new File(directory, "channels.json"));
        if (!file.getBaseFile().exists()) return null;
        return ChannelCodec.parse(new String(file.readFully(), StandardCharsets.UTF_8));
    }

    public synchronized void save(ChannelDocument doc, boolean backup) throws IOException, JSONException {
        if (backup) {
            ChannelDocument previous = load();
            if (previous != null) write("previous-channels.json", ChannelCodec.json(previous));
        }
        write("channels.json", ChannelCodec.json(doc));
    }

    public synchronized ChannelDocument previous() throws IOException, JSONException {
        return ChannelCodec.parse(new String(new AtomicFile(new File(directory, "previous-channels.json")).readFully(), StandardCharsets.UTF_8));
    }

    public synchronized void operation(String state, String message) {
        try {
            write("last-operation.json", new JSONObject().put("state", state).put("message", message).put("at", java.time.Instant.now().toString()).toString());
        } catch (IOException | JSONException ignored) {
            // Kanal verisini kaydetme hataları çağırana iletilir; günlük hatası ekran işlemi başlatmaz.
        }
    }

    public synchronized String lastOperation() {
        try {
            JSONObject value = new JSONObject(new String(new AtomicFile(new File(directory, "last-operation.json")).readFully(), StandardCharsets.UTF_8));
            return value.optString("message");
        } catch (IOException | JSONException ignored) { return ""; }
    }

    private void write(String name, String body) throws IOException {
        AtomicFile file = new AtomicFile(new File(directory, name));
        FileOutputStream stream = file.startWrite();
        try { stream.write(body.getBytes(StandardCharsets.UTF_8)); file.finishWrite(stream); }
        catch (IOException e) { file.failWrite(stream); throw e; }
    }
}
