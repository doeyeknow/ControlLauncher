/* M1 provenance: exact-patch-java. Verbatim from patches/src/PrivateWalkie271.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import org.json.JSONObject;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 3.271 (Tim): when a channel is made private, add a
 * private channel to the ring while keeping the public
 * channel too; if there are private channels, a divider
 * with private channels first, then public. Plus live
 * walkie audio for background/subscribed channels.
 *
 * Model: slots 1..50. A private slot emits BOTH a
 * private item (encoded = slot) in the private section
 * and a public counterpart (encoded = slot+100) in the
 * public section. Tuning the counterpart sets a public
 * override for that slot (persisted), so Profile.
 * isPrivate reports false for it and every channel-id /
 * key / label derivation treats the tuned channel as
 * the public one. Tuning any normal/private item clears
 * the override. Divider encoded 0, label "Public".
 *
 * Live audio: tuned/ring channels already played relay
 * chunks live (3.247); subscribed/background channels
 * in SubscriptionService only played the assembled
 * clip at spurt end. playBackgroundLive decodes the
 * playable chunks as they arrive into a streaming
 * AudioTrack (16kHz mono PCM16, same as WalkiePage)
 * and wasLivePlayed suppresses the assembled replay.
 */
public final class PrivateWalkie271 {

    public static final String MARKER =
            "private-walkie-live-3.271";
    public static final int PUBLIC_OFFSET = 100;
    public static final int DIVIDER = 0;
    private static final String PREF = "walkie_public_override";

    private static int publicOverrideSlot = -1;
    private static boolean overrideLoaded;

    private PrivateWalkie271() {}

    // ---- pure order/encoding (harness-tested) ----

