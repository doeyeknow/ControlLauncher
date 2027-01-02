package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.telephony.SmsManager;
import android.text.InputType;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

/**
 * 3.348 (Tim): Messages fixed across Finder / ring / stack
 * views over the same unified stores (SMS/MMS provider,
 * notification feed, relay/BYO stores every view already
 * reads). Two separate entry settings: which view the
 * Messages page uses, and which view the ring-menu Messages
 * icon opens. Compose, sorting and reply in every view.
 * Reply roads per source: relay/BYO, carrier SMS,
 * notification reply action, and — only for a debuggable
 * repack carrying Control's injected receiver — the injected
 * reply handler (token-local), so the message sends without
 * leaving Messages. A non-debuggable app has no injection
 * road; that limit is named, never faked, and signature
 * detection is never disabled to reach it.
 * Marker: messages-views-3.348
 */
public final class MessagesViews348 {

    public static final String MARKER = "messages-views-3.348";
    public static final String PREF_PAGE_VIEW =
            "messages_page_view_348";
    public static final String PREF_RING_VIEW =
            "messages_ring_view_348";
    public static final String PREF_SORT =
            "messages_sort_348";
    public static final String VIEW_FINDER = "finder";
    public static final String VIEW_RING = "ring";
    public static final String VIEW_STACK = "stack";
    public static final String[] SORTS = {
            "newest", "oldest", "name", "source"};
    public static final String[] SORT_LABELS = {
            "Newest first", "Oldest first",
            "Name A–Z", "By source, then newest"};

