/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.apache.commons.lang3.concurrent.AbstractCircuitBreaker;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONArray;
import org.json.JSONObject;

public final class Profile {
    public static final int BANK_SIZE = 50;
    public static final int CURRENT_VERSION = 1;
    public static final String DEFAULT_HOMEPAGE = "https://launcher.eyeknow.app";
    private static final String FILE_NAME = "profile.json";
    private static final String LEGACY_DEFAULT_HOMEPAGE = "https://duckduckgo.com";
    private static File file;
    private static JSONObject root;

    private Profile() {
    }

    public static synchronized JSONObject load(Context context) {
        if (root != null) {
            return root;
        }
        file = new File(context.getFilesDir(), FILE_NAME);
        JSONObject jSONObjectDefaultProfile = null;
        if (file.exists()) {
            try {
                FileInputStream fileInputStream = new FileInputStream(file);
                try {
                    int length = (int) file.length();
                    byte[] bArr = new byte[length];
                    int i = 0;
                    while (i < length) {
                        int i2 = fileInputStream.read(bArr, i, length - i);
                        if (i2 < 0) {
                            break;
                        }
                        i += i2;
                    }
                    JSONObject jSONObject = new JSONObject(new String(bArr, 0, i, StandardCharsets.UTF_8));
                    fileInputStream.close();
                    jSONObjectDefaultProfile = jSONObject;
                } catch (Throwable th) {
                    try {
                        fileInputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Exception e) {
            }
        }
        if (jSONObjectDefaultProfile == null) {
            jSONObjectDefaultProfile = defaultProfile();
        }
        root = jSONObjectDefaultProfile;
        if (normalize(root)) {
            save(context);
        }
        return root;
    }

    public static boolean exists(Context context) {
        return new File(context.getFilesDir(), FILE_NAME).exists();
    }

    public static synchronized void save(Context context) {
        load(context);
        try {
            File file2 = new File(context.getFilesDir(), "profile.json.tmp");
            FileOutputStream fileOutputStream = new FileOutputStream(file2);
            try {
                fileOutputStream.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
                fileOutputStream.close();
                if (!file2.renameTo(file)) {
                    FileOutputStream fileOutputStream2 = new FileOutputStream(file);
                    try {
                        fileOutputStream2.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
                        fileOutputStream2.close();
                    } catch (Throwable th) {
                        try {
                            fileOutputStream2.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                        throw th;
                    }
                }
            } catch (Throwable th3) {
                try {
                    fileOutputStream.close();
                } catch (Throwable th4) {
                    th3.addSuppressed(th4);
                }
                throw th3;
            }
        } catch (Exception e) {
        }
    }

    public static synchronized String install(Context context, JSONObject jSONObject) {
        int iOptInt = jSONObject.optInt("version", -1);
        if (iOptInt < 0) {
            return "That file is not a Control profile (no version).";
        }
        if (iOptInt > 1) {
            return "That profile was made by a newer version of Control (v" + iOptInt + "). Update the app first.";
        }
        // 3.395 profile-vault-3.395: restore
        // password vault + authenticator from
        // the encrypted profile envelope.
        String vault395 = jSONObject.optString(
                "passwordVault395", "");
        jSONObject.remove("passwordVault395");
        root = jSONObject;
        normalize(root);
        save(context);
        if (!vault395.isEmpty()) {
            Vault394.importEncrypted(context, vault395);
        }
        BridgeAutoStart.applyProfileIntent(context, root);
        return null;
    }

    public static synchronized JSONObject snapshot(Context context) {
        load(context);
        try {
            JSONObject snap = new JSONObject(root.toString());
            // Contacts + relay/mesh account keys
            // already ride in root; add the
            // encrypted password vault (entries
            // + TOTP authenticator) so profile
            // export/import restores everything.
            // Vault stays master-password
            // encrypted inside the profile file.
            try {
                if (Vault394.exists(context)) {
                    String vault = Vault394.exportEncrypted(context);
                    if (vault != null) {
                        snap.put("passwordVault395", vault);
                    }
                }
            } catch (Throwable ignored) {
            }
            return snap;
        } catch (Exception e) {
            return root;
        }
    }

    public static JSONObject defaultProfile() {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("version", 1);
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put(Prefs.KEY_FAVORITES, new JSONArray());
            jSONObject2.put("showClock", true);
            jSONObject.put("launcher", jSONObject2);
            JSONObject jSONObject3 = new JSONObject();
            jSONObject3.put("mutedApps", new JSONArray());
            jSONObject.put("notifications", jSONObject3);
            JSONObject jSONObject4 = new JSONObject();
            jSONObject4.put("upstreamDns", "1.1.1.1");
            jSONObject4.put("bypassApps", new JSONArray());
            jSONObject.put("filter", jSONObject4);
            JSONObject jSONObject5 = new JSONObject();
            jSONObject5.put("jsEnabled", true);
            jSONObject5.put("homepage", DEFAULT_HOMEPAGE);
            jSONObject5.put("bookmarks", new JSONArray());
            jSONObject.put("browser", jSONObject5);
            JSONObject jSONObject6 = new JSONObject();
            jSONObject6.put("seed", "");
            jSONObject6.put("pub", "");
            jSONObject6.put("cardDmKey", "");
            jSONObject6.put("encSeed", "");
            jSONObject6.put("encPub", "");
            jSONObject.put("relay", jSONObject6);
            jSONObject.put("contacts", new JSONArray());
            JSONObject jSONObject7 = new JSONObject();
            jSONObject7.put("avatar", "");
            jSONObject7.put("websites", new JSONArray());
            jSONObject7.put("cardNotes", "");
            jSONObject.put("card", jSONObject7);
            jSONObject.put("chats", new JSONArray());
            JSONObject jSONObject8 = new JSONObject();
            jSONObject8.put("displayName", "");
            jSONObject8.put("key", randomKeyB64());
            jSONObject.put(AudioKeyListenActivity.EXPECT_MESH, jSONObject8);
            jSONObject.put("channels", new JSONArray());
            JSONObject jSONObject9 = new JSONObject();
            jSONObject9.put("enabled", false);
            jSONObject9.put("secretHash", "");
            jSONObject.put("smsControl", jSONObject9);
            JSONObject jSONObject10 = new JSONObject();
            jSONObject10.put(FinderChrome.SORT_TYPE, Backgrounds.TYPE_SKY);
            jSONObject10.put("value", "Sun & moon cycle");
            jSONObject10.put("scrim", 0);
            jSONObject.put("background", jSONObject10);
        } catch (Exception e) {
        }
        return jSONObject;
    }

    private static boolean normalize(JSONObject jSONObject) {
        byte[] bArrDecode;
        boolean z;
        byte[] bArrDecode2;
        byte[] bArrEncPublicFromPrivate;
        JSONObject jSONObjectDefaultProfile = defaultProfile();
        String[] strArr = {"launcher", "notifications", "filter", "browser", "relay", AudioKeyListenActivity.EXPECT_MESH, "smsControl", "background", "card"};
        for (int i = 0; i < 9; i++) {
            String str = strArr[i];
            if (!jSONObject.has(str) || !(jSONObject.opt(str) instanceof JSONObject)) {
                try {
                    jSONObject.put(str, jSONObjectDefaultProfile.getJSONObject(str));
                } catch (Exception e) {
                }
            }
        }
        if (!jSONObject.has("contacts")) {
            try {
                jSONObject.put("contacts", new JSONArray());
            } catch (Exception e2) {
            }
        }
        if (!jSONObject.has("chats")) {
            try {
                jSONObject.put("chats", new JSONArray());
            } catch (Exception e3) {
            }
        }
        if (!jSONObject.has("channels")) {
            try {
                jSONObject.put("channels", new JSONArray());
            } catch (Exception e4) {
            }
        }
        JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("background");
        if (jSONObjectOptJSONObject != null && Backgrounds.TYPE_COLOR.equals(jSONObjectOptJSONObject.optString(FinderChrome.SORT_TYPE, "")) && "#101613".equalsIgnoreCase(jSONObjectOptJSONObject.optString("value", ""))) {
            try {
                jSONObjectOptJSONObject.put(FinderChrome.SORT_TYPE, Backgrounds.TYPE_SKY);
                jSONObjectOptJSONObject.put("value", "Sun & moon cycle");
            } catch (Exception e5) {
            }
        }
        if (!jSONObject.has("version")) {
            try {
                jSONObject.put("version", 1);
            } catch (Exception e6) {
            }
        }
        JSONObject jSONObjectOptJSONObject2 = jSONObject.optJSONObject(AudioKeyListenActivity.EXPECT_MESH);
        if (jSONObjectOptJSONObject2 != null && jSONObjectOptJSONObject2.optString("key", "").isEmpty()) {
            try {
                jSONObjectOptJSONObject2.put("key", randomKeyB64());
            } catch (Exception e7) {
            }
        }
        JSONObject jSONObjectOptJSONObject3 = jSONObject.optJSONObject("relay");
        if (jSONObjectOptJSONObject3 == null) {
            return false;
        }
        try {
            String strOptString = jSONObjectOptJSONObject3.optString("seed", "");
            byte[] bArr = null;
            if (strOptString.isEmpty()) {
                bArrDecode = null;
            } else {
                try {
                    bArrDecode = Base64.getDecoder().decode(strOptString);
                } catch (Exception e8) {
                    bArrDecode = null;
                }
                if (bArrDecode != null && bArrDecode.length != 32) {
                    bArrDecode = null;
                }
            }
            if (bArrDecode != null) {
                if (jSONObjectOptJSONObject3.optString("pub", "").isEmpty()) {
                    jSONObjectOptJSONObject3.put("pub", RelayKeys.b64Url(RelayKeys.publicFromSeed(bArrDecode)));
                }
                z = false;
            } else {
                byte[][] bArrGenerate = RelayKeys.generate();
                jSONObjectOptJSONObject3.put("seed", Base64.getEncoder().encodeToString(bArrGenerate[0]));
                jSONObjectOptJSONObject3.put("pub", RelayKeys.b64Url(bArrGenerate[1]));
                z = true;
            }
            try {
                if (jSONObjectOptJSONObject3.optString("cardDmKey", "").isEmpty()) {
                    jSONObjectOptJSONObject3.put("cardDmKey", randomKeyB64());
                }
                String strOptString2 = jSONObjectOptJSONObject3.optString("encSeed", "");
                if (!strOptString2.isEmpty()) {
                    try {
                        bArrDecode2 = Base64.getDecoder().decode(strOptString2);
                    } catch (Exception e9) {
                        bArrDecode2 = null;
                    }
                    if (bArrDecode2 == null || bArrDecode2.length == 32) {
                        bArr = bArrDecode2;
                    }
                }
                if (bArr != null) {
                    if (jSONObjectOptJSONObject3.optString("encPub", "").isEmpty() && (bArrEncPublicFromPrivate = RelayKeys.encPublicFromPrivate(bArr)) != null) {
                        jSONObjectOptJSONObject3.put("encPub", RelayKeys.b64Url(bArrEncPublicFromPrivate));
                    }
                    return z;
                }
                byte[][] bArrGenerateEnc = RelayKeys.generateEnc();
                jSONObjectOptJSONObject3.put("encSeed", Base64.getEncoder().encodeToString(bArrGenerateEnc[0]));
                jSONObjectOptJSONObject3.put("encPub", RelayKeys.b64Url(bArrGenerateEnc[1]));
                return true;
            } catch (Exception e10) {
                return z;
            }
        } catch (Exception e11) {
            return false;
        }
    }

    private static String randomKeyB64() {
        byte[] bArr = new byte[32];
        new SecureRandom().nextBytes(bArr);
        return Base64.getEncoder().encodeToString(bArr);
    }

    private static JSONObject section(Context context, String str) {
        JSONObject jSONObjectOptJSONObject = load(context).optJSONObject(str);
        if (jSONObjectOptJSONObject == null) {
            jSONObjectOptJSONObject = new JSONObject();
            try {
                root.put(str, jSONObjectOptJSONObject);
            } catch (Exception e) {
            }
        }
        return jSONObjectOptJSONObject;
    }

    private static Set<String> stringSet(JSONObject jSONObject, String str) {
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray(str);
        if (jSONArrayOptJSONArray != null) {
            for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                String strOptString = jSONArrayOptJSONArray.optString(i, "");
                if (!strOptString.isEmpty()) {
                    linkedHashSet.add(strOptString);
                }
            }
        }
        return linkedHashSet;
    }

    private static void putSet(Context context, JSONObject jSONObject, String str, Set<String> set) {
        try {
            JSONArray jSONArray = new JSONArray();
            Iterator<String> it = set.iterator();
            while (it.hasNext()) {
                jSONArray.put(it.next());
            }
            jSONObject.put(str, jSONArray);
        } catch (Exception e) {
        }
        save(context);
    }

    public static Set<String> favorites(Context context) {
        return stringSet(section(context, "launcher"), Prefs.KEY_FAVORITES);
    }

    public static void setFavorites(Context context, Set<String> set) {
        putSet(context, section(context, "launcher"), Prefs.KEY_FAVORITES, set);
    }

    public static boolean showClock(Context context) {
        return section(context, "launcher").optBoolean("showClock", true);
    }

    public static void setShowClock(Context context, boolean z) {
        try {
            section(context, "launcher").put("showClock", z);
        } catch (Exception e) {
        }
        save(context);
    }

    public static JSONObject background(Context context) {
        return section(context, "background");
    }

    public static void saveBackground(Context context, String str, String str2, int i) {
        try {
            JSONObject jSONObjectSection = section(context, "background");
            if (str == null) {
                str = Backgrounds.TYPE_COLOR;
            }
            jSONObjectSection.put(FinderChrome.SORT_TYPE, str);
            if (str2 == null) {
                str2 = "";
            }
            jSONObjectSection.put("value", str2);
            jSONObjectSection.put("scrim", Math.max(0, Math.min(70, i)));
        } catch (Exception e) {
        }
        save(context);
    }

    public static Set<String> mutedApps(Context context) {
        return stringSet(section(context, "notifications"), "mutedApps");
    }

    public static void setMutedApps(Context context, Set<String> set) {
        putSet(context, section(context, "notifications"), "mutedApps", set);
    }

    public static String upstreamDns(Context context) {
        return section(context, "filter").optString("upstreamDns", "1.1.1.1");
    }

    public static void setUpstreamDns(Context context, String str) {
        try {
            section(context, "filter").put("upstreamDns", str);
        } catch (Exception e) {
        }
        save(context);
    }

    public static Set<String> bypassApps(Context context) {
        return stringSet(section(context, "filter"), "bypassApps");
    }

    public static void setBypassApps(Context context, Set<String> set) {
        putSet(context, section(context, "filter"), "bypassApps", set);
    }

    public static String browserHomepage(Context context) {
        String strOptString = section(context, "browser").optString("homepage", "");
        if (strOptString.isEmpty()) {
            return DEFAULT_HOMEPAGE;
        }
        if (LEGACY_DEFAULT_HOMEPAGE.equals(strOptString)) {
            setBrowserHomepage(context, DEFAULT_HOMEPAGE);
            return DEFAULT_HOMEPAGE;
        }
        return strOptString;
    }

    public static void setBrowserHomepage(Context context, String str) {
        try {
            section(context, "browser").put("homepage", str);
        } catch (Exception e) {
        }
        save(context);
    }

    public static boolean jsEnabled(Context context) {
        return section(context, "browser").optBoolean("jsEnabled", true);
    }

    public static void setJsEnabled(Context context, boolean z) {
        try {
            section(context, "browser").put("jsEnabled", z);
        } catch (Exception e) {
        }
        save(context);
    }

    public static JSONArray bookmarks(Context context) {
        JSONArray jSONArrayOptJSONArray = section(context, "browser").optJSONArray("bookmarks");
        return jSONArrayOptJSONArray != null ? jSONArrayOptJSONArray : new JSONArray();
    }

    public static void addBookmark(Context context, String str, String str2) {
        try {
            JSONArray jSONArrayBookmarks = bookmarks(context);
            for (int i = 0; i < jSONArrayBookmarks.length(); i++) {
                if (str2.equals(jSONArrayBookmarks.getJSONObject(i).optString("url"))) {
                    return;
                }
            }
            JSONObject jSONObject = new JSONObject();
            if (str == null || str.isEmpty()) {
                str = str2;
            }
            jSONObject.put("title", str);
            jSONObject.put("url", str2);
            jSONArrayBookmarks.put(jSONObject);
            section(context, "browser").put("bookmarks", jSONArrayBookmarks);
            save(context);
        } catch (Exception e) {
        }
    }

    public static void removeBookmark(Context context, String str) {
        try {
            JSONArray jSONArrayBookmarks = bookmarks(context);
            JSONArray jSONArray = new JSONArray();
            for (int i = 0; i < jSONArrayBookmarks.length(); i++) {
                JSONObject jSONObject = jSONArrayBookmarks.getJSONObject(i);
                if (!str.equals(jSONObject.optString("url"))) {
                    jSONArray.put(jSONObject);
                }
            }
            section(context, "browser").put("bookmarks", jSONArray);
            save(context);
        } catch (Exception e) {
        }
    }

    public static byte[] relaySeedBytes(Context context) {
        try {
            byte[] bArrDecode = Base64.getDecoder().decode(section(context, "relay").optString("seed", ""));
            if (bArrDecode.length == 32) {
                return bArrDecode;
            }
        } catch (Exception e) {
        }
        return RelayKeys.generate()[0];
    }

    public static String relayPub(Context context) {
        String strOptString = section(context, "relay").optString("pub", "");
        return !strOptString.isEmpty() ? strOptString : RelayKeys.b64Url(RelayKeys.publicFromSeed(relaySeedBytes(context)));
    }

    public static String relayShortFingerprint(Context context) {
        try {
            return RelayKeys.fingerprint(RelayKeys.b64UrlDecode(relayPub(context)));
        } catch (Exception e) {
            return "";
        }
    }

    public static String cardDmKey(Context context) {
        return section(context, "relay").optString("cardDmKey", "");
    }

    public static byte[] encSeedBytes(Context context) {
        try {
            byte[] bArrDecode = Base64.getDecoder().decode(section(context, "relay").optString("encSeed", ""));
            if (bArrDecode.length == 32) {
                return bArrDecode;
            }
        } catch (Exception e) {
        }
        return RelayKeys.generateEnc()[0];
    }

    public static String encPub(Context context) {
        String strOptString = section(context, "relay").optString("encPub", "");
        if (!strOptString.isEmpty()) {
            return strOptString;
        }
        byte[] bArrEncPublicFromPrivate = RelayKeys.encPublicFromPrivate(encSeedBytes(context));
        return bArrEncPublicFromPrivate == null ? "" : RelayKeys.b64Url(bArrEncPublicFromPrivate);
    }

    public static JSONArray chatChannels(Context context) {
        JSONArray jSONArrayOptJSONArray = load(context).optJSONArray("chats");
        return jSONArrayOptJSONArray != null ? jSONArrayOptJSONArray : new JSONArray();
    }

    public static void addChatChannel(Context context, String str, String str2) {
        try {
            JSONArray jSONArrayChatChannels = chatChannels(context);
            for (int i = 0; i < jSONArrayChatChannels.length(); i++) {
                if (str2.equals(jSONArrayChatChannels.getJSONObject(i).optString("key"))) {
                    return;
                }
            }
            JSONObject jSONObject = new JSONObject();
            if (str == null || str.isEmpty()) {
                str = "Chat";
            }
            jSONObject.put(FinderChrome.SORT_NAME, str);
            jSONObject.put("key", str2);
            jSONArrayChatChannels.put(jSONObject);
            load(context).put("chats", jSONArrayChatChannels);
            save(context);
        } catch (Exception e) {
        }
    }

    public static String chatKeyFor(Context context, String str) {
        JSONArray jSONArrayChatChannels = chatChannels(context);
        for (int i = 0; i < jSONArrayChatChannels.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayChatChannels.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                String strOptString = jSONObjectOptJSONObject.optString("key", "");
                if (str.equals(RelayIds.chatChannelId(strOptString))) {
                    return strOptString;
                }
            }
        }
        return "";
    }

