package app.control.launcher;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 3.386 Finder Settings -> Messages &
 * Walkie -> SMS gateway panel. Pair flow
 * + status + unpair. The mode and 3.387
 * Gateway forward choices are the
 * canonical settings rows beside this
 * panel (no duplicate controls here);
 * the module toggle lives only in
 * Modules.
 */
public class SmsGatewayPanel386
        extends LinearLayout {

    private final Activity act;

    public SmsGatewayPanel386(Activity a) {
        super(a);
        this.act = a;
        setOrientation(VERTICAL);
        setPadding(Ui.dp(a, 12f), Ui.dp(a, 8f),
                Ui.dp(a, 12f), Ui.dp(a, 10f));
        rebuild();
        SmsGateway386.pollQuiet(a);
    }

    private void rebuild() {
        removeAllViews();
        Activity a = act;
        addView(Ui.body(a,
                "No pairing needed. When "
                        + "the mode below allows, "
                        + "your text is posted as "
                        + "a signed job to the "
                        + "relay SMS pool; any "
                        + "consenting gateway "
                        + "phone can grab it, "
                        + "atomically claim it "
                        + "(status: relayed), and "
                        + "send it as a carrier "
                        + "text. The pool job body "
                        + "is dictionary-encoded "
                        + "to save data (plain "
                        + "fallback when that "
                        + "doesn't help), and "
                        + "dictionary-encoded "
                        + "replies are decoded "
                        + "here; plain replies "
                        + "arrive unchanged. The "
                        + "carrier text "
                        + "itself is plain — your "
                        + "words unchanged, no "
                        + "relay headers in it. "
                        + "Replies route back to "
                        + "your Control number "
                        + "and arrive as normal "
                        + "text threads from the "
                        + "texter's number; "
                        + "replies in those "
                        + "threads go back "
                        + "through the pool "
                        + "unless the mode is "
                        + "Off. If no gateway "
                        + "claims a text — or the "
                        + "relay pool endpoint "
                        + "isn't deployed yet — "
                        + "it stays queued, "
                        + "waiting for "
                        + "gateway/relay pool, "
                        + "retries, and expires "
                        + "in 24h. It is never "
                        + "silently sent by "
                        + "carrier instead."));
        TextView status = Ui.body(a,
                SmsGateway386.statusText(a));
        addView(status, Ui.wrap(0, 8, 0, 0, a));
        addView(Ui.body(a,
                "Mode is set by the \"SMS "
                        + "gateway mode\" row in "
                        + "Messages & Walkie "
                        + "(currently: "
                        + SmsGateway386.modeLabel(
                                SmsGateway386
                                        .mode(a))
                        + "). The on/off module "
                        + "switch is in Modules."),
                Ui.wrap(0, 6, 0, 0, a));
        // 3.387 forward setting copy +
        // consent warning + coexist/
        // invisible reality. The choice
        // itself is the canonical
        // "Gateway forward" row beside
        // this panel, not a duplicate here.
        addView(Ui.body(a,
                "Gateway forward is set by "
                        + "the \"Gateway "
                        + "forward\" row in "
                        + "Messages & Walkie "
                        + "(currently: "
                        + SmsGateway386
                                .forwardLabel(
                                        SmsGateway386
                                                .forwardMode(
                                                        a))
                        + "). Replies only "
                        + "keeps the gateway "
                        + "owner's own texts "
                        + "untouched. Unmatched "
                        + "too also forwards "
                        + "texts arriving at the "
                        + "gateway phone that "
                        + "aren't replies to a "
                        + "Control conversation; "
                        + "All incoming forwards "
                        + "every text arriving "
                        + "there. Warning: with "
                        + "Unmatched or All, "
                        + "every such text — "
                        + "including sign-in "
                        + "codes — is forwarded "
                        + "to this Control. The "
                        + "gateway phone's owner "
                        + "must also consent on "
                        + "that phone; until they "
                        + "do, status shows "
                        + "gateway consent needed "
                        + "and nothing extra is "
                        + "forwarded."),
                Ui.wrap(0, 6, 0, 0, a));
        addView(Ui.body(a,
                "The gateway auto-detects "
                        + "the current SMS app "
                        + "on its phone, and the "
                        + "owner still sends and "
                        + "receives normally "
                        + "there. Coexist mode "
                        + "(gateway is not the "
                        + "default SMS app): the "
                        + "owner's app is "
                        + "untouched and notifies "
                        + "their own texts; "
                        + "forwarded copies come "
                        + "to Control, but the "
                        + "rows remain in the "
                        + "owner's app — only the "
                        + "default SMS app can "
                        + "delete them. Invisible "
                        + "mode (gateway is the "
                        + "default SMS app): "
                        + "forwarded texts are "
                        + "hidden there, and the "
                        + "owner's own texts are "
                        + "handled and notified "
                        + "in the gateway app."),
                Ui.wrap(0, 6, 0, 0, a));

        addView(Ui.body(a,
                "Safeguards: gateway owners "
                        + "consent on their own "
                        + "phone and set their "
                        + "own rate/abuse limits; "
                        + "their own SMS app and "
                        + "texts are preserved "
                        + "(coexist/invisible "
                        + "above). This Control "
                        + "caps its own gateway "
                        + "sends at "
                        + SmsGateway386
                                .RATE_PER_HOUR
                        + "/hour and "
                        + SmsGateway386
                                .RATE_PER_DAY
                        + "/day, validates the "
                        + "recipient number, "
                        + "expires jobs in 24h, "
                        + "and honors STOP: a "
                        + "number that texts STOP "
                        + "is blocked from future "
                        + "gateway texts until "
                        + "START."),
                Ui.wrap(0, 6, 0, 0, a));

        if (!SmsGateway386.moduleOn(a)) {
            addView(Ui.body(a,
                    "The SMS gateway module "
                            + "is off: no gateway "
                            + "pool sending or "
                            + "polling, texts use "
                            + "the prior roads. "
                            + "Turn it on in "
                            + "Modules."),
                    Ui.wrap(0, 8, 0, 0, a));
            return;
        }

        if (SmsGateway386.paired(a)) {
            String code = SmsGateway386
                    .pairingCode(a);
            addView(Ui.body(a,
                    "Legacy paired gateway "
                            + "(optional fallback "
                            + "only). Pairing code "
                            + "— enter this on "
                            + "that gateway "
                            + "phone:"),
                    Ui.wrap(0, 10, 0, 0, a));
            TextView codeView = Ui.body(a, code);
            codeView.setTextIsSelectable(true);
            addView(codeView,
                    Ui.wrap(0, 4, 0, 0, a));
            addView(Ui.body(a,
                    "Keep this code private: "
                            + "it contains the "
                            + "channel key. Anyone "
                            + "with it can read and "
                            + "send your gateway "
                            + "texts."),
                    Ui.wrap(0, 4, 0, 0, a));
            LinearLayout row =
                    new LinearLayout(a);
            row.setOrientation(HORIZONTAL);
            Button copy = Ui.button(a,
                    "Copy pairing code", false);
            copy.setOnClickListener(v -> {
                ClipboardManager cm =
                        (ClipboardManager) a
                                .getSystemService(
                                        Context
                                                .CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData
                            .newPlainText(
                                    "SMS gateway "
                                            + "pairing",
                                    code));
                    Toast.makeText(a,
                            "Pairing code "
                                    + "copied.",
                            Toast.LENGTH_SHORT)
                            .show();
                }
            });
            row.addView(copy);
            Button refresh = Ui.button(a,
                    "Refresh status", false);
            refresh.setOnClickListener(v -> {
                SmsGateway386.pollQuiet(a);
                postDelayed(this::rebuild,
                        1500);
            });
            row.addView(refresh);
            addView(row, Ui.wrap(0, 8, 0, 0, a));
            Button unpair = Ui.button(a,
                    "Unpair gateway", false);
            unpair.setOnClickListener(v -> {
                SmsGateway386.unpair(a);
                Toast.makeText(a,
                        "Gateway unpaired. "
                                + "Thread history "
                                + "kept.",
                        Toast.LENGTH_LONG).show();
                rebuild();
            });
            addView(unpair,
                    Ui.wrap(0, 8, 0, 0, a));
        }

        addView(Ui.body(a,
                SmsGateway386.paired(a)
                        ? "Pair a different "
                                + "legacy gateway "
                                + "(replaces the "
                                + "current pairing; "
                                + "pool stays "
                                + "primary):"
                        : "Optional legacy "
                                + "pairing (not "
                                + "required — pool "
                                + "is primary). "
                                + "Enter a gateway "
                                + "phone's 5-digit "
                                + "code to pair it "
                                + "as fallback:"),
                Ui.wrap(0, 12, 0, 0, a));
        LinearLayout row2 = new LinearLayout(a);
        row2.setOrientation(HORIZONTAL);
        EditText input = new EditText(a);
        input.setHint("5-digit gateway code");
        input.setInputType(InputType
                .TYPE_CLASS_NUMBER);
        input.setTextColor(Ui.TEXT);
        input.setHintTextColor(Ui.DIM);
        input.setTextSize(16f);
        input.setSingleLine(true);
        input.setBackgroundColor(Ui.SURFACE);
        input.setPadding(Ui.dp(a, 12f),
                Ui.dp(a, 8f), Ui.dp(a, 12f),
                Ui.dp(a, 8f));
        row2.addView(input,
                new LayoutParams(0,
                        LayoutParams.WRAP_CONTENT,
                        1f));
        Button pair = Ui.button(a, "Pair",
                true);
        pair.setOnClickListener(v -> {
            Toast.makeText(a, "Pairing…",
                    Toast.LENGTH_SHORT).show();
            SmsGateway386.pair(a,
                    input.getText().toString(),
                    result -> {
                        Toast.makeText(a, result,
                                Toast.LENGTH_LONG)
                                .show();
                        rebuild();
                    });
        });
        row2.addView(pair);
        addView(row2, Ui.wrap(0, 6, 0, 0, a));
        StartupGuard.breadcrumb(a,
                SmsGateway386.MARKER
                        + " panel paired="
                        + SmsGateway386.paired(a));
    }
}
