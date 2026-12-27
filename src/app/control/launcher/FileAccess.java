/* M1 provenance: exact-patch-java. Verbatim from patches/src/FileAccess.java. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * File write access for the decompiler (new in 3.150): the
 * pure-Java half — chmod validation and command building,
 * ls -l parsing, text/binary shaping, backup naming, and
 * save-back verification shaping.
 *
 * Roads (in FileAccessActivity): run-as for the debuggable
 * copy's private data (the app's own uid, so chmod/edit work
 * where the sandbox allows the app itself), and direct file
 * access where Control already has it (external storage
 * paths). A non-debuggable app's private data stays sealed:
 * run-as refuses, SELinux and the sandbox are not bypassed,
 * and refusals are reported exactly.
 */
public final class FileAccess {

    /** In-app text editing cap. */
    public static final int MAX_EDIT_BYTES = 1024 * 1024;

    private FileAccess() {}

    // ---- chmod ----

    /**
     * Parse an octal mode ("644", "0644", "4755") to its value,
     * or -1 when invalid. 3-4 octal digits only; symbolic input
     * goes through {@link #validSymbolicMode}.
     */
    public static int parseOctalMode(String input) {
        if (input == null) return -1;
        String v = input.trim();
        if (v.length() < 3 || v.length() > 4) return -1;
        int value = 0;
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c < '0' || c > '7') return -1;
            value = value * 8 + (c - '0');
        }
        return value;
    }

    /** Symbolic modes like u+rw, a+r, ugo-w, u=rw,go=r. */
    public static boolean validSymbolicMode(String input) {
        if (input == null) return false;
        String v = input.trim();
        if (v.isEmpty() || v.length() > 32) return false;
        for (String clause : v.split(",", -1)) {
            if (!clause.matches("[ugoa]*[+\\-=][rwxXst]*")
                    || clause.matches("[ugoa]*[+\\-=]")) {
                return false;
            }
        }
        return true;
    }

    public static boolean validMode(String input) {
        return parseOctalMode(input) >= 0
                || validSymbolicMode(input);
    }

    /** chmod command for the run-as shell road. */
    public static String chmodCommand(String mode, String path) {
        return "chmod " + mode.trim() + " -- "
                + ComponentInteract.shellQuote(path);
    }

    /** ls command whose output {@link #parseLsLine} reads. */
    public static String lsCommand(String path) {
        return "ls -la -- "
                + ComponentInteract.shellQuote(path);
    }

    public static String statCommand(String path) {
        return "ls -ld -- "
                + ComponentInteract.shellQuote(path);
    }

    public static String backupCommand(String path,
                                       String backupPath) {
        return "cp -p -- "
                + ComponentInteract.shellQuote(path) + " "
                + ComponentInteract.shellQuote(backupPath);
    }

    public static String sha256Command(String path) {
        return "sha256sum -- "
                + ComponentInteract.shellQuote(path);
    }

    // ---- ls -l parsing ----

    /** One ls -l row: mode, owner, group, size, name. */
    public static final class LsEntry {
        public final String mode;
        public final String owner;
        public final String group;
        public final long size;
        public final String name;
        public final boolean directory;

        LsEntry(String mode, String owner, String group,
                long size, String name) {
            this.mode = mode;
            this.owner = owner;
            this.group = group;
            this.size = size;
            this.name = name;
            this.directory = mode.startsWith("d");
        }

        /** Permission bits from the mode string, or -1. */
        public int permissionBits() {
            return modeToBits(mode);
        }

        public String describe() {
            return mode + " " + owner + ":" + group + " "
                    + size + " bytes";
        }
    }

    public static LsEntry parseLsLine(String line) {
        if (line == null) return null;
        String trimmed = line.trim();
        if (trimmed.length() < 10
                || trimmed.startsWith("total")) {
            return null;
        }
        // Date is either "2026-01-01 00:00" (toybox) or
        // "Jan 1 00:00" (busybox-style): name is field 8 or 9.
        String[] parts = trimmed.split("\\s+", 9);
        if (parts.length < 8 || parts[0].length() < 10) {
            return null;
        }
        long size;
        try {
            size = Long.parseLong(parts[4]);
        } catch (NumberFormatException e) {
            return null;
        }
        String name;
        if (parts[5].matches(
                "Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec")
                && parts.length == 9) {
            name = parts[8];
        } else {
            name = trimmed.split("\\s+", 8)[7];
        }
        int arrow = name.indexOf(" -> ");
        if (arrow > 0) name = name.substring(0, arrow);
        return new LsEntry(parts[0], parts[2], parts[3],
                size, name);
    }

    /** "-rw-r--r--" -> 0644; -1 when unparseable. */
    public static int modeToBits(String mode) {
        if (mode == null || mode.length() < 10) return -1;
        int bits = 0;
        String perms = mode.substring(1, 10);
        for (int i = 0; i < 9; i++) {
            char c = perms.charAt(i);
            int bit = 1 << (8 - i);
            if (c == 'r' || c == 'w' || c == 'x'
                    || c == 's' || c == 't') {
                bits |= bit;
            } else if (c != '-' && c != 'S' && c != 'T') {
                return -1;
            }
        }
        if (perms.charAt(2) == 's' || perms.charAt(2) == 'S') {
            bits |= 04000;
        }
        if (perms.charAt(5) == 's' || perms.charAt(5) == 'S') {
            bits |= 02000;
        }
        if (perms.charAt(8) == 't' || perms.charAt(8) == 'T') {
            bits |= 01000;
        }
        return bits;
    }

    /**
     * Did a chmod land? Octal modes compare exactly (low 12
     * bits); symbolic modes check the bits they name for the
     * common u+rw / a+r shapes and otherwise report the
     * observed mode without claiming.
     */
    public static boolean chmodVerified(String mode,
                                        int observedBits) {
        if (observedBits < 0) return false;
        int octal = parseOctalMode(mode);
        if (octal >= 0) return (observedBits & 07777) == octal;
        String v = mode == null ? "" : mode.trim();
        if (v.contains("u+rw") || v.contains("u=rw")) {
            return (observedBits & 0600) == 0600;
        }
        if (v.contains("a+r") || v.contains("ugo+r")) {
            return (observedBits & 0444) == 0444;
        }
        if (v.contains("a+w") || v.contains("ugo+w")) {
            return (observedBits & 0222) == 0222;
        }
        return false;
    }

    // ---- editing / verification shaping ----

    /** Text-editable: within cap and no NUL in the head. */
    public static boolean looksLikeText(byte[] bytes) {
        if (bytes == null || bytes.length > MAX_EDIT_BYTES) {
            return false;
        }
        int head = Math.min(bytes.length, 8192);
        for (int i = 0; i < head; i++) {
            if (bytes[i] == 0) return false;
        }
        return true;
    }

    /** Timestamped backup sibling name. */
    public static String backupName(String path, long whenMs) {
        String stamp = new SimpleDateFormat(
                "yyyyMMdd-HHmmss", Locale.US)
                .format(new Date(whenMs));
        return path + ".bak-" + stamp;
    }

    public static String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format(Locale.US, "%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static String sha256Hex(String text) {
        return sha256Hex(text.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Extract the hash from sha256sum output ("<hash>  <path>"),
     * or "" when the output carries none.
     */
    public static String parseSha256Output(String output) {
        if (output == null) return "";
        for (String token : output.trim().split("\\s+")) {
            if (token.matches("[0-9a-fA-F]{64}")) {
                return token.toLowerCase(Locale.US);
            }
        }
        return "";
    }

    /**
     * Save-back verdict line. Success is claimed only when the
     * read-back hash matches what was written.
     */
    public static String verifySave(String expectedSha256,
                                    String observedSha256,
                                    String backupPath) {
        if (observedSha256 == null || observedSha256.isEmpty()) {
            return "Write reported ok but NOT verified: no "
                    + "read-back hash. Backup: " + backupPath;
        }
        if (expectedSha256.equalsIgnoreCase(observedSha256)) {
            return "Saved and verified (sha256 "
                    + observedSha256.substring(0, 12)
                    + "…). Backup: " + backupPath;
        }
        return "⚠ Read-back hash does NOT match what was "
                + "written — the file may have been changed "
                + "by the app meanwhile. Backup: " + backupPath;
    }
}
