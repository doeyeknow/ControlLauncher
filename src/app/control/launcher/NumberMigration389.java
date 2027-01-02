package app.control.launcher;

import android.content.Context;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 3.389: 5-digit Control calling accounts are the default
 * everywhere. Marker: five-digit-default-3.389
 *
 * Identity is the relay keypair (Profile seed), not the
 * number: contacts, chat/walkie channels, threads and
 * history are keyed by pubkey/channel and are untouched
 * by migration. Migration only claims the account's
 * 5-digit number from the relay (POST /v1/numbers/claim
 * {"digits":5}, same signed identity) and makes it the
 * primary number. The previous number (7-digit or any
 * other length) is kept as the alias: the relay returns
 * every number the account holds in "numbers", and the
 * old number stays in that set, so dialling/texting the
 * old number still resolves to this same identity.
 * Locally we also persist an old->new mapping, so even
 * if a relay build does not return the alias list, the
 * old number is never forgotten on this phone and the
 * UI can name it honestly. Ceiling: whether the old
 * number keeps ringing from other phones is decided by
 * the relay's numbers table; this client cannot forward
 * a number the relay has dropped.
 */
public final class NumberMigration389 {
    public static final String MARKER =
            "five-digit-default-3.389";
    private static final long RETRY_MS = 15L * 60L * 1000L;
    private static final AtomicBoolean IN_FLIGHT =
            new AtomicBoolean(false);

    private NumberMigration389() {}

    // ---- pure helpers (harness-tested) ----

    public static boolean isFiveDigit(String n) {
        return n != null && n.matches("[1-9][0-9]{4}");
    }

    /** Any diallable Control number: 5-digit primary or
     *  a legacy alias (7-digit, or other stored length). */
    public static boolean isControlNumber(String n) {
        return n != null
                && n.matches("[1-9][0-9]{4}([0-9]{2})?");
    }

    /**
     * Pick the alias to keep beside a new 5-digit primary.
     * Relay's number list wins (it is what still rings);
     * the previous primary is preferred inside it; with
     * no relay list the previous primary itself is kept,
     * then any previous alias. Never returns the primary.
     */
    public static String chooseAlias(String primary,
            Collection<String> relayNumbers,
            String oldPrimary, String oldAlias) {
        if (relayNumbers != null) {
            String firstOther = "";
            for (String n : relayNumbers) {
                if (n == null) continue;
                String v = n.trim();
                if (!isControlNumber(v)
                        || v.equals(primary)) continue;
                if (v.equals(oldPrimary)) return v;
                if (firstOther.isEmpty()) firstOther = v;
            }
            if (!firstOther.isEmpty()) return firstOther;
        }
        if (isControlNumber(oldPrimary)
                && !oldPrimary.equals(primary)) {
            return oldPrimary;
        }
        if (isControlNumber(oldAlias)
                && !oldAlias.equals(primary)) {
            return oldAlias;
        }
        return "";
    }

    /** Merge "old>new" pairs into the stored mapping. */
    public static String mergeMapping(String existing,
            String oldNumber, String newNumber) {
        List<String> pairs = new ArrayList<>();
        if (existing != null) {
            for (String p : existing.split(",")) {
                String v = p.trim();
                if (!v.isEmpty()
                        && !v.startsWith(oldNumber + ">")) {
                    pairs.add(v);
                }
            }
        }
        if (isControlNumber(oldNumber)
                && isFiveDigit(newNumber)
                && !oldNumber.equals(newNumber)) {
            pairs.add(oldNumber + ">" + newNumber);
        }
        return String.join(",", pairs);
    }

    public static String resolveMapped(String mapping,
            String number) {
        if (mapping == null || number == null) return "";
        for (String p : mapping.split(",")) {
            String[] kv = p.trim().split(">", 2);
            if (kv.length == 2 && kv[0].equals(number)) {
                return kv[1];
            }
        }
        return "";
    }

    // ---- stored state ----

    public static String mapping(Context c) {
        try {
            String v = Prefs.get(c).getString(
                    Prefs.KEY_CALL_NUMBER_LEGACY_MAP, "");
            return v == null ? "" : v;
        } catch (Throwable t) {
            return "";
        }
    }

    public static String state(Context c) {
        try {
            String v = Prefs.get(c).getString(
                    Prefs.KEY_CALL_NUMBER_MIGRATION_STATE, "");
            return v == null ? "" : v;
        } catch (Throwable t) {
            return "";
        }
    }

    private static void setState(Context c, String s) {
        try {
            Prefs.get(c).edit().putString(
                    Prefs.KEY_CALL_NUMBER_MIGRATION_STATE, s)
                    .apply();
        } catch (Throwable t) {}
    }

    /** True for my primary, my alias, or any old number
     *  this account migrated away from. */
    public static boolean isMine(Context c, String number) {
        if (number == null || number.isEmpty()) return false;
        return number.equals(CallManager.myNumber(c))
                || number.equals(CallManager.aliasNumber(c))
                || !resolveMapped(mapping(c), number)
                        .isEmpty();
    }

    /** "92812 (old 1234567 alias also rings you)" form. */
    public static String displayLine(Context c) {
        String my = CallManager.myNumber(c);
        String alias = CallManager.aliasNumber(c);
        if (my.isEmpty()) {
            return alias.isEmpty()
                    ? "not claimed yet — your 5-digit "
                            + "number is claimed automatically"
                    : "5-digit claim pending (old " + alias
                            + " alias kept)";
        }
        String line = my;
        if (!isFiveDigit(my)) {
            line += " (migrating to a 5-digit number…)";
        }
        if (!alias.isEmpty() && !alias.equals(my)) {
            line += " (old " + alias
                    + " alias also rings you)";
        }
        return line;
    }