    /** Encoded ring order: private first, divider, public. */
    public static int[] encodedOrder(boolean[] priv) {
        List<Integer> out = new ArrayList<>();
        boolean anyPrivate = false;
        for (int s = 1; s <= 50; s++) {
            if (priv != null && s < priv.length && priv[s]) {
                anyPrivate = true;
                out.add(s);
            }
        }
        if (anyPrivate) out.add(DIVIDER);
        for (int s = 1; s <= 50; s++) {
            boolean p = priv != null && s < priv.length && priv[s];
            out.add(p ? s + PUBLIC_OFFSET : s);
        }
        int[] r = new int[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    public static int decodeSlot(int encoded) {
        if (encoded > PUBLIC_OFFSET) return encoded - PUBLIC_OFFSET;
        return encoded;
    }

    public static boolean isPublicEncoded(int encoded) {
        return encoded > PUBLIC_OFFSET
                && encoded <= PUBLIC_OFFSET + 50;
    }

    public static boolean isDivider(int encoded) {
        return encoded == DIVIDER;
    }

    // ---- public override state ----

    public static synchronized void loadOverride(Context ctx) {
        if (overrideLoaded || ctx == null) return;
        overrideLoaded = true;
        try {
            SharedPreferences sp = prefs(ctx);
            if (sp != null) {
                publicOverrideSlot = sp.getInt(PREF, -1);
            }
        } catch (Throwable ignored) {}
    }

    public static synchronized int publicOverrideSlot() {
        return publicOverrideSlot;
    }

    /** True when this slot JSON is the public counterpart. */
    public static boolean isPublicOverrideFor(JSONObject slot) {
        if (slot == null) return false;
        int n = slot.optInt("number", -1);
        return n > 0 && n == publicOverrideSlot;
    }

    /**
     * Record a tune of an encoded ring item; returns the
     * real slot to tune (0 for divider/no-op).
     */
    public static synchronized int setTuneEncoded(Context ctx,
                                                  int encoded) {
        if (isDivider(encoded)) return 0;
        int slot = decodeSlot(encoded);
        if (slot < 1 || slot > 50) return 0;
        loadOverride(ctx);
        publicOverrideSlot = isPublicEncoded(encoded) ? slot : -1;
        overrideLoaded = true;
        try {
            SharedPreferences sp = prefs(ctx);
            if (sp != null) {
                sp.edit().putInt(PREF, publicOverrideSlot).apply();
            }
        } catch (Throwable ignored) {}
        return slot;
    }

    /**
     * Whether front item encoded needs a (re)tune given
     * the currently tuned slot: yes on slot change, and
     * yes switching private<->public of the same slot.
     */
    public static synchronized boolean shouldTune(Context ctx,
                                                  int encoded,
                                                  int currentSlot) {
        if (isDivider(encoded)) return false;
        int slot = decodeSlot(encoded);
        if (slot < 1 || slot > 50) return false;
        if (slot != currentSlot) return true;
        loadOverride(ctx);
        boolean wantPublic = isPublicEncoded(encoded);
        boolean nowPublic = publicOverrideSlot == slot;
        return wantPublic != nowPublic;
    }

    private static SharedPreferences prefs(Context ctx)
            throws Exception {
        Class<?> p = Class.forName("app.control.launcher.Prefs");
        return (SharedPreferences) p.getMethod("get", Context.class)
                .invoke(null, ctx);
    }

    // ---- ring items (reflection: RingItems/Profile/Ui) ----

    @SuppressWarnings("unchecked")
    public static List<Object> buildItems(Context ctx,
                                          int[][] counts) {
        List<Object> out = new ArrayList<>();
        try {
            loadOverride(ctx);
            boolean[] priv = new boolean[51];
            String[] labels = new String[51];
            Class<?> profile = Class.forName(
                    "app.control.launcher.Profile");
            Method slotM = profile.getMethod("slot",
                    Context.class, int.class);
            for (int s = 1; s <= 50; s++) {
                JSONObject obj = (JSONObject) slotM.invoke(null, ctx, s);
                if (obj != null) {
                    // Raw mode, not override-aware isPrivate:
                    // the ring must show both variants.
                    priv[s] = "private".equals(obj.optString("mode"));
                    labels[s] = obj.optString("label", "");
                } else {
                    labels[s] = "";
                }
            }
            int accent = 0;
            try {
                Class<?> ui = Class.forName("app.control.launcher.Ui");
                accent = ui.getField("ACCENT").getInt(null);
            } catch (Throwable ignored) {}
            Class<?> itemCls = Class.forName(
                    "app.control.launcher.RingItems$Item");
            Class<?> actionCls = Class.forName(
                    "app.control.launcher.RingItems$Action");
            Method tune = actionCls.getMethod("tuneChannel", int.class);
            Method number = itemCls.getMethod("number", String.class,
                    String.class, int.class, actionCls);
            Field dividerF = itemCls.getField("divider");
            for (int encoded : encodedOrder(priv)) {
                if (isDivider(encoded)) {
                    Object item = number.invoke(null, "Public", "—",
                            0, tune.invoke(null, 0));
                    dividerF.setBoolean(item, true);
                    out.add(item);
                    continue;
                }
                int slot = decodeSlot(encoded);
                boolean pub = isPublicEncoded(encoded);
                String label;
                if (pub) {
                    label = "Open";
                } else if (labels[slot] != null
                        && !labels[slot].isEmpty()) {
                    label = labels[slot];
                } else {
                    label = priv[slot] ? "Private" : "Open";
                }
                if (!pub && counts != null && slot < counts.length
                        && counts[slot] != null
                        && counts[slot].length > 1) {
                    int n = counts[slot][0] + counts[slot][1];
                    if (n > 0) label = label + " · " + n;
                }
                int color = (!pub && priv[slot]) ? accent : 0;
                out.add(number.invoke(null, label,
                        String.valueOf(slot), color,
                        tune.invoke(null, encoded)));
            }
        } catch (Throwable t) {
            // Never leave the walkie ring empty on failure:
            // plain public 1..50 via the same reflection if
            // possible, else empty (caller keeps old items
            // only if it checks; hosts replace unconditionally,
            // so this fallback matters).
            if (out.size() < 50) {
                // 3.286: partial build (reflection
                // failure mid-loop) returned a
                // truncated ring; hosts replace
                // unconditionally. Fall back to
                // plain 1..50 unless complete.
                out.clear();
                try {
                    Class<?> itemCls = Class.forName(
                            "app.control.launcher.RingItems$Item");
                    Class<?> actionCls = Class.forName(
                            "app.control.launcher.RingItems$Action");
                    Method tune = actionCls.getMethod(
                            "tuneChannel", int.class);
                    Method number = itemCls.getMethod("number",
                            String.class, String.class, int.class,
                            actionCls);
                    for (int s = 1; s <= 50; s++) {
                        out.add(number.invoke(null, "Open",
                                String.valueOf(s), 0,
                                tune.invoke(null, s)));
                    }
                } catch (Throwable ignored) {}
            }
        }
        return out;
    }

    // ---- background live audio ----

    private static AudioTrack track;
    private static long trackWriteGen286;
    private static final Map<String, Long>
            decoderAt286 = new HashMap<>();
    private static final Map<String, Object> decoders =
            new HashMap<>();
    private static final Map<String, OpusLive380.Decoder>
            opusDecoders380 = new HashMap<>();
    private static final Set<String> livePlayedSpurts =
            new HashSet<>();

    /**
     * Play playable relay chunks live for a subscribed/
     * background channel. result/decoded are LiveRelay$
     * Result / RelayIngest$Decoded (reflection).
     * Returns true if any chunk was played live.
     */
    public static synchronized boolean playBackgroundLive(
            Context ctx, Object result, Object decoded,
            String sender) {
        return playBackgroundLive(ctx, result, decoded,
                sender, 0);
    }

    /** 3.383: slot tags waveform + popup audio. */
    public static synchronized boolean playBackgroundLive(
            Context ctx, Object result, Object decoded,
            String sender, int slot383) {
        try {
            if (ctx == null || result == null || decoded == null) {
                return false;
            }
            if (Boolean.TRUE.equals(field(result, "duplicate"))) {
                return false;
            }
            List<?> playable = (List<?>) field(result, "playable");
            if (playable == null || playable.isEmpty()) return false;
            Object live = field(decoded, "live");
            String spurt = live == null ? ""
                    : String.valueOf(field(live, "spurtId"));
            String key = String.valueOf(sender) + "|" + spurt;
            // 3.286: expire decoders whose spurt
            // never completed (map leak).
            long now286 = System.currentTimeMillis();
            java.util.Iterator<Map.Entry<String,
                    Long>> it286 = decoderAt286
                    .entrySet().iterator();
            while (it286.hasNext()) {
                Map.Entry<String, Long> e286 =
                        it286.next();
                if (now286 - e286.getValue()
                        > 30000L) {
                    decoders.remove(e286.getKey());
                    it286.remove();
                }
            }
            Object decoder = decoders.get(key);
            if (decoder == null) {
                decoder = Class.forName("app.control.launcher.Adpcm")
                        .getDeclaredConstructor().newInstance();
                decoders.put(key, decoder);
                decoderAt286.put(key, now286);
            }
            Method decode = decoder.getClass().getMethod("decode",
                    byte[].class, int.class);
            // 3.379: shared jitter player instead of
            // direct track.write on the poll thread
            // (100ms buffer, no prebuffer = choppy).
            LiveAudio379.begin(ctx);
            boolean played = false;
            for (Object chunk : playable) {
                byte[] adpcm = (byte[]) field(chunk, "adpcm");
                int samples = ((Number) field(chunk, "samples"))
                        .intValue();
                if (adpcm == null || samples <= 0) continue;
                short[] pcm;
                Object codec380 = null;
                try {
                    codec380 = field(chunk, "codec");
                } catch (Throwable ignored) {}
                if ("opus".equals(codec380)) {
                    OpusLive380.Decoder od =
                            opusDecoders380.get(key);
                    if (od == null) {
                        od = OpusLive380.Decoder.create();
                        if (od != null) {
                            opusDecoders380.put(key, od);
                        }
                    }
                    pcm = od == null ? null
                            : od.decodeChunk(adpcm);
                    if (pcm != null
                            && pcm.length > samples) {
                        short[] cut =
                                new short[samples];
                        System.arraycopy(pcm, 0, cut, 0,
                                samples);
                        pcm = cut;
                    }
                } else {
                    pcm = (short[]) decode.invoke(decoder,
                            adpcm, samples);
                    // 3.379: 8k live chunks upsample to
                    // the player's 16k.
                    try {
                        int rate = ((Number) field(chunk, "rate"))
                                .intValue();
                        if (rate == 8000 && pcm != null) {
                            pcm = LiveRelay.upsample8to16(pcm);
                        }
                    } catch (Throwable ignored) {}
                }
                if (pcm == null || pcm.length == 0) continue;
                byte[] bytes = new byte[pcm.length * 2];
                for (int i = 0; i < pcm.length; i++) {
                    bytes[i * 2] = (byte) (pcm[i] & 0xff);
                    bytes[i * 2 + 1] = (byte) ((pcm[i] >> 8) & 0xff);
                }
                LiveAudio379.enqueue(ctx, bytes, slot383);
                trackWriteGen286++;
                played = true;
            }
            if (played && !spurt.isEmpty()) {
                livePlayedSpurts.add(spurt);
                if (livePlayedSpurts.size() > 64) {
                    livePlayedSpurts.clear();
                    livePlayedSpurts.add(spurt);
                }
            }
            if (Boolean.TRUE.equals(field(result, "complete"))) {
                decoders.remove(key);
                OpusLive380.Decoder odDone =
                        opusDecoders380.remove(key);
                if (odDone != null) odDone.release();
                decoderAt286.remove(key);
                // 3.379: drain, don't cut the tail.
                LiveAudio379.endOfSpurt();
            }
            return played;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Suppress assembled replay for a live-played spurt. */
    public static synchronized boolean wasLivePlayed(Object decoded) {
        try {
            Object live = decoded == null ? null
                    : field(decoded, "live");
            if (live == null) return false;
            String spurt = String.valueOf(field(live, "spurtId"));
            return livePlayedSpurts.contains(spurt);
        } catch (Throwable t) {
            return false;
        }
    }

    private static void ensureTrack(Context ctx) {
        try {
            // Same live hold as WalkiePage (focus + wakelock).
            try {
                Class<?> vp = Class.forName(
                        "app.control.launcher.VoicePlayer");
                vp.getMethod("raiseToMax", Context.class)
                        .invoke(null, ctx);
                vp.getMethod("holdLive", Context.class)
                        .invoke(null, ctx);
            } catch (Throwable ignored) {}
            if (track != null
                    && track.getState() == AudioTrack.STATE_INITIALIZED) {
                if (track.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) {
                    track.play();
                }
                return;
            }
            int min = AudioTrack.getMinBufferSize(16000,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT);
            int buf = Math.max(min, 3200);
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(
                                    AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(
                                    AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(16000)
                            .setChannelMask(
                                    AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(buf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setPerformanceMode(
                            AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    .build();
            track.play();
        } catch (Throwable t) {
            track = null;
        }
    }

    private static void releaseLater(final Context ctx) {
        final Context app = ctx.getApplicationContext();
        // 3.286: generation token -- a new spurt
        // starting inside the 600ms window lost
        // its track mid-audio to this release.
        final long gen286 = trackWriteGen286;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    Thread.sleep(600L);
                } catch (Throwable ignored) {}
                boolean released286 = false;
                synchronized (PrivateWalkie271.class) {
                    if (gen286 != trackWriteGen286) {
                        return;
                    }
                    try {
                        if (track != null) {
                            track.stop();
                            track.release();
                            track = null;
                            released286 = true;
                        }
                    } catch (Throwable ignored) {}
                }
                if (!released286) return;
                try {
                    Class<?> vp = Class.forName(
                            "app.control.launcher.VoicePlayer");
                    vp.getMethod("releaseLive", Context.class)
                            .invoke(null, app);
                } catch (Throwable ignored) {}
            }
        }, "walkie-bg-live-release");
        t.setDaemon(true);
        t.start();
    }

    private static Object field(Object obj, String name)
            throws Exception {
        Field f = obj.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(obj);
    }
}
