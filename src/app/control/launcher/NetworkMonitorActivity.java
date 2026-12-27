/* M1 provenance: exact-patch-java. Verbatim from patches/src/NetworkMonitorActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

/**
 * Decompiler network monitor (new in 3.148): inbound/outbound
 * requests through a Control-run local proxy, with modification.
 *
 * Point the phone's Wi-Fi proxy (or the debuggable app's proxy
 * settings) at 127.0.0.1:8899 while this runs. Plain HTTP is
 * captured in full and can be modified by rules or edited and
 * resent. HTTPS is a byte-counting tunnel unless MITM is on, in
 * which case TLS is terminated with Control's monitoring CA —
 * which only the debuggable copy trusts by default; release
 * apps (API 24+) and certificate-pinning apps refuse, and the
 * exchange says so plainly. Raw packet editing without root is
 * not offered because no such road exists.
 */
public class NetworkMonitorActivity extends Activity {

    public static final String EXTRA_PKG = "control.resedit_pkg";
    public static final String EXTRA_LABEL = "control.resedit_label";
    public static final int PROXY_PORT = 8899;

    private static HttpInterceptProxy proxy;

    private String pkg;
    private String label;
    private TextView status;
    private LinearLayout listBox;
    private EditText rulesInput;
    private CheckBox mitmBox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pkg = getIntent() == null ? null
                : getIntent().getStringExtra(EXTRA_PKG);
        label = getIntent() == null ? null
                : getIntent().getStringExtra(EXTRA_LABEL);
        if (label == null || label.isEmpty()) label = pkg;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(16, 22, 19));
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        root.addView(text("Network monitor · " + label, 20, true));
        status = text("Proxy stopped. Start it, then point Wi-Fi "
                + "proxy at 127.0.0.1:" + PROXY_PORT + ". HTTP is "
                + "captured and modifiable; HTTPS tunnels unless "
                + "MITM is on (debuggable copy + monitoring CA; "
                + "pinning and release apps refuse).", 13, false);
        root.addView(status);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button toggle = button("Start proxy");
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                toggleProxy((Button) v);
            }
        });
        row.addView(toggle);
        mitmBox = new CheckBox(this);
        mitmBox.setText("MITM HTTPS (monitoring CA)");
        mitmBox.setTextColor(Color.rgb(232, 240, 234));
        row.addView(mitmBox);
        root.addView(row);

        rulesInput = new EditText(this);
        rulesInput.setHint("Rules, one per line:\n"
                + "old-text => new-text\n"
                + "drop: example.com/ads");
        rulesInput.setTextColor(Color.rgb(232, 240, 234));
        rulesInput.setHintTextColor(Color.rgb(147, 163, 153));
        rulesInput.setMinLines(3);
        root.addView(rulesInput);
        Button applyRules = button("Apply rules");
        applyRules.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                applyRules();
            }
        });
        root.addView(applyRules);

        ScrollView scroll = new ScrollView(this);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listBox);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        renderExchanges();
    }

    private void toggleProxy(Button toggle) {
        if (proxy != null && proxy.isRunning()) {
            proxy.stop();
            toggle.setText("Start proxy");
            status.setText("Proxy stopped.");
            return;
        }
        MitmCertificates mitm = MitmCertificates.load(getFilesDir());
        if (mitmBox.isChecked() && mitm == null) {
            toast("Monitoring CA not generated yet — use Add CA "
                    + "automatically in the decompiler Network "
                    + "section first. Starting tunnel-only.");
        }
        proxy = new HttpInterceptProxy(PROXY_PORT, mitm);
        proxy.setMitmEnabled(mitmBox.isChecked());
        proxy.setListener(new HttpInterceptProxy.Listener() {
            @Override public void onExchange(
                    HttpInterceptProxy.Exchange exchange) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        renderExchanges();
                    }
                });
            }
        });
        applyRules();
        try {
            proxy.start();
            toggle.setText("Stop proxy");
            status.setText("Proxy on 127.0.0.1:" + PROXY_PORT
                    + (proxy.isMitmEnabled()
                            ? " · MITM HTTPS on (debuggable copy only)"
                            : " · HTTPS tunnels, payload encrypted")
                    + ". Requests appear below; tap one to view, "
                    + "edit and resend.");
        } catch (Exception e) {
            status.setText("Proxy failed to start: " + e.getMessage());
        }
    }

    private void applyRules() {
        List<HttpInterceptProxy.Rule> rules =
                HttpInterceptProxy.parseRules(
                        rulesInput.getText().toString());
        if (proxy != null) proxy.setRules(rules);
        toast(rules.size() + " rule(s) active");
    }

    private void renderExchanges() {
        if (listBox == null) return;
        listBox.removeAllViews();
        if (proxy == null || proxy.exchanges().isEmpty()) {
            listBox.addView(text("No requests captured yet.", 12, false));
            return;
        }
        List<HttpInterceptProxy.Exchange> exchanges = proxy.exchanges();
        for (int i = exchanges.size() - 1; i >= 0; i--) {
            final HttpInterceptProxy.Exchange exchange = exchanges.get(i);
            TextView row = text(exchange.title() + "\n  out "
                    + exchange.bytesOut + " B · in "
                    + exchange.bytesIn + " B", 12, false);
            row.setTypeface(Typeface.MONOSPACE);
            row.setPadding(0, dp(6), 0, dp(6));
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showExchange(exchange);
                }
            });
            listBox.addView(row);
        }
    }

    private void showExchange(
            final HttpInterceptProxy.Exchange exchange) {
        final EditText editor = new EditText(this);
        editor.setText(exchange.requestHead + "\n\n"
                + exchange.requestBody);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setTextSize(12);
        new AlertDialog.Builder(this)
                .setTitle(exchange.title())
                .setMessage(exchange.detail())
                .setView(editor)
                .setPositiveButton("Edit + resend",
                        new DialogInterface.OnClickListener() {
                            @Override public void onClick(
                                    DialogInterface dialog, int which) {
                                resend(exchange,
                                        editor.getText().toString());
                            }
                        })
                .setNegativeButton("Close", null)
                .show();
    }

    private void resend(final HttpInterceptProxy.Exchange exchange,
                        final String rawRequest) {
        status.setText("Resending to " + exchange.host + "…");
        new Thread(new Runnable() {
            @Override public void run() {
                String result;
                try {
                    String request = rawRequest.replace("\n", "\r\n");
                    if (!request.endsWith("\r\n\r\n")) {
                        request += "\r\n\r\n";
                    }
                    result = HttpInterceptProxy.resend(exchange.host,
                            exchange.tls ? 443 : 80, exchange.tls,
                            request);
                } catch (Exception e) {
                    result = "Resend failed: " + e.getMessage();
                }
                final String text = result;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        status.setText("Network monitor · " + label);
                        new AlertDialog.Builder(
                                NetworkMonitorActivity.this)
                                .setTitle("Resend response")
                                .setMessage(text)
                                .setPositiveButton("Close", null)
                                .show();
                    }
                });
            }
        }, "control-network-resend").start();
    }

    private TextView text(String value, int sizeSp, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(Color.rgb(232, 240, 234));
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(0, dp(4), 0, dp(4));
        return view;
    }

    private Button button(String labelText) {
        Button button = new Button(this);
        button.setText(labelText);
        return button;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
