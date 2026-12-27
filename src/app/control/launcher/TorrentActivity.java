/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;
import org.apache.commons.io.FileUtils;

public class TorrentActivity extends ThemedActivity {
    private TorrentEngine engine;
    private LinearLayout list;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.engine = TorrentEngine.get(this);
        handleIntent(getIntent());
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.BG);
        linearLayoutColumn.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 16.0f), Ui.dp(this, 16.0f), Ui.dp(this, 16.0f));
        linearLayoutColumn.addView(Ui.text(this, "Torrents", 24.0f, Ui.TEXT));
        linearLayoutColumn.addView(Ui.body(this, "Paste a magnet link, or open one from the browser or another app. Downloads run in the background and resume where they left off."));
        final EditText editText = new EditText(this);
        editText.setHint("magnet:?xt=urn:btih:…");
        editText.setTextColor(Ui.TEXT);
        editText.setHintTextColor(Ui.DIM);
        editText.setSingleLine(false);
        editText.setMinLines(2);
        linearLayoutColumn.addView(editText, Ui.wrap(0, 12, 0, 8, this));
        LinearLayout linearLayoutRow = Ui.row(this);
        Button button = Ui.button(this, "Paste", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TorrentActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TorrentActivity.this.lambda$onCreate$0(editText, view);
            }
        });
        Button button2 = Ui.button(this, "Add torrent", true);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TorrentActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TorrentActivity.this.lambda$onCreate$1(editText, view);
            }
        });
        Button button3 = Ui.button(this, "Open .torrent", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TorrentActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                TorrentActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutRow.addView(button);
        linearLayoutRow.addView(button2);
        linearLayoutRow.addView(button3);
        linearLayoutColumn.addView(linearLayoutRow, Ui.wrap(0, 0, 0, 12, this));
        ScrollView scrollView = new ScrollView(this);
        this.list = Ui.column(this);
        scrollView.addView(this.list);
        linearLayoutColumn.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        setContentView(linearLayoutColumn);
        this.engine.setListener(new TorrentEngine.Listener() { // from class: app.control.launcher.TorrentActivity$$ExternalSyntheticLambda3
            @Override // app.control.launcher.TorrentEngine.Listener
            public final void onChanged() {
                TorrentActivity.this.lambda$onCreate$3();
            }
        });
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(EditText editText, View view) {
        ClipData primaryClip;
        CharSequence charSequenceCoerceToText;
        ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
        if (clipboardManager == null || !clipboardManager.hasPrimaryClip() || (primaryClip = clipboardManager.getPrimaryClip()) == null || primaryClip.getItemCount() <= 0 || (charSequenceCoerceToText = primaryClip.getItemAt(0).coerceToText(this)) == null) {
            return;
        }
        editText.setText(charSequenceCoerceToText);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(EditText editText, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        TorrentEngine.Torrent torrentAddMagnet = this.engine.addMagnet(strTrim);
        if (torrentAddMagnet == null) {
            Toast.makeText(this, "That doesn't look like a magnet link.", 1).show();
        } else {
            editText.setText("");
            Toast.makeText(this, "Added: " + torrentAddMagnet.name, 0).show();
        }
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
        intent.setType("*/*");
        intent.addCategory("android.intent.category.OPENABLE");
        startActivityForResult(intent, 77);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3() {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.TorrentActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                TorrentActivity.this.render();
            }
        });
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
        render();
    }

    private void handleIntent(Intent intent) {
        if (intent == null) {
            return;
        }
        try {
            Uri data = intent.getData();
            if (data != null && "magnet".equals(data.getScheme())) {
                this.engine.addMagnet(data.toString());
                return;
            }
            String stringExtra = intent.getStringExtra("android.intent.extra.TEXT");
            if (stringExtra != null && stringExtra.contains("magnet:?")) {
                this.engine.addMagnet(stringExtra.substring(stringExtra.indexOf("magnet:?")).trim());
            }
            if (data != null) {
                if ("content".equals(data.getScheme()) || "file".equals(data.getScheme())) {
                    InputStream inputStreamOpenInputStream = getContentResolver().openInputStream(data);
                    if (inputStreamOpenInputStream != null) {
                        try {
                            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                            byte[] bArr = new byte[8192];
                            while (true) {
                                int i = inputStreamOpenInputStream.read(bArr);
                                if (i <= 0) {
                                    break;
                                } else {
                                    byteArrayOutputStream.write(bArr, 0, i);
                                }
                            }
                            this.engine.addTorrentFile(byteArrayOutputStream.toByteArray());
                        } catch (Throwable th) {
                            if (inputStreamOpenInputStream != null) {
                                try {
                                    inputStreamOpenInputStream.close();
                                } catch (Throwable th2) {
                                    th.addSuppressed(th2);
                                }
                            }
                            throw th;
                        }
                    }
                    if (inputStreamOpenInputStream != null) {
                        inputStreamOpenInputStream.close();
                    }
                }
            }
        } catch (Throwable th3) {
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i == 77 && i2 == -1 && intent != null && intent.getData() != null) {
            handleIntent(new Intent().setData(intent.getData()));
            render();
        }
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.engine.setListener(null);
        super.onDestroy();
    }

    private String fmtBytes(long j) {
        if (j < 0) {
            return "—";
        }
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        if (j < FileUtils.ONE_MB) {
            return String.format(Locale.US, "%.1f KB", Double.valueOf(j / 1024.0d));
        }
        return j < 1073741824 ? String.format(Locale.US, "%.1f MB", Double.valueOf(j / 1048576.0d)) : String.format(Locale.US, "%.2f GB", Double.valueOf(j / 1.073741824E9d));
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:30:0x00a8  */
    public void render() {
        String str;
        if (this.list == null) {
            return;
        }
        this.list.removeAllViews();
        if (this.engine.torrents.isEmpty()) {
            this.list.addView(Ui.body(this, "No torrents yet. Add a magnet link above."));
            return;
        }
        for (final TorrentEngine.Torrent torrent : this.engine.torrents) {
            LinearLayout linearLayoutColumn = Ui.column(this);
            linearLayoutColumn.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 14.0f, Ui.LINE));
            linearLayoutColumn.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 10.0f));
            linearLayoutColumn.addView(Ui.text(this, torrent.name, 16.0f, Ui.TEXT));
            switch (torrent.state) {
                case "metadata":
                    str = "Finding peers and fetching torrent info…";
                    break;
                case "downloading":
                    str = "Downloading";
                    break;
                case "seeding":
                    str = "Complete — seeding";
                    break;
                case "paused":
                    str = "Paused";
                    break;
                case "error":
                    str = "Error: " + torrent.error;
                    break;
                default:
                    str = "Queued";
                    break;
            }
            linearLayoutColumn.addView(Ui.body(this, str + " · " + fmtBytes(torrent.downloaded) + " of " + fmtBytes(torrent.totalSize) + " · " + torrent.peerCount + " peers" + (torrent.speedBps > 0 ? " · " + fmtBytes(torrent.speedBps) + "/s" : "") + (torrent.uploaded > 0 ? " · ↑ " + fmtBytes(torrent.uploaded) : "")));
            ProgressBar progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            progressBar.setMax(1000);
            progressBar.setProgress((int) (torrent.progress() * 1000.0d));
            linearLayoutColumn.addView(progressBar, Ui.wrap(0, 6, 0, 6, this));
            LinearLayout linearLayoutRow = Ui.row(this);
            Button button = Ui.button(this, torrent.running ? "Pause" : "Resume", false);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TorrentActivity$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TorrentActivity.this.lambda$render$4(torrent, view);
                }
            });
            Button button2 = Ui.button(this, "Remove", false);
            button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TorrentActivity$$ExternalSyntheticLambda5
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TorrentActivity.this.lambda$render$5(torrent, view);
                }
            });
            Button button3 = Ui.button(this, "Remove + files", false);
            button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.TorrentActivity$$ExternalSyntheticLambda6
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    TorrentActivity.this.lambda$render$6(torrent, view);
                }
            });
            linearLayoutRow.addView(button);
            linearLayoutRow.addView(button2);
            linearLayoutRow.addView(button3);
            linearLayoutColumn.addView(linearLayoutRow);
            this.list.addView(linearLayoutColumn, Ui.wrap(0, 0, 0, 10, this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$render$4(TorrentEngine.Torrent torrent, View view) {
        if (torrent.running) {
            this.engine.pause(torrent);
        } else {
            this.engine.start(torrent);
        }
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$render$5(TorrentEngine.Torrent torrent, View view) {
        this.engine.remove(torrent, false);
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$render$6(TorrentEngine.Torrent torrent, View view) {
        this.engine.remove(torrent, true);
        render();
    }
}
