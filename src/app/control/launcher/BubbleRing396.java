package app.control.launcher;

/**
 * 3.396 (Tim): Messages ring redo -- every
 * conversation is a holographic message bubble.
 * Pulling the phone forward inflates the selected
 * bubble into the message log; tilting left/right
 * moves through the messages; bubbles/messages
 * get smaller and fainter as they go back (depth).
 * At the end (oldest) of the conversation are
 * Delete / Archive buttons; the other side of the
 * bubble (pull forward again) is the most recent
 * message with a reply box + keyboard.
 * Module bubble_messages default ON; OFF returns
 * the folder ring exactly.
 * Pure helpers here, harness-tested.
 */
public final class BubbleRing396 {

    public static final String MARKER =
            "bubble-messages-3.396";

    private BubbleRing396() {}

    /** Depth scale: front 1, each step back
     *  smaller. offset = signed distance from
     *  focus (messages or ring items). */
    public static float depthScale(float offset) {
        if (!Float.isFinite(offset)) return 0.4f;
        float d = Math.abs(offset);
        return 1f / (1f + d * 0.38f);
    }

    /** Depth alpha 0..255, fainter going back. */
    public static int depthAlpha(float offset) {
        float s = depthScale(offset);
        int a = Math.round(70f + 185f * s * s);
        return Math.max(45, Math.min(255, a));
    }

    /** Ring bubble scale from ring angle:
     *  front (angle 0) biggest, back smallest. */
    public static float ringBubbleScale(
            double angleRad) {
        double c = Math.cos(angleRad); // 1 front
        return (float) (0.55 + 0.45 * (c * 0.5 + 0.5));
    }

    public static int ringBubbleAlpha(
            double angleRad) {
        double c = Math.cos(angleRad);
        int a = (int) Math.round(
                80 + 175 * (c * 0.5 + 0.5));
        return Math.max(60, Math.min(255, a));
    }

    /** Inflate preview 0..1 as pressure fraction
     *  rises toward the 80% enter band: the
     *  selected bubble inflates before it opens. */
    public static float inflateProgress(
            float fraction) {
        if (!Float.isFinite(fraction)) return 0f;
        return Math.max(0f, Math.min(1f,
                fraction / 0.80f));
    }

    /** Tilt left/right velocity, items/sec.
     *  rollDeltaDeg from the neutral captured at
     *  ring/thread open; 3deg deadzone (rest
     *  guard), capped so a hard tilt cannot
     *  blast past the log. Right tilt = newer /
     *  next, left tilt = older / previous. */
    public static float rollVelocity(
            float rollDeltaDeg) {
        if (!Float.isFinite(rollDeltaDeg)) {
            return 0f;
        }
        float d = Math.abs(rollDeltaDeg) - 3f;
        if (d <= 0f) return 0f;
        float v = Math.min(4f, d * 0.14f);
        return rollDeltaDeg > 0f ? v : -v;
    }

    /** Delete/Archive live at the end of the
     *  conversation: shown once focus reaches
     *  the oldest message. */
    public static boolean endButtonsVisible(
            float focus, int count) {
        return count > 0 && Float.isFinite(focus)
                && focus < 0.5f;
    }

    /** Spectrum hue per conversation index so
     *  bubbles read holographic, not flat. */
    public static int bubbleColor(int index,
            boolean sent) {
        int[] palette = {
            0xFF35E0FF, 0xFF7C6CFF, 0xFFFF5DA2,
            0xFF4DFF9D, 0xFFFFC24D, 0xFF4DA3FF,
            0xFFB44DFF, 0xFF4DFFE0
        };
        if (sent) return 0xFF35E0FF;
        int i = ((index % palette.length)
                + palette.length) % palette.length;
        return palette[i];
    }