    public static String statusLine(Context c) {
        String my = CallManager.myNumber(c);
        if (isFiveDigit(my)) {
            return "5-digit default active (" + MARKER
                    + "): " + displayLine(c) + ".";
        }
        String s = state(c);
        if (s.startsWith("failed")) {
            return "5-digit migration pending — last try "
                    + "could not reach the relay; your "
                    + "current number keeps working and "
                    + "Control retries automatically.";
        }
        if (s.startsWith("relay-non5")) {
            return "5-digit migration pending — the relay "
                    + "did not return a 5-digit number; "
                    + "your current number is kept and "
                    + "Control retries automatically.";
        }
        if (s.startsWith("waiting-setup")) {
            return "Your 5-digit Control number is claimed "
                    + "automatically once setup finishes.";
        }
        return "5-digit migration runs automatically; "
                + "your current number keeps working as "
                + "an alias afterwards.";
    }

    /**
     * Record a relay-claimed 5-digit primary without
     * losing the old number: alias + local mapping +
     * provisioning-admin follow + Telecom account
     * address refresh. Contacts/threads/history are
     * keyed by identity and deliberately untouched.
     */
    public static synchronized String applyClaimed(
            Context c, String primary,
            Collection<String> relayNumbers) {
        if (!isFiveDigit(primary)) return "";
        String oldPrimary = CallManager.myNumber(c);
        String oldAlias = CallManager.aliasNumber(c);
        String alias = chooseAlias(primary, relayNumbers,
                oldPrimary, oldAlias);
        String map = mapping(c);
        map = mergeMapping(map, oldPrimary, primary);
        if (!alias.isEmpty()) {
            map = mergeMapping(map, alias, primary);
        }
        try {
            Prefs.get(c).edit()
                    .putString(Prefs.KEY_CALL_NUMBER, primary)
                    .putString(Prefs.KEY_CALL_NUMBER_ALIAS,
                            alias)
                    .putString(
                            Prefs.KEY_CALL_NUMBER_LEGACY_MAP,
                            map)
                    .putString(
                            Prefs.KEY_CALL_NUMBER_MIGRATION_STATE,
                            "done " + MARKER)
                    .apply();
        } catch (Throwable t) {}
        // Provisioning admin follows the same identity:
        // if the admin account was my old number, it is
        // now my 5-digit number (alias access also kept).
        try {
            AdminAccount.onNumberMigrated(c, oldPrimary,
                    primary);
            if (!alias.isEmpty()) {
                AdminAccount.onNumberMigrated(c, alias,
                        primary);
            }
        } catch (Throwable t) {}
        try {
            TelecomCalls.refreshAddressIfNeeded(c);
        } catch (Throwable t) {}
        return alias;
    }

    /**
     * Automatic road, called from launcher start and
     * the wake service: existing non-5-digit accounts
     * migrate, finished-setup accounts with no number
     * claim their 5-digit default. Before setup is
     * done we wait, so a profile import cannot inherit
     * a number claimed for a throwaway identity; every
     * manual claim road claims 5 digits regardless.
     * Throttled, single-flight, never blocks the caller.
     */
    public static void ensureFiveDigit(final Context ctx) {
        try {
            if (ctx == null) return;
            final Context app = ctx.getApplicationContext();
            String my = CallManager.myNumber(app);
            if (isFiveDigit(my)) {
                if (!state(app).startsWith("done")) {
                    setState(app, "done " + MARKER);
                }
                return;
            }
            if (my.isEmpty() && !Prefs.get(app).getBoolean(
                    Prefs.KEY_FIRSTRUN_DONE, false)) {
                setState(app, "waiting-setup " + MARKER);
                return;
            }
            long now = System.currentTimeMillis();
            long last = Prefs.get(app).getLong(
                    Prefs.KEY_CALL_NUMBER_MIGRATION_ATTEMPT,
                    0L);
            if (now - last < RETRY_MS) return;
            if (!IN_FLIGHT.compareAndSet(false, true)) return;
            Prefs.get(app).edit().putLong(
                    Prefs.KEY_CALL_NUMBER_MIGRATION_ATTEMPT,
                    now).apply();
            Thread t = new Thread(new Runnable() {
                @Override public void run() {
                    try {
                        RelayClient.core(app).register();
                        java.util.Map<String, Object> res =
                                RelayClient.core(app)
                                        .claimNumber(5);
                        String number = RelayJson.str(res,
                                SubscriptionService
                                        .EXTRA_NUMBER);
                        List<String> numbers =
                                new ArrayList<>();
                        Object obj = res.get("numbers");
                        if (obj instanceof List) {
                            for (Object o : (List<?>) obj) {
                                numbers.add(
                                        String.valueOf(o));
                            }
                        }
                        if (isFiveDigit(number)) {
                            applyClaimed(app, number,
                                    numbers);
                        } else {
                            // Relay build without 5-digit
                            // support: keep whatever we
                            // hold, remember a returned
                            // legacy number as alias only,
                            // retry later. Never demote an
                            // existing primary.
                            if (CallManager.myNumber(app)
                                            .isEmpty()
                                    && isControlNumber(
                                            number)) {
                                Prefs.get(app).edit()
                                        .putString(Prefs
                                                .KEY_CALL_NUMBER_ALIAS,
                                                number)
                                        .apply();
                            }
                            setState(app, "relay-non5 "
                                    + MARKER);
                        }
                    } catch (Throwable th) {
                        setState(app, "failed " + MARKER);
                    } finally {
                        IN_FLIGHT.set(false);
                    }
                }
            }, "five-digit-migration-389");
            t.setDaemon(true);
            t.start();
        } catch (Throwable t) {}
    }
}
