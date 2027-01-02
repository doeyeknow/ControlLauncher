/* M1 provenance: exact-patch-java. Verbatim from patches/src/InjectedBridge.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Injects Control's command receiver into a debuggable repack
 * (3.216, Tim: "add a receiver to a debuggable app that listens
 * for commands and call non exported functions").
 *
 * On by default when a debuggable conversion is staged (toggle
 * in the Inject receiver screen; explicit off respected), or
 * when explicitly staged there. The receiver dex ships as the
 * control-inject.dex asset, is added to the target as the next
 * classesN.dex, and a <receiver> element (exported, token-hash
 * meta-data, COMMAND intent-filter) is added to its manifest.
 * The per-package token stays in Control's private prefs; only
 * its SHA-256 hash enters the target APK.
 */
public final class InjectedBridge {

    public static final String RECEIVER_CLASS =
            "app.control.inject.ControlCommandReceiver";
    public static final String ACTION = "app.control.inject.COMMAND";
    public static final String META_TOKEN_HASH =
            "app.control.inject.TOKEN_HASH";
    private static final String PREFS = "inject_bridge";
    private static final String TAG = "ControlInject";

    private InjectedBridge() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Explicit stage: inject even without debuggable staging. */
    public static boolean staged(Context ctx, String pkg) {
        return prefs(ctx).getBoolean("staged_" + pkg, false);
    }

    /** Explicit off: never inject, even for debuggable repacks. */
    public static boolean disabled(Context ctx, String pkg) {
        return prefs(ctx).getBoolean("off_" + pkg, false);
    }

    /** 3.270/3.272: disable ad components in the repack
     *  manifest. ON by default for debuggable repacks (Tim:
     *  ads would not disable -- the staged checkbox defaulted
     *  off and the runtime bypass needed a broadcast to a
     *  copy that cannot install over the same-package
     *  original). Explicit uncheck is respected. */
    public static boolean adBypassStaged(Context ctx, String pkg) {
        SharedPreferences p = prefs(ctx);
        if (!p.contains("ads_" + pkg)) return true;
        return p.getBoolean("ads_" + pkg, true);
    }

    public static void setAdBypassStaged(Context ctx, String pkg,
                                          boolean on) {
        prefs(ctx).edit().putBoolean("ads_" + pkg, on).apply();
    }

    /** Pure: manifest components the ad bypass disables. */
    public static int disableAdComponents(BinXml manifest) {
        int changed = 0;
        if (manifest == null) return 0;
        // 3.277 (Tim: converted apps will not open):
        // never disable providers (init hooks -- e.g.
        // MobileAdsInitProvider / app-startup providers;
        // disabling them crashes the converted app on
        // launch) or activity-aliases (launcher alias).
        for (String kind : new String[]{"activity",
                "service", "receiver"}) {
            for (BinXml.Element el : manifest.findAll(kind)) {
                String name = el.androidAttrString("name");
                // 3.286: never disable the launcher
                // activity -- an app whose main
                // class sits under an SDK-named
                // package got its entry point
                // disabled and would not open.
                if (name != null && AdScan.isAdComponent(name)
                        && !("activity".equals(kind)
                                && isLauncherActivity286(el))) {
                    el.setAndroidAttr("enabled",
                            Arsc.Value.bool(false));
                    changed++;
                }
            }
        }
        return changed;
    }