    private MessagesViews348() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("control_prefs", 0);
    }

    private static String norm(String v, String def) {
        if (VIEW_FINDER.equals(v) || VIEW_RING.equals(v)
                || VIEW_STACK.equals(v)) {
            return v;
        }
        return def;
    }

    /** Messages page view (default stack = MessagesPage). */
    public static String pageView(Context c) {
        try {
            return norm(prefs(c).getString(
                    PREF_PAGE_VIEW, VIEW_STACK), VIEW_STACK);
        } catch (Throwable t) {
            return VIEW_STACK;
        }
    }

    /** Ring-menu Messages icon view (default ring). */
    public static String ringView(Context c) {
        try {
            return norm(prefs(c).getString(
                    PREF_RING_VIEW, VIEW_RING), VIEW_RING);
        } catch (Throwable t) {
            return VIEW_RING;
        }
    }

    public static String sortMode(Context c) {
        try {
            String s = prefs(c).getString(PREF_SORT, "newest");
            for (String m : SORTS) {
                if (m.equals(s)) return s;
            }
        } catch (Throwable ignored) {
        }
        return "newest";
    }

    public static void setSortMode(Context c, String mode) {
        try {
            prefs(c).edit().putString(PREF_SORT, mode).apply();
        } catch (Throwable ignored) {
        }
    }

    /** Open the Messages page in its configured view. */
    public static void openPage(Context c, Intent extras) {
        openView(c, pageView(c), extras);
    }

    /** Open the ring-menu Messages icon's configured view. */
    public static void openRingIcon(Context c, Intent extras) {
        openView(c, ringView(c), extras);
    }

    public static void openView(Context c, String view,
                                Intent extras) {
        try {
            StartupGuard.breadcrumb(c, MARKER + " open " + view);
            if (VIEW_FINDER.equals(view)) {
                Intent i = FinderMessagesActivity.intent(c);
                copyExtras(extras, i);
                InstalledApps.startFloatingWindow(c, i);
            } else if (VIEW_RING.equals(view)) {
                MessageRingActivity.openForced348(c, extras);
            } else {
                // 3.374 (Tim): stack view appears
                // in the ring activity, transparent,
                // no background/window chrome --
                // not a floating dark window.
                MessageRingActivity.openStack374(
                        c, extras);
            }
        } catch (Throwable t) {
            try {
                Toast.makeText(c, "Messages open failed: " + t,
                        Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
        }
    }

    private static void copyExtras(Intent from, Intent to) {
        if (from == null) return;
        try {
            to.putExtras(from);
        } catch (Throwable ignored) {
        }
        try {
            if (from.getData() != null) {
                to.setData(from.getData());
            }
        } catch (Throwable ignored) {
        }
    }

    /** Sort picker shared by ring + stack (Finder has its
     *  own sort menu writing the same records order). */
    public static void showSortPicker(Activity a,
                                      Runnable after) {
        String cur = sortMode(a);
        String[] labels = new String[SORTS.length];
        for (int i = 0; i < SORTS.length; i++) {
            labels[i] = (SORTS[i].equals(cur) ? "✓ " : "")
                    + SORT_LABELS[i];
        }
        Ui.dialogBuilder(a)
                .setTitle("Sort messages")
                .setItems(labels, (d, w) -> {
                    setSortMode(a, SORTS[w]);
                    if (after != null) after.run();
                })
                .show();
    }

    /** Compare helper: name/source strings, null-safe. */
    public static int cmpStr(String a, String b) {
        String x = a == null ? "" : a;
        String y = b == null ? "" : b;
        return x.compareToIgnoreCase(y);
    }

    public interface SendCb {
        void done(boolean ok, String message);
    }

    /**
     * Compose dialog usable from every view: recipient +
     * body, sends in place (SMS / Control-number relay /
     * injected handler when a debuggable package is named).
     */
    public static final String MARKER392 =
            "compose-all-roads-3.392";

    public static void showCompose(Activity a, String pkg,
                                   Runnable after) {
        // 3.392 (Tim: compose shows nothing):
        // plain AlertDialog.Builder + unstyled
        // EditTexts rendered black-on-dark
        // (theme accent/primary #000000), and
        // any show failure was silent. Rebuilt
        // on Ui.dialogBuilder + Ui.input with
        // explicit colors, focus + keyboard,
        // failure toast + breadcrumb, and an
        // isShowing check on every road
        // (Finder tab, Finder standalone, ring).
        try {
            StartupGuard.breadcrumb(a,
                    MARKER392 + " compose open");
            LinearLayout box = Ui.column(a);
            int pad = Ui.dp(a, 16f);
            box.setPadding(pad, pad, pad, pad);
            box.setBackgroundColor(Ui.PANEL);
            EditText to = Ui.input(a,
                    "To (number or 5-digit "
                    + "Control number)");
            to.setInputType(InputType.TYPE_CLASS_PHONE);
            box.addView(to);
            EditText body = Ui.input(a, "Message");
            body.setSingleLine(false);
            body.setMinLines(3);
            body.setGravity(android.view.Gravity.TOP);
            LinearLayout.LayoutParams blp =
                    new LinearLayout.LayoutParams(-1, -2);
            blp.topMargin = Ui.dp(a, 10f);
            box.addView(body, blp);
            AlertDialog d = Ui.dialogBuilder(a)
                    .setTitle("New message")
                    .setView(box)
                    .setPositiveButton("Send", (dd, w) -> {
                        String addr = to.getText()
                                .toString().trim();
                        String text = body.getText()
                                .toString().trim();
                        if (addr.isEmpty()
                                || text.isEmpty()) {
                            Toast.makeText(a,
                                    "Enter a recipient "
                                    + "and a message.",
                                    Toast.LENGTH_LONG)
                                    .show();
                            return;
                        }
                        sendDirect(a, pkg, addr, text,
                                (ok, msg) -> {
                            Toast.makeText(a, msg,
                                    Toast.LENGTH_LONG)
                                    .show();
                            if (ok && after != null) {
                                after.run();
                            }
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .create();
            if (d.getWindow() != null) {
                d.getWindow().setSoftInputMode(
                        WindowManager.LayoutParams
                                .SOFT_INPUT_STATE_VISIBLE);
            }
            d.show();
            if (!d.isShowing()) {
                throw new IllegalStateException(
                        "compose dialog not showing");
            }
            to.requestFocus();
            to.post(() -> {
                try {
                    InputMethodManager imm =
                            (InputMethodManager) a
                            .getSystemService(Context
                                    .INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.showSoftInput(to, 1);
                    }
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable t) {
            try {
                StartupGuard.breadcrumb(a,
                        MARKER392 + " compose FAILED "
                        + t);
            } catch (Throwable ignored) {
            }
            try {
                Toast.makeText(a,
                        "Compose could not open: " + t,
                        Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * Send without leaving Messages. Roads, in order:
     * injected reply handler (debuggable repack only),
     * Control-number/BYO relay, carrier SMS. Anything else
     * is named honestly instead of a dead control.
     */
    public static void sendDirect(Context c, String pkg,
                                  String address, String body,
                                  SendCb cb) {
        if (body == null || body.trim().isEmpty()) {
            cb.done(false, "Nothing to send.");
            return;
        }
        String addr = address == null ? "" : address.trim();
        if (pkg != null && !pkg.isEmpty()
                && injectedHandlerArmed(c, pkg)) {
            sendInjectedReply(c, pkg, addr, body, cb);
            return;
        }
        String digits = addr.replaceAll("[^0-9]", "");
        if (digits.length() == 5 || digits.length() == 7) {
            ByoSms.send(c, digits, body, new ByoSms.Cb<String>() {
                @Override public void ok(String v) {
                    cb.done(true, "Sent to Control number "
                            + digits + ".");
                }
                @Override public void err(String e) {
                    cb.done(false, "Relay send failed: " + e);
                }
            });
            return;
        }
        if (addr.matches("[+0-9][0-9 ()-]{4,}")) {
            // 3.386 gateway road (auto/always;
            // mode Off never reroutes).
            boolean gwThread386 = false;
            for (MmscIms.Stored st386 : MmscIms.storedMessages(c)) {
                if (SmsGateway386.KIND.equals(st386.kind)
                        && SmsGateway386.normalize(addr).equals(st386.from)) {
                    gwThread386 = true;
                    break;
                }
            }
            if (SmsGateway386.shouldUse(c, addr, gwThread386
                    || SmsGateway386.isGatewayThread(c, addr))) {
                SmsGateway386.send(c, addr, body,
                        result -> cb.done(result != null
                                && result.startsWith("Sending"), result));
                return;
            }
            try {
                SmsManager sms = SmsManager.getDefault();
                sms.sendMultipartTextMessage(addr, null,
                        sms.divideMessage(body), null, null);
                cb.done(true, "Text sent to " + addr + ".");
            } catch (Throwable t) {
                cb.done(false, "Text failed: " + t);
            }
            return;
        }
        cb.done(false, pkg != null && !pkg.isEmpty()
                ? "No in-place reply road for " + pkg
                        + ": it is not a debuggable repack with"
                        + " Control's injected handler, and it"
                        + " exposes no notification reply here."
                : "No reply road for \"" + addr + "\" here.");
    }

    /** True only when the installed copy is debuggable and
     *  carries Control's injected receiver token. */
    public static boolean injectedHandlerArmed(Context c,
                                               String pkg) {
        try {
            ApplicationInfo ai = c.getPackageManager()
                    .getApplicationInfo(pkg, 0);
            if ((ai.flags & ApplicationInfo.FLAG_DEBUGGABLE)
                    == 0) {
                return false;
            }
            return InjectedBridge.staged(c, pkg)
                    || InjectedBridge.token(c, pkg) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Token-local ordered broadcast to the injected
     *  receiver's reply handler; result comes back in the
     *  ordered-broadcast result, verified before claiming. */
    public static void sendInjectedReply(Context c, String pkg,
                                         String address,
                                         String body, SendCb cb) {
        try {
            Intent i = new Intent(InjectedBridge.ACTION);
            i.setPackage(pkg);
            i.putExtra("token", InjectedBridge.token(c, pkg));
            i.putExtra("cmd", "reply_message");
            i.putExtra("address", address == null ? "" : address);
            i.putExtra("body", body);
            c.sendOrderedBroadcast(i, null,
                    new BroadcastReceiver() {
                        @Override
                        public void onReceive(Context ctx,
                                              Intent in) {
                            int code = getResultCode();
                            String data = getResultData();
                            boolean ok = code == 1; // inject receiver ok code
                            cb.done(ok, (ok
                                    ? "Sent via injected handler in "
                                            + pkg + ": "
                                    : "Injected handler in " + pkg
                                            + " did not send: ")
                                    + (data == null ? "" : data));
                        }
                    }, null, Activity.RESULT_CANCELED, null, null);
            StartupGuard.breadcrumb(c, MARKER
                    + " injected-reply -> " + pkg);
        } catch (Throwable t) {
            cb.done(false, "Injected reply failed: " + t);
        }
    }
}
