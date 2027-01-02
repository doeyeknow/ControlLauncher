package app.control.launcher;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.text.InputType;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 3.394 (Tim: "add a password manager and
 * authenticator to control"). Module:
 * Password vault (default ON; vault itself
 * stays locked until Tim sets a master
 * password -- nothing auto-engages).
 *
 * Secure vault: random 256-bit data key
 * encrypts the entries JSON (AES-GCM).
 * Data key is wrapped two ways:
 *  - master password (PBKDF2-HMAC-SHA256,
 *    210k iterations, per-vault salt);
 *  - AndroidKeyStore key that requires
 *    biometric authentication per use
 *    (CryptoObject), when the device has
 *    an enrolled biometric.
 * Entries: title / username / password /
 * url / notes / TOTP secret (RFC 6238,
 * otpauth:// paste). Copy clears the
 * clipboard after 30s. Auto-lock 5 min.
 * Import/export: encrypted envelope
 * (share/paste) + plaintext JSON and
 * otpauth lines import; plaintext export
 * is behind an explicit warning.
 * Autofill: VaultAutofillService394 +
 * VaultAuthActivity394 (user picks
 * Control in system Autofill settings).
 * Ceilings: no QR camera scan yet (paste
 * otpauth:// or the secret); autofill
 * matches by package/domain text.
 * Marker: password-vault-3.394 google-import-3.395
 */
public final class Vault394 {

    public static final String MARKER =
            "password-vault-3.394";
    static final String FILE = "vault394.json";
    private static final String KS_ALIAS =
            "control_vault_394";
    private static final int PBKDF2_ITER =
            210000;
    private static final long AUTO_LOCK_MS =
            5L * 60L * 1000L;
    private static final SecureRandom RNG =
            new SecureRandom();

    // Unlocked state (memory only).
    private static byte[] dataKey;
    private static JSONArray entries;
    private static long unlockedAt;

    private Vault394() {
    }

    public static boolean moduleOn(Context c) {
        return Modules.isEnabled(c,
                Modules.PASSWORD_VAULT);
    }

    static File file(Context c) {
        return new File(c.getFilesDir(), FILE);
    }

    public static boolean exists(Context c) {
        return file(c).isFile()
                && file(c).length() > 0;
    }

    public static boolean unlocked() {
        if (dataKey == null || entries == null) {
            return false;
        }
        if (System.currentTimeMillis()
                - unlockedAt > AUTO_LOCK_MS) {
            lock();
            return false;
        }
        return true;
    }

    public static void lock() {
        if (dataKey != null) {
            java.util.Arrays.fill(dataKey,
                    (byte) 0);
        }
        dataKey = null;
        entries = null;
    }

    static void touch() {
        unlockedAt =
                System.currentTimeMillis();
    }

    // ---------- crypto helpers ----------

    private static String b64(byte[] b) {
        return Base64.encodeToString(b,
                Base64.NO_WRAP);
    }

    private static byte[] unb64(String s) {
        return Base64.decode(s,
                Base64.NO_WRAP);
    }

    private static JSONObject encBox(
            SecretKey key, byte[] plain)
            throws Exception {
        Cipher ci = Cipher.getInstance(
                "AES/GCM/NoPadding");
        ci.init(Cipher.ENCRYPT_MODE, key);
        JSONObject o = new JSONObject();
        o.put("iv", b64(ci.getIV()));
        o.put("ct", b64(ci.doFinal(plain)));
        return o;
    }

    private static byte[] decBox(SecretKey key,
            JSONObject o) throws Exception {
        Cipher ci = Cipher.getInstance(
                "AES/GCM/NoPadding");
        ci.init(Cipher.DECRYPT_MODE, key,
                new GCMParameterSpec(128,
                        unb64(o.getString(
                                "iv"))));
        return ci.doFinal(
                unb64(o.getString("ct")));
    }

    private static SecretKey passwordKey(
            char[] password, byte[] salt)
            throws Exception {
        PBEKeySpec spec = new PBEKeySpec(
                password, salt, PBKDF2_ITER,
                256);
        byte[] raw = SecretKeyFactory
                .getInstance(
                        "PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .getEncoded();
        return new SecretKeySpec(raw, "AES");
    }

    private static SecretKey dataKeyObj() {
        return new SecretKeySpec(dataKey,
                "AES");
    }

    private static JSONObject readVault(
            Context c) throws Exception {
        File f = file(c);
        byte[] buf = new byte[(int) f.length()];
        try (FileInputStream in =
                new FileInputStream(f)) {
            int off = 0;
            int n;
            while ((n = in.read(buf, off,
                    buf.length - off)) > 0) {
                off += n;
            }
        }
        return new JSONObject(new String(buf,
                StandardCharsets.UTF_8));
    }

    private static void writeVault(Context c,
            JSONObject v) throws Exception {
        File tmp = new File(c.getFilesDir(),
                FILE + ".tmp");
        try (FileOutputStream out =
                new FileOutputStream(tmp)) {
            out.write(v.toString().getBytes(
                    StandardCharsets.UTF_8));
        }
        if (!tmp.renameTo(file(c))) {
            throw new IllegalStateException(
                    "vault write failed");
        }
    }

    /** Re-encrypt entries with current key. */
    static void saveEntries(Context c)
            throws Exception {
        JSONObject v = readVault(c);
        v.put("entries", encBox(dataKeyObj(),
                entries.toString().getBytes(
                        StandardCharsets.UTF_8)));
        writeVault(c, v);
        touch();
    }

    // ---------- create / unlock ----------

    public static String create(Context c,
            char[] master) {
        try {
            if (exists(c)) {
                return "Vault already exists";
            }
            if (master.length < 8) {
                return "Master password needs "
                        + "at least 8 characters";
            }
            dataKey = new byte[32];
            RNG.nextBytes(dataKey);
            entries = new JSONArray();
            byte[] salt = new byte[16];
            RNG.nextBytes(salt);
            JSONObject v = new JSONObject();
            v.put("version", 1);
            v.put("salt", b64(salt));
            v.put("wrappedPassword", encBox(
                    passwordKey(master, salt),
                    dataKey));
            JSONObject bio = wrapWithBio(c);
            if (bio != null) {
                v.put("wrappedBio", bio);
            }
            v.put("entries", encBox(
                    dataKeyObj(),
                    entries.toString()
                            .getBytes(
                                    StandardCharsets
                                            .UTF_8)));
            writeVault(c, v);
            touch();
            crumb(c, "vault created bio="
                    + (bio != null));
            return null;
        } catch (Throwable t) {
            lock();
            return "Create failed: "
                    + t.getMessage();
        }
    }

    public static String unlockPassword(
            Context c, char[] master) {
        try {
            JSONObject v = readVault(c);
            byte[] salt =
                    unb64(v.getString("salt"));
            byte[] dk = decBox(
                    passwordKey(master, salt),
                    v.getJSONObject(
                            "wrappedPassword"));
            return finishUnlock(c, v, dk);
        } catch (Throwable t) {
            lock();
            return "Wrong master password "
                    + "or vault damaged";
        }
    }

    private static String finishUnlock(
            Context c, JSONObject v, byte[] dk) {
        try {
            dataKey = dk;
            byte[] plain = decBox(dataKeyObj(),
                    v.getJSONObject("entries"));
            entries = new JSONArray(
                    new String(plain,
                            StandardCharsets
                                    .UTF_8));
            touch();
            crumb(c, "vault unlocked entries="
                    + entries.length());
            return null;
        } catch (Throwable t) {
            lock();
            return "Vault damaged: "
                    + t.getMessage();
        }
    }

    /** Change master password (unlocked). */
    public static String changePassword(
            Context c, char[] master) {
        try {
            if (!unlocked()) return "Locked";
            if (master.length < 8) {
                return "Master password needs "
                        + "at least 8 characters";
            }
            JSONObject v = readVault(c);
            byte[] salt = new byte[16];
            RNG.nextBytes(salt);
            v.put("salt", b64(salt));
            v.put("wrappedPassword", encBox(
                    passwordKey(master, salt),
                    dataKey));
            writeVault(c, v);
            return null;
        } catch (Throwable t) {
            return "Change failed: "
                    + t.getMessage();
        }
    }

    // ---------- biometric wrap ----------

    private static SecretKey bioKey(
            boolean create) throws Exception {
        KeyStore ks = KeyStore.getInstance(
                "AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(KS_ALIAS)) {
            return (SecretKey) ks.getKey(
                    KS_ALIAS, null);
        }
        if (!create) return null;
        KeyGenerator kg = KeyGenerator
                .getInstance(KeyProperties
                        .KEY_ALGORITHM_AES,
                        "AndroidKeyStore");
        KeyGenParameterSpec.Builder b =
                new KeyGenParameterSpec.Builder(
                        KS_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT
                                | KeyProperties
                                        .PURPOSE_DECRYPT)
                        .setBlockModes(
                                KeyProperties
                                        .BLOCK_MODE_GCM)
                        .setEncryptionPaddings(
                                KeyProperties
                                        .ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .setUserAuthenticationRequired(
                                true);
        if (Build.VERSION.SDK_INT >= 30) {
            b.setUserAuthenticationParameters(
                    0, KeyProperties
                            .AUTH_BIOMETRIC_STRONG);
        }
        kg.init(b.build());
        return kg.generateKey();
    }

    /**
     * Wrap data key with the biometric key.
     * Encryption with an auth-required key
     * still needs one authentication on
     * most devices, so this is attempted
     * best-effort at create / from the
     * panel's "Enable biometric unlock"
     * (which runs the prompt first via
     * enableBio). Returns null when the
     * platform refuses without auth.
     */
    private static JSONObject wrapWithBio(
            Context c) {
        try {
            SecretKey k = bioKey(true);
            if (k == null) return null;
            return encBox(k, dataKey);
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean bioEnrolled(
            Context c) {
        try {
            if (Build.VERSION.SDK_INT < 30) {
                return false;
            }
            BiometricManager bm = c
                    .getSystemService(
                            BiometricManager
                                    .class);
            return bm != null
                    && bm.canAuthenticate(
                            BiometricManager
                                    .Authenticators
                                    .BIOMETRIC_STRONG)
                            == BiometricManager
                                    .BIOMETRIC_SUCCESS;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean bioWrapped(
            Context c) {
        try {
            return exists(c) && readVault(c)
                    .has("wrappedBio");
        } catch (Throwable t) {
            return false;
        }
    }

    public interface BioCallback {
        void done(String error);
    }

    /** Unlock via biometric CryptoObject. */
    public static void unlockBio(Activity a,
            BioCallback cb) {
        try {
            JSONObject v = readVault(a);
            if (!v.has("wrappedBio")) {
                cb.done("Biometric unlock not "
                        + "set up; use master "
                        + "password, then enable "
                        + "it in the vault");
                return;
            }
            JSONObject box = v.getJSONObject(
                    "wrappedBio");
            SecretKey k = bioKey(false);
            if (k == null) {
                cb.done("Biometric key gone; "
                        + "use master password");
                return;
            }
            Cipher ci = Cipher.getInstance(
                    "AES/GCM/NoPadding");
            ci.init(Cipher.DECRYPT_MODE, k,
                    new GCMParameterSpec(128,
                            unb64(box.getString(
                                    "iv"))));
            byte[] ct =
                    unb64(box.getString("ct"));
            prompt(a, ci, (cipher, err) -> {
                if (err != null) {
                    cb.done(err);
                    return;
                }
                try {
                    byte[] dk =
                            cipher.doFinal(ct);
                    cb.done(finishUnlock(a, v,
                            dk));
                } catch (Throwable t) {
                    lock();
                    cb.done("Biometric unlock "
                            + "failed; use master "
                            + "password");
                }
            });
        } catch (Throwable t) {
            cb.done("Biometric unlock failed: "
                    + t.getMessage());
        }
    }

    /**
     * Enable biometric unlock while the
     * vault is already unlocked: prompt
     * with an encrypt cipher, then wrap.
     */
    public static void enableBio(Activity a,
            BioCallback cb) {
        try {
            if (!unlocked()) {
                cb.done("Unlock first");
                return;
            }
            SecretKey k = bioKey(true);
            Cipher ci = Cipher.getInstance(
                    "AES/GCM/NoPadding");
            ci.init(Cipher.ENCRYPT_MODE, k);
            prompt(a, ci, (cipher, err) -> {
                if (err != null) {
                    cb.done(err);
                    return;
                }
                try {
                    JSONObject box =
                            new JSONObject();
                    box.put("iv",
                            b64(cipher.getIV()));
                    box.put("ct", b64(cipher
                            .doFinal(dataKey)));
                    JSONObject v = readVault(a);
                    v.put("wrappedBio", box);
                    writeVault(a, v);
                    crumb(a, "bio wrap enabled");
                    cb.done(null);
                } catch (Throwable t) {
                    cb.done("Enable failed: "
                            + t.getMessage());
                }
            });
        } catch (Throwable t) {
            cb.done("Enable failed: "
                    + t.getMessage());
        }
    }

    private interface CipherCallback {
        void done(Cipher c, String err);
    }

    private static void prompt(Activity a,
            Cipher cipher, CipherCallback cb) {
        if (Build.VERSION.SDK_INT < 28) {
            cb.done(null, "Biometric prompt "
                    + "needs Android 9+; use "
                    + "master password");
            return;
        }
        BiometricPrompt.Builder b =
                new BiometricPrompt.Builder(a)
                        .setTitle("Control vault")
                        .setSubtitle("Unlock "
                                + "passwords & "
                                + "authenticator")
                        .setNegativeButton(
                                "Use master "
                                        + "password",
                                a.getMainExecutor(),
                                (d, w) -> cb.done(
                                        null,
                                        "cancelled"));
        BiometricPrompt bp = b.build();
        bp.authenticate(
                new BiometricPrompt.CryptoObject(
                        cipher),
                new CancellationSignal(),
                a.getMainExecutor(),
                new BiometricPrompt
                        .AuthenticationCallback() {
                    @Override
                    public void
                            onAuthenticationSucceeded(
                                    BiometricPrompt
                                            .AuthenticationResult
                                            r) {
                        cb.done(r.getCryptoObject()
                                .getCipher(),
                                null);
                    }

                    @Override
                    public void
                            onAuthenticationError(
                                    int code,
                                    CharSequence msg) {
                        cb.done(null,
                                "Biometric: "
                                        + msg);
                    }
                });
    }

    // ---------- entries ----------

    static JSONArray entries() {
        return entries;
    }

    static JSONObject entry(int i) {
        return entries.optJSONObject(i);
    }

    static String field(JSONObject e,
            String k) {
        return e == null ? ""
                : e.optString(k, "");
    }

    static String addOrUpdate(Context c,
            int index, JSONObject e) {
        try {
            if (!unlocked()) return "Locked";
            if (index >= 0
                    && index < entries.length()) {
                entries.put(index, e);
            } else {
                entries.put(e);
            }
            saveEntries(c);
            return null;
        } catch (Throwable t) {
            return "Save failed: "
                    + t.getMessage();
        }
    }

    static String delete(Context c, int index) {
        try {
            if (!unlocked()) return "Locked";
            JSONArray keep = new JSONArray();
            for (int i = 0;
                    i < entries.length(); i++) {
                if (i != index) {
                    keep.put(entries.get(i));
                }
            }
            entries = keep;
            saveEntries(c);
            return null;
        } catch (Throwable t) {
            return "Delete failed: "
                    + t.getMessage();
        }
    }

    static String generatePassword(int len) {
        String pool = "abcdefghjkmnpqrstuvwxyz"
                + "ABCDEFGHJKMNPQRSTUVWXYZ"
                + "23456789!@#$%^&*-_=+";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            sb.append(pool.charAt(
                    RNG.nextInt(pool.length())));
        }
        return sb.toString();
    }

    // ---------- TOTP (RFC 6238) ----------

    static byte[] base32Decode(String s) {
        String alpha =
                "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
                        + "234567";
        String clean = s.toUpperCase(Locale.US)
                .replaceAll("[^A-Z2-7]", "");
        java.io.ByteArrayOutputStream out =
                new java.io
                        .ByteArrayOutputStream();
        int bits = 0;
        int value = 0;
        for (int i = 0; i < clean.length();
                i++) {
            value = (value << 5)
                    | alpha.indexOf(
                            clean.charAt(i));
            bits += 5;
            if (bits >= 8) {
                out.write((value >> (bits - 8))
                        & 0xFF);
                bits -= 8;
            }
        }
        return out.toByteArray();
    }

    static String totpCode(String secret,
            String algo, int digits,
            int period) {
        try {
            if (secret == null
                    || secret.trim().isEmpty()) {
                return "";
            }
            long counter = System
                    .currentTimeMillis() / 1000L
                    / Math.max(1, period);
            byte[] msg = new byte[8];
            for (int i = 7; i >= 0; i--) {
                msg[i] = (byte) (counter & 0xFF);
                counter >>= 8;
            }
            String macAlgo = "SHA256".equals(algo)
                    ? "HmacSHA256"
                    : "SHA512".equals(algo)
                            ? "HmacSHA512"
                            : "HmacSHA1";
            Mac mac = Mac.getInstance(macAlgo);
            mac.init(new SecretKeySpec(
                    base32Decode(secret),
                    macAlgo));
            byte[] hash = mac.doFinal(msg);
            int off = hash[hash.length - 1]
                    & 0x0F;
            int binary = ((hash[off] & 0x7F)
                    << 24)
                    | ((hash[off + 1] & 0xFF)
                            << 16)
                    | ((hash[off + 2] & 0xFF)
                            << 8)
                    | (hash[off + 3] & 0xFF);
            int mod = (int) Math.pow(10, digits);
            return String.format(Locale.US,
                    "%0" + digits + "d",
                    binary % mod);
        } catch (Throwable t) {
            return "------";
        }
    }

    static int totpSecondsLeft(int period) {
        long s = System.currentTimeMillis()
                / 1000L;
        return period - (int) (s % period);
    }

    /** Parse otpauth://totp/... into entry. */
    static JSONObject parseOtpAuth(
            String uri) {
        try {
            if (uri == null || !uri.trim()
                    .toLowerCase(Locale.US)
                    .startsWith("otpauth://")) {
                return null;
            }
            android.net.Uri u =
                    android.net.Uri.parse(
                            uri.trim());
            String secret =
                    u.getQueryParameter("secret");
            if (secret == null
                    || secret.isEmpty()) {
                return null;
            }
            String label = u.getPath() == null
                    ? "" : u.getPath()
                            .replaceFirst("^/", "");
            String issuer = u.getQueryParameter(
                    "issuer");
            JSONObject e = new JSONObject();
            e.put("title", issuer != null
                    && !issuer.isEmpty()
                            ? issuer
                            : android.net.Uri
                                    .decode(label));
            e.put("username",
                    android.net.Uri.decode(label));
            e.put("password", "");
            e.put("url", "");
            e.put("notes", "");
            e.put("totp", secret);
            e.put("totpAlgo", orDefault(
                    u.getQueryParameter(
                            "algorithm"),
                    "SHA1"));
            e.put("totpDigits", parseIntOr(
                    u.getQueryParameter(
                            "digits"), 6));
            e.put("totpPeriod", parseIntOr(
                    u.getQueryParameter(
                            "period"), 30));
            return e;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String orDefault(String s,
            String d) {
        return s == null || s.isEmpty() ? d : s;
    }

    private static int parseIntOr(String s,
            int d) {
        try {
            return Integer.parseInt(s);
        } catch (Throwable t) {
            return d;
        }
    }

    // ---------- import / export ----------

    /** Encrypted envelope (whole vault). */
    static String exportEncrypted(
            Context c) {
        try {
            JSONObject v = readVault(c);
            return "CONTROL-VAULT-1\n"
                    + Base64.encodeToString(
                            v.toString().getBytes(
                                    StandardCharsets
                                            .UTF_8),
                            Base64.DEFAULT);
        } catch (Throwable t) {
            return null;
        }
    }

    static String importEncrypted(Context c,
            String text) {
        try {
            String body = text.replace(
                    "CONTROL-VAULT-1", "")
                    .replaceAll("\\s", "");
            String json = new String(
                    Base64.decode(body,
                            Base64.DEFAULT),
                    StandardCharsets.UTF_8);
            JSONObject v = new JSONObject(json);
            if (!v.has("wrappedPassword")
                    || !v.has("entries")) {
                return "Not a Control vault "
                        + "backup";
            }
            // Biometric wrap is device-bound;
            // drop it on import.
            v.remove("wrappedBio");
            writeVault(c, v);
            lock();
            crumb(c, "vault imported");
            return null;
        } catch (Throwable t) {
            return "Import failed: "
                    + t.getMessage();
        }
    }

    /** Plaintext JSON of entries (unlocked). */
    static String exportPlain() {
        return entries == null ? null
                : entries.toString();
    }

    /**
     * Import plaintext: JSON array of
     * entries, or otpauth:// lines, or
     * generic {items:[{name,login:{...}}]}
     * (Bitwarden-style) -- best effort.
     */
    static String importPlain(Context c,
            String text) {
        try {
            if (!unlocked()) return "Locked";
            String t = text.trim();
            int added = 0;
            if (isGoogleCsv(t)) {
                return importGoogleCsv(c, t);
            }
            if (t.startsWith("otpauth://")
                    || t.contains("\notpauth://")) {
                for (String line
                        : t.split("\n")) {
                    JSONObject e =
                            parseOtpAuth(line);
                    if (e != null) {
                        entries.put(e);
                        added++;
                    }
                }
            } else {
                JSONArray arr;
                if (t.startsWith("{")) {
                    JSONObject root =
                            new JSONObject(t);
                    arr = root.optJSONArray(
                            "items");
                    if (arr == null) {
                        arr = new JSONArray()
                                .put(root);
                    }
                } else {
                    arr = new JSONArray(t);
                }
                for (int i = 0;
                        i < arr.length(); i++) {
                    JSONObject src =
                            arr.optJSONObject(i);
                    if (src == null) continue;
                    JSONObject e =
                            normalize(src);
                    if (e != null) {
                        entries.put(e);
                        added++;
                    }
                }
            }
            if (added == 0) {
                return "Nothing importable "
                        + "found";
            }
            saveEntries(c);
            crumb(c, "plain import added="
                    + added);
            return "Imported " + added
                    + " entries";
        } catch (Throwable t) {
            return "Import failed: "
                    + t.getMessage();
        }
    }


    static boolean isGoogleCsv(String t) {
        if (t == null) return false;
        String first = t.trim().toLowerCase(java.util.Locale.US);
        int nl = first.indexOf('\n');
        if (nl >= 0) first = first.substring(0, nl);
        return first.contains("name") && first.contains("url")
                && first.contains("username") && first.contains("password");
    }

    /** Google Password Manager / Chrome / Takeout CSV: name,url,username,password,note */
    static String importGoogleCsv(Context c, String text) {
        try {
            if (!unlocked()) return "Locked";
            java.util.List<java.util.List<String>> rows = parseCsv(text);
            if (rows.size() < 2) return "Google CSV has no password rows";
            java.util.List<String> head = rows.get(0);
            int iName=-1,iUrl=-1,iUser=-1,iPass=-1,iNote=-1;
            for (int i=0;i<head.size();i++) {
                String h=head.get(i).trim().toLowerCase(java.util.Locale.US).replace("\uFEFF","");
                if (h.equals("name")||h.equals("title")||h.equals("site")) iName=i;
                else if (h.equals("url")||h.equals("website")||h.equals("origin")) iUrl=i;
                else if (h.equals("username")||h.equals("user")||h.equals("email")||h.equals("login")) iUser=i;
                else if (h.equals("password")) iPass=i;
                else if (h.equals("note")||h.equals("notes")) iNote=i;
            }
            if (iPass < 0 || (iName < 0 && iUrl < 0)) return "Not a Google Password Manager CSV (need name,url,username,password)";
            java.util.HashSet<String> seen = new java.util.HashSet<>();
            for (int i=0;i<entries.length();i++) {
                JSONObject e=entries.optJSONObject(i);
                if (e!=null) seen.add(field(e,"title")+"\u0001"+field(e,"url")+"\u0001"+field(e,"username")+"\u0001"+field(e,"password"));
            }
            int added=0, skipped=0;
            for (int r=1;r<rows.size();r++) {
                java.util.List<String> row=rows.get(r);
                String name=csvCell(row,iName), url=csvCell(row,iUrl), user=csvCell(row,iUser), pass=csvCell(row,iPass), note=csvCell(row,iNote);
                if (pass.isEmpty() && user.isEmpty() && name.isEmpty() && url.isEmpty()) { skipped++; continue; }
                if (name.isEmpty()) name=url;
                String key=name+"\u0001"+url+"\u0001"+user+"\u0001"+pass;
                if (seen.contains(key)) { skipped++; continue; }
                JSONObject e=new JSONObject();
                e.put("title",name); e.put("username",user); e.put("password",pass);
                e.put("url",url); e.put("notes",note); e.put("totp","");
                e.put("totpAlgo","SHA1"); e.put("totpDigits",6); e.put("totpPeriod",30);
                entries.put(e); seen.add(key); added++;
            }
            if (added==0) return "No new Google passwords imported ("+skipped+" skipped/duplicates)";
            saveEntries(c);
            crumb(c,"google csv import added="+added+" skipped="+skipped);
            return "Imported "+added+" Google passwords"+(skipped>0?" ("+skipped+" skipped/duplicates)":"")+". Delete the CSV file now -- it is plaintext.";
        } catch (Throwable t) {
            return "Google import failed: " + t.getMessage();
        }
    }

    private static String csvCell(java.util.List<String> row,int i){
        return i>=0 && i<row.size() && row.get(i)!=null ? row.get(i).trim() : "";
    }

    /** RFC4180 CSV: quoted commas, quotes and newlines. */
    static java.util.List<java.util.List<String>> parseCsv(String text) {
        java.util.List<java.util.List<String>> rows=new java.util.ArrayList<>();
        java.util.List<String> row=new java.util.ArrayList<>();
        StringBuilder cur=new StringBuilder(); boolean quoted=false;
        String t=text==null?"":text;
        for (int i=0;i<t.length();i++) {
            char ch=t.charAt(i);
            if (quoted) {
                if (ch=='"') {
                    if (i+1<t.length() && t.charAt(i+1)=='"') { cur.append('"'); i++; }
                    else quoted=false;
                } else cur.append(ch);
            } else if (ch=='"') quoted=true;
            else if (ch==',') { row.add(cur.toString()); cur.setLength(0); }
            else if (ch=='\r' || ch=='\n') {
                if (ch=='\r' && i+1<t.length() && t.charAt(i+1)=='\n') i++;
                row.add(cur.toString()); cur.setLength(0); rows.add(row); row=new java.util.ArrayList<>();
            } else cur.append(ch);
        }
        if (cur.length()>0 || !row.isEmpty()) { row.add(cur.toString()); rows.add(row); }
        return rows;
    }

    private static JSONObject normalize(
            JSONObject src) throws Exception {
        JSONObject e = new JSONObject();
        JSONObject login =
                src.optJSONObject("login");
        e.put("title", firstNonEmpty(
                src.optString("title"),
                src.optString("name"),
                src.optString("site")));
        e.put("username", firstNonEmpty(
                src.optString("username"),
                login == null ? ""
                        : login.optString(
                                "username")));
        e.put("password", firstNonEmpty(
                src.optString("password"),
                login == null ? ""
                        : login.optString(
                                "password")));
        String url = firstNonEmpty(
                src.optString("url"),
                src.optString("uri"));
        if (url.isEmpty() && login != null) {
            JSONArray uris =
                    login.optJSONArray("uris");
            if (uris != null
                    && uris.length() > 0) {
                JSONObject u0 =
                        uris.optJSONObject(0);
                if (u0 != null) {
                    url = u0.optString("uri");
                }
            }
        }
        e.put("url", url);
        e.put("notes",
                src.optString("notes"));
        String totp = firstNonEmpty(
                src.optString("totp"),
                login == null ? ""
                        : login.optString(
                                "totp"));
        JSONObject otp = parseOtpAuth(totp);
        if (otp != null) {
            e.put("totp",
                    otp.optString("totp"));
            e.put("totpAlgo",
                    otp.optString("totpAlgo"));
            e.put("totpDigits",
                    otp.optInt("totpDigits", 6));
            e.put("totpPeriod",
                    otp.optInt("totpPeriod",
                            30));
        } else {
            e.put("totp", totp);
            e.put("totpAlgo", "SHA1");
            e.put("totpDigits", 6);
            e.put("totpPeriod", 30);
        }
        if (e.optString("title").isEmpty()
                && e.optString("username")
                        .isEmpty()
                && e.optString("totp")
                        .isEmpty()) {
            return null;
        }
        return e;
    }

    private static String firstNonEmpty(
            String... ss) {
        for (String s : ss) {
            if (s != null && !s.isEmpty()) {
                return s;
            }
        }
        return "";
    }

    // ---------- clipboard ----------

    static void copySecret(Context c,
            String label, String value) {
        ClipboardManager cm = (ClipboardManager)
                c.getSystemService(
                        Context.CLIPBOARD_SERVICE);
        if (cm == null) return;
        cm.setPrimaryClip(ClipData
                .newPlainText(label, value));
        Toast.makeText(c, label
                + " copied (clears in 30s)",
                Toast.LENGTH_SHORT).show();
        final int hash = value.hashCode();
        new Handler(Looper.getMainLooper())
                .postDelayed(() -> {
                    try {
                        ClipData cur =
                                cm.getPrimaryClip();
                        if (cur != null
                                && cur.getItemCount()
                                        > 0
                                && cur.getItemAt(0)
                                        .getText()
                                        != null
                                && cur.getItemAt(0)
                                        .getText()
                                        .toString()
                                        .hashCode()
                                        == hash) {
                            cm.setPrimaryClip(
                                    ClipData
                                            .newPlainText(
                                                    "",
                                                    ""));
                        }
                    } catch (Throwable ignored) {
                    }
                }, 30000);
    }

    static void crumb(Context c, String msg) {
        try {
            StartupGuard.breadcrumb(c,
                    MARKER + " " + msg);
        } catch (Throwable ignored) {
        }
    }

    // ---------- autofill matching ----------

    /** Entries matching a package/domain. */
    static List<Integer> matchIndexes(
            String pkgOrDomain) {
        List<Integer> out = new ArrayList<>();
        if (!unlocked()
                || pkgOrDomain == null) {
            return out;
        }
        String needle = pkgOrDomain
                .toLowerCase(Locale.US);
        for (int i = 0;
                i < entries.length(); i++) {
            JSONObject e = entry(i);
            String hay = (field(e, "title")
                    + " " + field(e, "url"))
                    .toLowerCase(Locale.US);
            String host = hay.replaceAll(
                    "https?://", "")
                    .split("/")[0];
            if (!host.isEmpty()
                    && (needle.contains(host)
                            || host.contains(
                                    needle))) {
                out.add(i);
            }
        }
        return out;
    }
}