    /** MAIN/LAUNCHER intent-filter on this element? */
    static boolean isLauncherActivity286(
            BinXml.Element el) {
        try {
            for (BinXml.Element filter
                    : el.childElements("intent-filter")) {
                boolean main = false;
                boolean launcher = false;
                for (BinXml.Element action
                        : filter.childElements("action")) {
                    if ("android.intent.action.MAIN"
                            .equals(action
                                    .androidAttrString(
                                            "name"))) {
                        main = true;
                    }
                }
                for (BinXml.Element cat
                        : filter.childElements(
                                "category")) {
                    if ("android.intent.category.LAUNCHER"
                            .equals(cat
                                    .androidAttrString(
                                            "name"))) {
                        launcher = true;
                    }
                }
                if (main && launcher) return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static void setStaged(Context ctx, String pkg, boolean on) {
        prefs(ctx).edit()
                .putBoolean("staged_" + pkg, on)
                .putBoolean("off_" + pkg, !on)
                .apply();
    }

    public static String lastResult(Context ctx, String pkg) {
        return prefs(ctx).getString("last_" + pkg, "");
    }

    // 3.350 (Tim: decompiler doesn't give the option to
    // inject the helper): one shared, visible helper state
    // for every decompiler road — Beta debugger, prior
    // ResourceEditor, inspector. Injection itself happens
    // in the debuggable repackage (beforeRepackage); these
    // states name where that road stands so the option is
    // never hidden or assumed. Token stays local; only
    // its hash enters the target APK.
    public static final String MARKER350 =
            "inject-helper-visible-3.350";
    public static final String MARKER352 =
            "inject-helper-top-3.352";
    // 3.353 (Tim screenshot: helper staged, app not
    // running, duplicate Inject buttons, tap only
    // staged): ONE primary button whose tap actually
    // does the next real step -- arm + launch + ping
    // when the debuggable copy is installed, else
    // stage + run the debuggable conversion that
    // injects the receiver. Errors land in-window.
    public static final String MARKER353 =
            "inject-helper-button-3.353";

    public static boolean injected(Context ctx, String pkg) {
        return prefs(ctx).getLong("injected_at_" + pkg, 0) > 0;
    }

    public static boolean expired(Context ctx, String pkg) {
        return prefs(ctx).getBoolean("expired_" + pkg, false);
    }

    public static boolean armed(Context ctx, String pkg) {
        long until = prefs(ctx).getLong("armed_until_" + pkg, 0);
        return until > System.currentTimeMillis()
                && !expired(ctx, pkg);
    }

    public static long armedMinutesLeft(Context ctx,
                                        String pkg) {
        long until = prefs(ctx).getLong("armed_until_" + pkg, 0);
        long left = until - System.currentTimeMillis();
        return left <= 0 ? 0 : (left + 59999) / 60000;
    }

    /** Stage injection on the next debuggable repackage. */
    public static void stageInject(Context ctx, String pkg) {
        setStaged(ctx, pkg, true);
        prefs(ctx).edit()
                .putBoolean("expired_" + pkg, false)
                .apply();
        journal(ctx, pkg, "inject staged for repackage");
    }

    /** Called by beforeRepackage once the receiver dex +
     *  manifest entry are in the repack. */
    public static void markInjected(Context ctx, String pkg) {
        prefs(ctx).edit()
                .putLong("injected_at_" + pkg,
                        System.currentTimeMillis())
                .putBoolean("expired_" + pkg, false)
                .apply();
    }

    public static void arm(Context ctx, String pkg,
                           int minutes) {
        prefs(ctx).edit()
                .putLong("armed_until_" + pkg,
                        System.currentTimeMillis()
                                + minutes * 60000L)
                .putBoolean("expired_" + pkg, false)
                .apply();
        journal(ctx, pkg, "helper armed " + minutes + " min");
    }

    public static void disarm(Context ctx, String pkg) {
        prefs(ctx).edit()
                .putLong("armed_until_" + pkg, 0)
                .apply();
        journal(ctx, pkg, "helper disarmed");
    }

    /** Expire: rotate token (installed copy's hash no
     *  longer matches), disarm, mark expired until the
     *  next inject/reinject repackage. */
    public static void expire(Context ctx, String pkg) {
        rotateToken(ctx, pkg);
        prefs(ctx).edit()
                .putLong("armed_until_" + pkg, 0)
                .putBoolean("expired_" + pkg, true)
                .apply();
        journal(ctx, pkg,
                "helper expired; token rotated");
    }

    public static void journal(Context ctx, String pkg,
                               String entry) {
        try {
            SharedPreferences p = prefs(ctx);
            String j = entry + "\n"
                    + p.getString("journal_" + pkg, "");
            if (j.length() > 8000) j = j.substring(0, 8000);
            p.edit().putString("journal_" + pkg, j).apply();
        } catch (Throwable ignored) {
        }
    }

    public static String journal(Context ctx, String pkg) {
        return prefs(ctx).getString("journal_" + pkg, "");
    }

    /** One-line visible status for every decompiler road. */
    public static String statusLine(Context ctx, String pkg) {
        if (pkg == null) return MARKER352 + " · no target";
        String state;
        if (disabled(ctx, pkg)) {
            state = "off (explicit) — tap Inject helper "
                    + "to stage it again";
        } else if (expired(ctx, pkg)) {
            state = "EXPIRED — token rotated; Reinject "
                    + "(repackage) to use it again";
        } else if (armed(ctx, pkg)) {
            state = "INJECTED + ARMED ("
                    + armedMinutesLeft(ctx, pkg)
                    + " min left)";
        } else if (injected(ctx, pkg)) {
            state = "INJECTED, not armed — tap Arm helper";
        } else if (staged(ctx, pkg)) {
            state = targetDebuggable353(ctx, pkg)
                    ? "staged + installed copy is "
                    + "debuggable — tap Arm + launch "
                    + "+ ping helper"
                    : "staged — next: tap Inject "
                    + "helper to make the debuggable "
                    + "copy (receiver injects there), "
                    + "install it, then tap again to "
                    + "arm + launch + ping";
        } else {
            state = "not injected yet — tap Inject helper "
                    + "(stages it into the debuggable "
                    + "repackage; on by default there)";
        }
        String last = lastResult(ctx, pkg);
        return MARKER352 + " · helper: " + state
                + (last.isEmpty() ? "" : "\nLast: " + last);
    }

    /** Installed modified copy to talk to: clone if
     *  present, else the same-package copy. */
    public static String target353(Context ctx,
                                   String pkg) {
        boolean clone = InstalledAppTruth
                .of(ctx, pkg + ".clone").installed;
        return AdScan.targetPackage(pkg, clone);
    }

    public static boolean targetDebuggable353(
            Context ctx, String pkg) {
        return InstalledAppTruth
                .of(ctx, target353(ctx, pkg))
                .debuggable;
    }

    /** Label for the ONE primary inject button. */
    public static String primaryLabel353(
            Context ctx, String pkg) {
        if (expired(ctx, pkg)) {
            return "Reinject helper";
        }
        if (targetDebuggable353(ctx, pkg)
                || injected(ctx, pkg)) {
            return armed(ctx, pkg)
                    ? "Launch + ping helper (armed)"
                    : "Arm + launch + ping helper";
        }
        return "Inject helper";
    }

    /** Primary tap: actually inject / arm / launch /
     *  ping, whichever is the real next step. Result
     *  and errors are written to out in-window.
     *  makeDebuggable runs the host screen's
     *  conversion (which injects the receiver);
     *  null = stage + name the next step. */
    public static void activate353(
            final Activity activity,
            final String pkg,
            final android.widget.TextView out,
            Runnable makeDebuggable) {
        try {
            if (pkg == null || pkg.isEmpty()) {
                out.setText(MARKER353
                        + " · no target app");
                return;
            }
            if (expired(activity, pkg)) {
                stageInject(activity, pkg);
                out.setText(MARKER353 + " · expired: "
                        + "reinject staged — repackage "
                        + "+ reinstall the debuggable "
                        + "copy, then tap again to arm "
                        + "+ launch + ping.");
                return;
            }
            final String target =
                    target353(activity, pkg);
            boolean live = targetDebuggable353(
                    activity, pkg)
                    || injected(activity, pkg);
            if (!live) {
                stageInject(activity, pkg);
                if (makeDebuggable != null) {
                    out.setText(MARKER353
                            + " · injecting: making "
                            + "the debuggable copy "
                            + "(receiver goes in "
                            + "during repackage)…");
                    makeDebuggable.run();
                } else {
                    out.setText(MARKER353
                            + " · staged. Next: Make "
                            + "debuggable + receiver / "
                            + "Beta workflow, install "
                            + "the copy, then tap "
                            + "again to arm + launch "
                            + "+ ping.");
                }
                return;
            }
            arm(activity, pkg, 60);
            stageInject(activity, pkg);
            String launchNote;
            try {
                android.content.Intent launch =
                        activity.getPackageManager()
                        .getLaunchIntentForPackage(
                                target);
                if (launch == null) {
                    launchNote = "no launcher "
                            + "activity for "
                            + target
                            + " (pinging anyway)";
                } else {
                    launch.addFlags(
                        android.content.Intent
                        .FLAG_ACTIVITY_NEW_TASK);
                    activity.startActivity(launch);
                    launchNote = "launched "
                            + target;
                }
            } catch (Throwable t) {
                launchNote = "launch failed: " + t
                        + " (pinging anyway)";
            }
            out.setText(MARKER353 + " · armed 60 min, "
                    + launchNote + ", pinging…");
            journal(activity, pkg,
                    "primary: armed+launch " + target);
            out.postDelayed(() -> ping353(
                    activity, pkg, target, out),
                    1500L);
        } catch (Throwable t) {
            try {
                out.setText(MARKER353
                        + " · failed: " + t);
            } catch (Throwable ignored) {
            }
        }
    }

    private static void ping353(
            final Activity activity,
            final String pkg, final String target,
            final android.widget.TextView out) {
        try {
            android.content.Intent intent =
                    new android.content.Intent(ACTION);
            intent.setComponent(
                    new android.content.ComponentName(
                            target, RECEIVER_CLASS));
            intent.putExtra("token",
                    token(activity, pkg));
            intent.putExtra("cmd", "ping");
            activity.sendOrderedBroadcast(intent,
                    null,
                    new android.content
                            .BroadcastReceiver() {
                        @Override public void onReceive(
                                Context c,
                                android.content.Intent i) {
                            int code = getResultCode();
                            String data =
                                    getResultData();
                            if (code == 0
                                    && data == null) {
                                out.setText(MARKER353
                                    + " · armed + launched "
                                    + target
                                    + ", but ping got no "
                                    + "answer — receiver "
                                    + "not in this copy or "
                                    + "token mismatch. "
                                    + "Next: Reinject "
                                    + "helper (repackage "
                                    + "+ reinstall), then "
                                    + "tap again.");
                                journal(activity, pkg,
                                    "primary ping: "
                                    + "no answer");
                            } else {
                                markInjected(activity,
                                        pkg);
                                out.setText(MARKER353
                                    + " · helper LIVE in "
                                    + target
                                    + " — ping code "
                                    + code
                                    + (data == null
                                        ? ""
                                        : ": " + data)
                                    + " · armed "
                                    + armedMinutesLeft(
                                        activity, pkg)
                                    + " min");
                                journal(activity, pkg,
                                    "primary ping code "
                                    + code);
                            }
                        }
                    }, null, 0, null, null);
        } catch (Throwable t) {
            out.setText(MARKER353
                    + " · ping failed: " + t);
        }
    }

    public static String token(Context ctx, String pkg) {
        SharedPreferences p = prefs(ctx);
        String token = p.getString("token_" + pkg, null);
        if (token == null || token.length() < 32) {
            byte[] raw = new byte[24];
            new SecureRandom().nextBytes(raw);
            token = hex(raw);
            p.edit().putString("token_" + pkg, token).apply();
        }
        return token;
    }

    public static String rotateToken(Context ctx, String pkg) {
        prefs(ctx).edit().remove("token_" + pkg).apply();
        return token(ctx, pkg);
    }

    public static String tokenHash(String token) {
        try {
            return hex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }

    /** Next free classesN.dex name given existing entry names. */
    public static String nextDexName(Iterable<String> entryNames) {
        int max = 1;
        for (String name : entryNames) {
            if (name == null) continue;
            if (name.equals("classes.dex")) max = Math.max(max, 1);
            else if (name.startsWith("classes") && name.endsWith(".dex")) {
                try {
                    int n = Integer.parseInt(
                            name.substring(7, name.length() - 4));
                    max = Math.max(max, n);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return "classes" + (max + 1) + ".dex";
    }

    /**
     * Hook at the start of both repack paths (swap + clone).
     * Mutates the editor's manifest + fileReplacements in place
     * before they are copied/encoded. Never throws into the
     * repack: failures are recorded and logged, repack proceeds
     * without the receiver rather than dying.
     */
    public static void beforeRepackage(Activity activity) {
        try {
            String pkg = (String) field(activity, "pkg");
            if (pkg == null) return;
            boolean debuggable = stagedDebuggable(activity)
                    || manifestDebuggable(activity);
            if (disabled(activity, pkg)) {
                // 3.244 (Tim): debuggable conversion flips
                // the icon + logos upside down/inverted
                // even when the inject receiver is off.
                if (debuggable) {
                    @SuppressWarnings("unchecked")
                    Map<String, byte[]> repl =
                            (Map<String, byte[]>) field(
                                    activity,
                                    "fileReplacements");
                    String apk = (String) field(activity,
                            "apkPath");
                    if (repl != null) {
                        int flipped = flipBrandMedia(
                                apk, repl);
                        // 3.286: inject-off used to
                        // skip ad disabling entirely,
                        // so "ads ON by default in
                        // repack" silently failed.
                        // Manifest road only here
                        // (no provider = runtime
                        // bypass never auto-arms,
                        // which also honours an
                        // explicit ads-off).
                        int adsOff286 = 0;
                        if (adBypassStaged(activity,
                                pkg)) {
                            BinXml man286 = (BinXml)
                                    field(activity,
                                            "manifest");
                            if (man286 != null) {
                                adsOff286 =
                                        disableAdComponents(
                                                man286);
                                byte[] enc286 =
                                        man286.encode();
                                BinXml.parse(enc286);
                                repl.put(
                                        "AndroidManifest.xml",
                                        enc286);
                            }
                        }
                        record(activity, pkg,
                                "inject off; debuggable "
                                + "conversion flipped+"
                                + "inverted " + flipped
                                + " icon/logo asset(s), "
                                + "ad components disabled="
                                + adsOff286);
                    }
                }
                return;
            }
            if (!debuggable && !staged(activity, pkg)) return;
            // 3.286: read the inject dex FIRST.
            // The manifest was mutated (provider/
            // receiver added, ads disabled) before
            // readAsset; a failure there shipped a
            // manifest declaring AdBypassProvider
            // with no such class -- converted app
            // crashed on every launch. Failure now
            // aborts before any mutation.
            byte[] dex = readAsset(activity,
                    "control-inject.dex");
            if (dex == null || dex.length == 0) {
                record(activity, pkg,
                        "inject skipped: control-inject"
                        + ".dex asset empty; manifest "
                        + "left untouched");
                return;
            }

            BinXml manifest = (BinXml) field(activity, "manifest");
            @SuppressWarnings("unchecked")
            Map<String, byte[]> replacements =
                    (Map<String, byte[]>) field(activity, "fileReplacements");
            String apkPath = (String) field(activity, "apkPath");
            if (manifest == null || replacements == null) {
                record(activity, pkg, "inject skipped: manifest/"
                        + "replacements not ready");
                return;
            }
            List<BinXml.Element> apps =
                    manifest.root().childElements("application");
            if (apps.isEmpty()) {
                record(activity, pkg, "inject skipped: no <application>");
                return;
            }
            BinXml.Element app = apps.get(0);
            String hash = tokenHash(token(activity, pkg));
            BinXml.Element receiver = null;
            for (BinXml.Element el : app.childElements("receiver")) {
                if (RECEIVER_CLASS.equals(el.androidAttrString("name"))) {
                    receiver = el;
                    break;
                }
            }
            boolean receiverExisted286 =
                    receiver != null;
            if (receiver == null) {
                receiver = app.addElement("receiver");
                receiver.setAndroidAttrString("name", RECEIVER_CLASS);
            }
            receiver.setAndroidAttr("exported", Arsc.Value.bool(true));
            receiver.setAndroidAttr("enabled", Arsc.Value.bool(true));
            BinXml.Element meta = null;
            for (BinXml.Element el : receiver.childElements("meta-data")) {
                if (META_TOKEN_HASH.equals(el.androidAttrString("name"))) {
                    meta = el;
                    break;
                }
            }
            if (meta == null) meta = receiver.addElement("meta-data");
            meta.setAndroidAttrString("name", META_TOKEN_HASH);
            meta.setAndroidAttrString("value", hash);
            boolean hasFilter = !receiver.childElements("intent-filter")
                    .isEmpty();
            if (!hasFilter) {
                BinXml.Element filter = receiver.addElement("intent-filter");
                BinXml.Element action = filter.addElement("action");
                action.setAndroidAttrString("name", ACTION);
            }

            // 3.218: automatically update the manifest so every
            // activity/alias is exported in the debuggable copy
            // (Tim: "automatically update manifest export
            // activities") — no separate Make-exported tap needed
            // in the one-tap debuggable repack flow.
            // 3.270: ad-bypass provider re-arms a persisted
            // ads_bypass on every app start (exported=false).
            String manifestPkg = manifest.root() == null ? pkg
                    : manifest.root().attr(null, "package") == null
                            ? pkg : manifest.root()
                                    .attr(null, "package").stringValue;
            if (manifestPkg == null) manifestPkg = pkg;
            BinXml.Element provider = null;
            for (BinXml.Element el : app.childElements("provider")) {
                if ("app.control.inject.AdBypassProvider".equals(
                        el.androidAttrString("name"))) {
                    provider = el;
                    break;
                }
            }
            boolean providerExisted286 =
                    provider != null;
            if (provider == null) {
                provider = app.addElement("provider");
                provider.setAndroidAttrString("name",
                        "app.control.inject.AdBypassProvider");
            }
            provider.setAndroidAttrString("authorities",
                    manifestPkg + ".control.adbypass");
            provider.setAndroidAttr("exported", Arsc.Value.bool(false));
            // 3.286: explicit ads-off in the
            // repack also disables the provider,
            // so the runtime bypass does not
            // auto-arm on first launch against
            // that choice. Manual ads_bypass
            // still works for the session.
            provider.setAndroidAttr("enabled",
                    Arsc.Value.bool(adBypassStaged(
                            activity, pkg)));
            int adsDisabled = adBypassStaged(activity, pkg)
                    ? disableAdComponents(manifest) : 0;
            int autoExported = autoExportActivities(manifest);
            // dex read before manifest mutation
            // (3.286, see above).
            java.util.ArrayList<String> names =
                    new java.util.ArrayList<>(replacements.keySet());
            if (apkPath != null && new File(apkPath).isFile()) {
                ZipFile zip = new ZipFile(apkPath);
                try {
                    java.util.Enumeration<? extends ZipEntry> entries =
                            zip.entries();
                    while (entries.hasMoreElements())
                        names.add(entries.nextElement().getName());
                } finally {
                    zip.close();
                }
            }
            String dexName = nextDexName(names);
            // 3.286: re-repacking an already-
            // injected APK added a duplicate dex
            // (duplicate classes) and flipped
            // already-flipped icons back upright.
            boolean alreadyInjected286 =
                    receiverExisted286
                    && providerExisted286;
            if (!alreadyInjected286) {
                replacements.put(dexName, dex);
            } else {
                dexName = "(already injected)";
            }
            // 3.219 (Tim): logo/icons/splash media
            // inside the repackaged APK itself are
            // converted upside down with inverted
            // colors, so the debuggable clone is
            // visually distinct everywhere.
            int mediaFlipped = alreadyInjected286
                    ? 0 : flipBrandMedia(
                            apkPath, replacements);
            // Encode ourselves too: covers inject-only repacks where
            // neither manifestDirty nor debuggable staging would make
            // the repack path encode the manifest. The path's own
            // encode (same object) overwrites with identical content.
            byte[] encoded = manifest.encode();
            BinXml.parse(encoded);
            replacements.put("AndroidManifest.xml", encoded);
            markInjected(activity, pkg);
            journal(activity, pkg,
                    "helper injected as " + dexName);
            record(activity, pkg, "receiver injected as " + dexName
                    + " (exported, token-hash gated), "
                    + autoExported + " activit(ies) auto-exported"
                    + " in manifest, " + mediaFlipped
                    + " logo/icon/splash asset(s) flipped"
                    + "+inverted, ad components disabled="
                    + adsDisabled + " (ad-bypass-fix-3.272), debuggable="
                    + debuggable
                    + " repack of " + pkg);
            Log.i(TAG, lastResult(activity, pkg));
        } catch (Throwable t) {
            Log.w(TAG, "inject failed", t);
            try {
                String pkg = (String) field(activity, "pkg");
                if (pkg != null) record(activity, pkg,
                        "inject FAILED (repack continues without "
                                + "receiver): " + t);
            } catch (Throwable ignored) {
            }
        }
    }

    /** True when the staged manifest already says debuggable. */
    private static boolean manifestDebuggable(Activity activity) {
        try {
            BinXml manifest = (BinXml) field(activity, "manifest");
            if (manifest == null || manifest.root() == null)
                return false;
            for (BinXml.Element app : manifest.root()
                    .childElements("application")) {
                BinXml.Attr attr = app.androidAttr("debuggable");
                if (attr != null && BulkExport.classify(
                        Integer.valueOf(attr.dataType), attr.data,
                        attr.stringValue) == BulkExport.State.TRUE)
                    return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * Stage exported=true on every activity/activity-alias whose
     * exported value is absent or a literal (reference/other
     * forms are left untouched, same rule as BulkExport).
     * Returns how many were changed.
     */
    public static int autoExportActivities(BinXml manifest) {
        int changed = 0;
        if (manifest == null) return 0;
        for (String kind : new String[]{"activity",
                "activity-alias"}) {
            for (BinXml.Element el : manifest.findAll(kind)) {
                BinXml.Attr attr = el.androidAttr("exported");
                BulkExport.State state = attr == null
                        ? BulkExport.State.ABSENT
                        : BulkExport.classify(
                                Integer.valueOf(attr.dataType),
                                attr.data,
                                attr.stringValue != null
                                        ? attr.stringValue
                                        : attr.rawValue);
                if (state == BulkExport.State.ABSENT
                        || state == BulkExport.State.FALSE) {
                    el.setAndroidAttr("exported",
                            Arsc.Value.bool(true));
                    changed++;
                }
            }
        }
        return changed;
    }

    /** Pure: brand-ish base name (icon/logo/...)? */
    public static boolean isBrandName(String base) {
        if (base == null) return false;
        return base.contains("ic_launcher")
                || base.contains("launcher_icon")
                || base.contains("launcher")
                || base.contains("logo")
                || base.contains("wordmark")
                || base.contains("logotype")
                || base.contains("brand")
                || base.contains("emblem")
                || base.contains("crest")
                || base.contains("favicon")
                || base.contains("splash")
                || base.contains("appicon")
                || base.contains("app_icon")
                || base.contains("icon_")
                || base.startsWith("icon.")
                || base.startsWith("icon_")
                || base.contains("_icon")
                || base.contains("startup_image")
                || base.contains("launch_image");
    }

    /** Pure: is this entry logo/icon/splash media? */
    public static boolean isBrandMedia(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(
                java.util.Locale.US);
        // Nine-patch chunks would be destroyed by a
        // bitmap re-encode; leave .9.png alone.
        if (n.endsWith(".9.png")) return false;
        if (!(n.endsWith(".png") || n.endsWith(".jpg")
                || n.endsWith(".jpeg")
                || n.endsWith(".webp"))) {
            return false;
        }
        if (!(n.startsWith("res/")
                || n.startsWith("assets/"))) {
            return false;
        }
        String base = n.substring(
                n.lastIndexOf('/') + 1);
        // Adaptive-icon layers in mipmap folders are
        // icon layers whatever they are called.
        if (n.startsWith("res/mipmap")
                && (base.contains("foreground")
                        || base.contains("background")
                        || base.contains("monochrome"))) {
            return true;
        }
        return isBrandName(base);
    }

    /**
     * Pure: vector/adaptive drawable XML for an
     * icon/logo (3.244: vector icons flip too, not
     * just bitmaps).
     */
    public static boolean isBrandVector(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(
                java.util.Locale.US);
        if (!n.endsWith(".xml")) return false;
        if (!(n.startsWith("res/drawable")
                || n.startsWith("res/mipmap"))) {
            return false;
        }
        String base = n.substring(
                n.lastIndexOf('/') + 1);
        return isBrandName(base);
    }

    /** Pure: invert RGB, keep alpha. */
    public static int invertColor(int argb) {
        return (argb & 0xff000000)
                | (~argb & 0x00ffffff);
    }

    /**
     * Flip a vector drawable upside down + invert
     * its literal colours: wrap all children in a
     * group rotated 180 degrees about the viewport
     * centre. Colour references (@color/...) cannot
     * be inverted here and are left as-is.
     * Returns encoded binary XML, or null if this
     * is not a vector / cannot be transformed.
     */
    public static byte[] flipVectorXml(byte[] raw) {
        try {
            BinXml xml = BinXml.parse(raw);
            BinXml.Element root = xml.root();
            if (root == null
                    || !"vector".equals(root.name)) {
                return null;
            }
            float vw = floatAttr(root, "viewportWidth",
                    108f);
            float vh = floatAttr(root,
                    "viewportHeight", 108f);
            invertColors(root);
            java.util.List<Object> kids =
                    new java.util.ArrayList<>(
                            root.children);
            root.children.clear();
            BinXml.Element group =
                    root.addElement("group");
            setFloatAttr(group, "rotation", 180f,
                    android.R.attr.rotation);
            setFloatAttr(group, "pivotX", vw / 2f,
                    android.R.attr.pivotX);
            setFloatAttr(group, "pivotY", vh / 2f,
                    android.R.attr.pivotY);
            for (Object kid : kids) {
                group.children.add(kid);
                if (kid instanceof BinXml.Element) {
                    ((BinXml.Element) kid).parent =
                            group;
                }
            }
            byte[] encoded = xml.encode();
            BinXml.parse(encoded);
            return encoded;
        } catch (Throwable t) {
            return null;
        }
    }

    private static float floatAttr(
            BinXml.Element el, String name,
            float fallback) {
        BinXml.Attr attr = el.androidAttr(name);
        if (attr == null) return fallback;
        if (attr.dataType == 4) {
            return Float.intBitsToFloat(attr.data);
        }
        return fallback;
    }

    private static void setFloatAttr(
            BinXml.Element el, String name,
            float value, int resourceId) {
        BinXml.Attr attr = el.setAndroidAttr(name,
                new Arsc.Value(4,
                        Float.floatToIntBits(value),
                        null));
        if (attr != null) {
            attr.resourceId = resourceId;
        }
    }

    private static void invertColors(
            BinXml.Element el) {
        for (BinXml.Attr attr : el.attrs) {
            if (attr.name == null) continue;
            boolean colour = attr.name.equals(
                    "fillColor")
                    || attr.name.equals("strokeColor")
                    || attr.name.equals("tint")
                    || attr.name.equals("color");
            // TypedValue colour types 0x1c..0x1f.
            if (colour && attr.dataType >= 0x1c
                    && attr.dataType <= 0x1f) {
                attr.data = invertColor(attr.data);
                attr.dataType = 0x1c;
            }
        }
        for (BinXml.Element kid : el.childElements()) {
            invertColors(kid);
        }
    }

    /**
     * Transform brand media entries in place via
     * fileReplacements: rotate 180 degrees
     * (upside down) + invert RGB, alpha kept.
     * Re-encoded in the original format.
     * Undecodable entries are left untouched.
     */
    public static int flipBrandMedia(String apkPath,
            Map<String, byte[]> replacements) {
        int flipped = 0;
        if (apkPath == null
                || !new File(apkPath).isFile()) {
            return 0;
        }
        try {
            ZipFile zip = new ZipFile(apkPath);
            try {
                java.util.Enumeration<? extends ZipEntry>
                        entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry e = entries.nextElement();
                    String name = e.getName();
                    boolean vector =
                            isBrandVector(name);
                    if (e.isDirectory()
                            || (!isBrandMedia(name)
                                    && !vector)
                            || replacements.containsKey(
                                    name)) {
                        continue;
                    }
                    try {
                        InputStream in = zip
                                .getInputStream(e);
                        ByteArrayOutputStream raw =
                                new ByteArrayOutputStream();
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            raw.write(buf, 0, n);
                        }
                        in.close();
                        if (vector) {
                            byte[] flippedXml =
                                    flipVectorXml(raw
                                            .toByteArray());
                            if (flippedXml != null) {
                                replacements.put(name,
                                        flippedXml);
                                flipped++;
                            }
                            continue;
                        }
                        Bitmap src = BitmapFactory
                                .decodeByteArray(
                                        raw.toByteArray(),
                                        0, raw.size());
                        if (src == null) continue;
                        Bitmap out = Bitmap.createBitmap(
                                src.getWidth(),
                                src.getHeight(),
                                Bitmap.Config.ARGB_8888);
                        Canvas canvas = new Canvas(out);
                        Matrix matrix = new Matrix();
                        matrix.postRotate(180f,
                                src.getWidth() / 2f,
                                src.getHeight() / 2f);
                        Paint paint = new Paint(
                                Paint.FILTER_BITMAP_FLAG);
                        // Invert RGB, keep alpha.
                        paint.setColorFilter(
                                new ColorMatrixColorFilter(
                                        new ColorMatrix(
                                                new float[]{
                        -1, 0, 0, 0, 255,
                        0, -1, 0, 0, 255,
                        0, 0, -1, 0, 255,
                        0, 0, 0, 1, 0})));
                        canvas.drawBitmap(src, matrix,
                                paint);
                        String lower = name.toLowerCase(
                                java.util.Locale.US);
                        Bitmap.CompressFormat format =
                                lower.endsWith(".jpg")
                                        || lower.endsWith(
                                                ".jpeg")
                                        ? Bitmap.CompressFormat
                                                .JPEG
                                        : lower.endsWith(
                                                ".webp")
                                                ? Bitmap
                                                .CompressFormat
                                                .WEBP
                                                : Bitmap
                                                .CompressFormat
                                                .PNG;
                        ByteArrayOutputStream encoded =
                                new ByteArrayOutputStream();
                        if (out.compress(format, 95,
                                encoded)) {
                            replacements.put(name,
                                    encoded.toByteArray());
                            flipped++;
                        }
                        if (!src.isRecycled()) {
                            src.recycle();
                        }
                        if (!out.isRecycled()) {
                            out.recycle();
                        }
                    } catch (Throwable ignored) {
                    }
                }
            } finally {
                zip.close();
            }
        } catch (Throwable ignored) {
        }
        return flipped;
    }

    private static void record(Context ctx, String pkg, String text) {
        prefs(ctx).edit().putString("last_" + pkg, text).apply();
    }

    private static boolean stagedDebuggable(Activity activity) {
        try {
            List<?> changes = (List<?>) field(activity, "changes");
            if (changes == null) return false;
            for (Object change : changes) {
                Field desc = change.getClass().getDeclaredField("desc");
                desc.setAccessible(true);
                Object value = desc.get(change);
                if (value != null
                        && String.valueOf(value).startsWith("Make debuggable"))
                    return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static Object field(Object target, String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    private static byte[] readAsset(Context ctx, String name)
            throws Exception {
        InputStream in = ctx.getAssets().open(name);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toByteArray();
        } finally {
            in.close();
        }
    }
}