    public static String displayNameStored(Context context) {
        return section(context, AudioKeyListenActivity.EXPECT_MESH).optString("displayName", "");
    }

    public static String displayName(Context context) {
        String strOptString = section(context, AudioKeyListenActivity.EXPECT_MESH).optString("displayName", "");
        if (!strOptString.isEmpty()) {
            return strOptString;
        }
        JSONObject jSONObjectOptJSONObject = load(context).optJSONObject("matrix");
        if (jSONObjectOptJSONObject != null) {
            String strOptString2 = jSONObjectOptJSONObject.optString("displayName", "");
            return !strOptString2.isEmpty() ? strOptString2 : "Someone";
        }
        return "Someone";
    }

    public static void setDisplayName(Context context, String str) {
        try {
            section(context, AudioKeyListenActivity.EXPECT_MESH).put("displayName", str);
        } catch (Exception e) {
        }
        save(context);
    }

    public static String meshKey(Context context) {
        return section(context, AudioKeyListenActivity.EXPECT_MESH).optString("key", "");
    }

    public static CardDetails cardDetails(Context context) {
        CardDetails cardDetailsFromJson = CardDetails.fromJson(section(context, "card"));
        return cardDetailsFromJson == null ? new CardDetails("", null, "") : cardDetailsFromJson;
    }

