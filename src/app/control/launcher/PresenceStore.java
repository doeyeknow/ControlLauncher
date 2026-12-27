/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

public final class PresenceStore {
    private static PresenceBook book;

    private PresenceStore() {
    }

    private static synchronized PresenceBook book(Context context) {
        Presence presence;
        if (book == null) {
            book = new PresenceBook();
            try {
                File file = new File(context.getFilesDir(), "presence.json");
                if (file.exists()) {
                    JSONArray jSONArray = new JSONArray(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
                    long jCurrentTimeMillis = System.currentTimeMillis();
                    for (int i = 0; i < jSONArray.length(); i++) {
                        JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
                        if (jSONObjectOptJSONObject != null && (presence = Presence.parse(jSONObjectOptJSONObject.optString("p", ""))) != null && presence.live(jCurrentTimeMillis)) {
                            book.restore(jSONObjectOptJSONObject.optString("pub", ""), presence);
                        }
                    }
                }
            } catch (Exception e) {
            }
        }
        return book;
    }

    private static synchronized void save(Context context) {
        try {
            JSONArray jSONArray = new JSONArray();
            for (Map.Entry<String, Presence> entry : book(context).snapshot().entrySet()) {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("pub", entry.getKey());
                jSONObject.put("p", Presence.build(entry.getValue().slot, entry.getValue().priv, entry.getValue().wire, entry.getValue().label, entry.getValue().bg, entry.getValue().ts));
                jSONArray.put(jSONObject);
            }
            Files.write(new File(context.getFilesDir(), "presence.json").toPath(), jSONArray.toString().getBytes(StandardCharsets.UTF_8), new OpenOption[0]);
        } catch (Exception e) {
        }
    }

    public static synchronized void put(Context context, String str, Presence presence) {
        if (book(context).put(str, presence, System.currentTimeMillis())) {
            save(context);
        }
    }

    public static synchronized List<PresenceBook.Entry> live(Context context) {
        List<PresenceBook.Entry> listLive;
        listLive = book(context).live(System.currentTimeMillis());
        save(context);
        return listLive;
    }
}