    /** Wrap text to maxLines at maxChars,
     *  ellipsizing the last line. Pure. */
    public static java.util.List<String> wrap(
            String text, int maxChars,
            int maxLines) {
        java.util.List<String> out =
                new java.util.ArrayList<>();
        if (text == null || maxChars < 4
                || maxLines < 1) {
            return out;
        }
        String[] words = text.replace('\n', ' ')
                .split("\\s+");
        StringBuilder line = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            if (line.length() == 0) {
                line.append(w);
            } else if (line.length() + 1
                    + w.length() <= maxChars) {
                line.append(' ').append(w);
            } else {
                out.add(line.toString());
                if (out.size() >= maxLines) {
                    return ellipsize(out, maxChars);
                }
                line = new StringBuilder(w);
            }
            while (line.length() > maxChars) {
                out.add(line.substring(0, maxChars));
                if (out.size() >= maxLines) {
                    return ellipsize(out, maxChars);
                }
                line = new StringBuilder(
                        line.substring(maxChars));
            }
        }
        if (line.length() > 0
                && out.size() < maxLines) {
            out.add(line.toString());
        }
        return out;
    }

    private static java.util.List<String> ellipsize(
            java.util.List<String> lines,
            int maxChars) {
        if (!lines.isEmpty()) {
            String last = lines.get(lines.size() - 1);
            if (last.length() > maxChars - 1) {
                last = last.substring(0,
                        Math.max(0, maxChars - 1));
            }
            lines.set(lines.size() - 1, last + "…");
        }
        return lines;
    }

    /** Normalize a person name for grouping:
     *  lower, letters/digits/spaces only. */
    public static String normalizeName(String n) {
        if (n == null) return "";
        String t = n.toLowerCase(java.util.Locale.US)
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ").trim();
        return t;
    }

    /** Last-10-digits phone key, or "". */
    public static String phoneKey(String a) {
        if (a == null) return "";
        String d = a.replaceAll("[^0-9]", "");
        if (d.length() < 7) return "";
        return d.length() > 10
                ? d.substring(d.length() - 10) : d;
    }

    /** Email inside "Name <a@b>" or bare, or "". */
    public static String emailOf(String a) {
        if (a == null) return "";
        java.util.regex.Matcher m = java.util.regex
                .Pattern.compile(
                        "[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+"
                                + "\\.[A-Za-z]{2,}")
                .matcher(a);
        return m.find() ? m.group()
                .toLowerCase(java.util.Locale.US) : "";
    }

    /** Group key: contact id wins, then email,
     *  then phone, then normalized name. Generic
     *  labels never group. Pure. */
    public static String groupKey(String contactId,
            String displayName, String address) {
        if (contactId != null
                && !contactId.isEmpty()) {
            return "contact:" + contactId;
        }
        String em = emailOf(address);
        if (em.isEmpty()) em = emailOf(displayName);
        // Email alone groups only with a name, so
        // two senders sharing a list address with
        // different names stay apart via name key
        // below when a real name exists.
        String name = normalizeName(displayName);
        if (name.isEmpty()) {
            name = normalizeName(address);
        }
        if (!name.isEmpty()
                && !"unknown".equals(name)
                && !"mms".equals(name)
                && name.length() >= 2
                && !name.matches("[0-9 ]+")) {
            return "name:" + name;
        }
        if (!em.isEmpty()) return "email:" + em;
        String ph = phoneKey(address);
        if (!ph.isEmpty()) return "phone:" + ph;
        return "addr:" + (address == null ? ""
                : address.trim().toLowerCase(
                        java.util.Locale.US));
    }

    /** Source label for a package/category. */
    public static String sourceLabel(String pkg,
            String category, String origin) {
        String p = pkg == null ? "" : pkg;
        if (p.contains("orca")
                || p.contains("messenger")) {
            return "Messenger";
        }
        if (p.equals("com.google.android.gm")
                || p.contains("outlook")
                || p.contains("yahoo.mobile")
                || "email".equals(category)) {
            return "Email";
        }
        if (p.contains("whatsapp")) return "WhatsApp";
        if (p.contains("telegram")) return "Telegram";
        if (p.contains("signal")) return "Signal";
        if (origin != null
                && origin.toLowerCase(
                        java.util.Locale.US)
                        .contains("sms")) {
            return "SMS";
        }
        if (origin != null
                && origin.toLowerCase(
                        java.util.Locale.US)
                        .contains("mms")) {
            return "MMS";
        }
        return p.isEmpty() ? "App" : "App";
    }
}