    public static void setCardDetails(Context context, CardDetails cardDetails) {
        if (cardDetails == null) {
            cardDetails = new CardDetails("", null, "");
        }
        cardDetails.sanitized().putInto(section(context, "card"));
        save(context);
    }

    public static JSONArray contacts(Context context) {
        JSONArray jSONArrayOptJSONArray = load(context).optJSONArray("contacts");
        return jSONArrayOptJSONArray != null ? jSONArrayOptJSONArray : new JSONArray();
    }

    public static void saveContacts(Context context, JSONArray jSONArray) {
        try {
            load(context).put("contacts", jSONArray);
        } catch (Exception e) {
        }
        save(context);
    }

    public static boolean smsControlEnabled(Context context) {
        return section(context, "smsControl").optBoolean("enabled", false);
    }

    public static void setSmsControlEnabled(Context context, boolean z) {
        try {
            section(context, "smsControl").put("enabled", z);
        } catch (Exception e) {
        }
        save(context);
    }

    public static String smsSecretHash(Context context) {
        return section(context, "smsControl").optString("secretHash", "");
    }

    public static void setSmsSecret(Context context, String str) {
        try {
            section(context, "smsControl").put("secretHash", (str == null || str.isEmpty()) ? "" : sha256Hex(str));
        } catch (Exception e) {
        }
        save(context);
    }

    public static boolean smsSecretMatches(Context context, String str) {
        String strSmsSecretHash = smsSecretHash(context);
        return (strSmsSecretHash.isEmpty() || str == null || !strSmsSecretHash.equals(sha256Hex(str))) ? false : true;
    }

    public static String sha256Hex(String str) {
        try {
            byte[] bArrDigest = MessageDigest.getInstance("SHA-256").digest(str.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bArrDigest) {
                sb.append(String.format("%02x", Byte.valueOf(b)));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static String phoneKey(String str) {
        if (str == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if (cCharAt >= '0' && cCharAt <= '9') {
                sb.append(cCharAt);
            }
        }
        String string = sb.toString();
        return string.length() > 10 ? string.substring(string.length() - 10) : string;
    }

    public static boolean isController(Context context, String str) {
        String strPhoneKey = phoneKey(str);
        if (strPhoneKey.isEmpty()) {
            return false;
        }
        for (JSONObject jSONObject : contactList(context)) {
            if (jSONObject.optBoolean("controller", false) && strPhoneKey.equals(phoneKey(jSONObject.optString("phone", "")))) {
                return true;
            }
        }
        return false;
    }

    public static void setContactController(Context context, int i, boolean z) {
        try {
            JSONArray jSONArrayOptJSONArray = load(context).optJSONArray("contacts");
            if (jSONArrayOptJSONArray != null && i >= 0 && i < jSONArrayOptJSONArray.length()) {
                jSONArrayOptJSONArray.getJSONObject(i).put("controller", z);
                save(context);
            }
        } catch (Exception e) {
        }
    }

    public static VoiceProfile contactVoice(JSONObject jSONObject) {
        JSONObject jSONObjectOptJSONObject;
        if (jSONObject != null && (jSONObjectOptJSONObject = jSONObject.optJSONObject(WalkieMode.STORE_VOICE)) != null) {
            return VoiceProfile.parse(jSONObjectOptJSONObject.toString());
        }
        return VoiceProfile.defaults();
    }

    public static void setContactVoice(Context context, int i, VoiceProfile voiceProfile) {
        try {
            JSONArray jSONArrayOptJSONArray = load(context).optJSONArray("contacts");
            if (jSONArrayOptJSONArray != null && i >= 0 && i < jSONArrayOptJSONArray.length()) {
                JSONObject jSONObject = jSONArrayOptJSONArray.getJSONObject(i);
                if (voiceProfile == null) {
                    voiceProfile = VoiceProfile.defaults();
                }
                jSONObject.put(WalkieMode.STORE_VOICE, new JSONObject(voiceProfile.toJson()));
                save(context);
            }
        } catch (Exception e) {
        }
    }

    public static VoiceProfile voiceForSenderKey(Context context, String str) {
        return contactVoice(ContactCard.byRelayKey(context, str));
    }

    public static VoiceProfile voiceForSenderName(Context context, String str) {
        if (str != null && !str.isEmpty()) {
            for (JSONObject jSONObject : contactList(context)) {
                if (str.equalsIgnoreCase(jSONObject.optString(FinderChrome.SORT_NAME, ""))) {
                    return contactVoice(jSONObject);
                }
            }
        }
        return VoiceProfile.defaults();
    }

    public static synchronized void wipe(Context context) {
        try {
            new File(context.getFilesDir(), FILE_NAME).delete();
        } catch (Exception e) {
        }
        root = null;
    }

    public static JSONArray channels(Context context) {
        JSONArray jSONArrayOptJSONArray = load(context).optJSONArray("channels");
        return jSONArrayOptJSONArray != null ? jSONArrayOptJSONArray : new JSONArray();
    }

    public static List<JSONObject> configuredSlots(Context context) {
        ArrayList arrayList = new ArrayList();
        JSONArray jSONArrayChannels = channels(context);
        for (int i = 0; i < jSONArrayChannels.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayChannels.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                arrayList.add(jSONObjectOptJSONObject);
            }
        }
        return arrayList;
    }

    public static JSONObject slot(Context context, int i) {
        for (JSONObject jSONObject : configuredSlots(context)) {
            if (jSONObject.optInt(SubscriptionService.EXTRA_NUMBER) == i) {
                return jSONObject;
            }
        }
        return defaultSlot(i);
    }

    public static JSONObject defaultSlot(int i) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put(SubscriptionService.EXTRA_NUMBER, i);
            jSONObject.put(AnnotatedPrivateKey.LABEL, "");
            jSONObject.put("mode", AbstractCircuitBreaker.PROPERTY_NAME);
            jSONObject.put("key", "");
            jSONObject.put("members", new JSONArray());
        } catch (Exception e) {
        }
        return jSONObject;
    }

    public static void saveSlot(Context context, JSONObject jSONObject) {
        try {
            JSONArray jSONArrayChannels = channels(context);
            JSONArray jSONArray = new JSONArray();
            int iOptInt = jSONObject.optInt(SubscriptionService.EXTRA_NUMBER);
            boolean z = false;
            for (int i = 0; i < jSONArrayChannels.length(); i++) {
                JSONObject jSONObject2 = jSONArrayChannels.getJSONObject(i);
                if (jSONObject2.optInt(SubscriptionService.EXTRA_NUMBER) == iOptInt) {
                    jSONArray.put(jSONObject);
                    z = true;
                } else {
                    jSONArray.put(jSONObject2);
                }
            }
            if (!z) {
                jSONArray.put(jSONObject);
            }
            load(context).put("channels", jSONArray);
            save(context);
        } catch (Exception e) {
        }
    }

    public static void resetSlot(Context context, int i) {
        try {
            JSONArray jSONArrayChannels = channels(context);
            JSONArray jSONArray = new JSONArray();
            for (int i2 = 0; i2 < jSONArrayChannels.length(); i2++) {
                JSONObject jSONObject = jSONArrayChannels.getJSONObject(i2);
                if (jSONObject.optInt(SubscriptionService.EXTRA_NUMBER) != i) {
                    jSONArray.put(jSONObject);
                }
            }
            load(context).put("channels", jSONArray);
            save(context);
        } catch (Exception e) {
        }
    }

    public static boolean isPrivate(JSONObject jSONObject) {
        if (PrivateWalkie271.isPublicOverrideFor(jSONObject)) {
            return false;
        }
        return "private".equals(jSONObject.optString("mode"));
    }

    public static String slotIdentity(JSONObject jSONObject) {
        String string = "";
        String strOptString = jSONObject.optString("wireId", "");
        if (!strOptString.isEmpty()) {
            return strOptString;
        }
        int iOptInt = jSONObject.optInt(SubscriptionService.EXTRA_NUMBER);
        if (!isPrivate(jSONObject)) {
            return "open:" + iOptInt;
        }
        try {
            byte[] bArrDigest = MessageDigest.getInstance("SHA-256").digest(jSONObject.optString("key", "").getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                sb.append(String.format("%02x", Byte.valueOf(bArrDigest[i])));
            }
            string = sb.toString();
        } catch (Exception e) {
        }
        return "priv:" + iOptInt + ":" + string;
    }

    public static String slotPassphrase(JSONObject jSONObject) {
        if (isPrivate(jSONObject)) {
            return jSONObject.optString("key", "");
        }
        return "control-open-" + jSONObject.optInt(SubscriptionService.EXTRA_NUMBER);
    }

    public static String slotDisplayName(JSONObject jSONObject) {
        int iOptInt = jSONObject.optInt(SubscriptionService.EXTRA_NUMBER);
        String strOptString = jSONObject.optString(AnnotatedPrivateKey.LABEL, "");
        return (strOptString.isEmpty() ? new StringBuilder().append("Channel ").append(iOptInt) : new StringBuilder().append(iOptInt).append(" — ").append(strOptString)).toString();
    }

    public static String newChannelKey() {
        return randomKeyB64();
    }

    public static List<JSONObject> contactList(Context context) {
        ArrayList arrayList = new ArrayList();
        JSONArray jSONArrayContacts = contacts(context);
        for (int i = 0; i < jSONArrayContacts.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayContacts.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                arrayList.add(jSONObjectOptJSONObject);
            }
        }
        return arrayList;
    }
}
