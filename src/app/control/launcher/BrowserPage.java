/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Environment;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebBackForwardList;
import android.webkit.WebChromeClient;
import android.webkit.WebHistoryItem;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

public class BrowserPage extends LinearLayout implements PagerLayout.PagerPage, BrowserSearchPanel.Host {
    private static final String READER_CSS = "html{background:#101613}body{margin:0;padding:28px 20px 48px;background:#101613;color:#E8EDE9;font-family:sans-serif;font-size:18px;line-height:1.65}article{max-width:680px;margin:0 auto}h1{font-size:30px;line-height:1.25;font-weight:600;margin:0 0 10px}h2{font-size:24px;line-height:1.3;margin:30px 0 10px}h3{font-size:20px;margin:26px 0 8px}p{margin:0 0 18px}.meta{color:#93A399;font-size:14px;margin-bottom:26px}a{color:#4ADE80}img,figure img{max-width:100%;height:auto;border-radius:6px}figure{margin:22px 0}figcaption{color:#93A399;font-size:14px;margin-top:6px}blockquote{border-left:3px solid #4ADE80;margin:22px 0;padding:4px 0 4px 16px;color:#C4CFC6}pre,code{font-size:14px}pre{overflow-x:auto;background:#171E1A;padding:12px;border-radius:6px}ul,ol{margin:0 0 18px;padding-left:24px}li{margin-bottom:8px}table{border-collapse:collapse}td,th{border:1px solid #2A332D;padding:6px 10px}";
    private final Activity act;
    private LinearLayout browserDownloadList;
    private LinearLayout chromeBar;
    private String currentUrl;
    private boolean destroyed;
    private ProgressBar progress;
    private Button readButton;
    private String readabilityJs;
    private boolean readerMode;
    private boolean readerScriptsInjected;
    private String readerableJs;
    private boolean searchMode;
    private BrowserSearchPanel searchPanel;
    private boolean suppressUrlWatcher;
    private EditText torrentBox;
    private LinearLayout torrentList;
    private LinearLayout torrentPanel;
    private EditText urlBar;
    private WebView web;

    private static int translucent(int i, int i2) {
        return Color.argb(i2, Color.red(i), Color.green(i), Color.blue(i));
    }

    private TextView scrim(TextView textView) {
        int iDp = Ui.dp(this.act, 10.0f);
        int iDp2 = Ui.dp(this.act, 6.0f);
        textView.setBackground(Ui.rounded(this.act, translucent(Ui.BG, 166), 12.0f));
        textView.setPadding(iDp, Math.max(iDp2, textView.getPaddingTop()), iDp, Math.max(iDp2, textView.getPaddingBottom()));
        return textView;
    }

    public boolean isSceneVisible() {
        return this.searchMode || (this.torrentPanel != null && this.torrentPanel.getVisibility() == 0);
    }

    private void notifySceneVisibility() {
        if (this.act instanceof MainActivity) {
            ((MainActivity) this.act).refreshSceneVisibility();
        }
    }

    public BrowserPage(Activity activity) {
        super(activity);
        this.searchMode = true;
        this.currentUrl = "";
        this.act = activity;
        setOrientation(1);
        setBackgroundColor(0);
        LinearLayout linearLayout = new LinearLayout(this.act);
        this.chromeBar = linearLayout;
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackgroundColor(0);
        linearLayout.setPadding(Ui.dp(this.act, 8.0f), Ui.dp(this.act, 8.0f), Ui.dp(this.act, 8.0f), Ui.dp(this.act, 8.0f));
        addView(linearLayout);
        linearLayout.addView(navButton("‹", new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BrowserPage.this.lambda$new$0(view);
            }
        }));
        linearLayout.addView(navButton("›", new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BrowserPage.this.lambda$new$1(view);
            }
        }));
        linearLayout.addView(navButton("↻", new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BrowserPage.this.lambda$new$2(view);
            }
        }));
        linearLayout.addView(navButton("⌂", new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BrowserPage.this.lambda$new$3(view);
            }
        }));
        this.urlBar = new EditText(this.act);
        this.urlBar.setSingleLine(true);
        this.urlBar.setTextSize(16.0f);
        this.urlBar.setTypeface(Typeface.MONOSPACE);
        this.urlBar.setTextColor(Ui.TEXT);
        this.urlBar.setHintTextColor(Ui.DIM);
        this.urlBar.setHint("Search apps, contacts, messages, files, web");
        this.urlBar.setBackground(Ui.roundedStroke(this.act, translucent(Ui.SURFACE, NfcShare.INS_GET_BUNDLE_HEADER), 999.0f, Ui.LINE));
        this.urlBar.setPadding(Ui.dp(this.act, 16.0f), Ui.dp(this.act, 12.0f), Ui.dp(this.act, 16.0f), Ui.dp(this.act, 12.0f));
        this.urlBar.setImeOptions(2);
        this.urlBar.setInputType(16);
        this.urlBar.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.BrowserPage.1
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                if (BrowserPage.this.suppressUrlWatcher || BrowserPage.this.searchPanel == null) {
                    return;
                }
                if (!BrowserPage.this.searchMode) {
                    BrowserPage.this.showSearchPage(false, false);
                }
                String string = charSequence == null ? "" : charSequence.toString();
                BrowserPage.this.searchPanel.setQuery(string);
                if (!string.trim().isEmpty() && (BrowserPage.this.act instanceof MainActivity)) {
                    ((MainActivity) BrowserPage.this.act).openRingSearch(string);
                }
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }
        });
        this.urlBar.setOnFocusChangeListener(new View.OnFocusChangeListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda10
            @Override // android.view.View.OnFocusChangeListener
            public final void onFocusChange(View view, boolean z) {
                BrowserPage.this.lambda$new$4(view, z);
            }
        });
        this.urlBar.setOnEditorActionListener(new TextView.OnEditorActionListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda11
            @Override // android.widget.TextView.OnEditorActionListener
            public final boolean onEditorAction(TextView textView, int i, KeyEvent keyEvent) {
                return BrowserPage.this.lambda$new$5(textView, i, keyEvent);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(0, 0, Ui.dp(this.act, 6.0f), 0);
        linearLayout.addView(this.urlBar, layoutParams);
        this.readButton = navButton("Read", 52, 13.0f, new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BrowserPage.this.lambda$new$6(view);
            }
        });
        this.readButton.setVisibility(8);
        linearLayout.addView(this.readButton);
        linearLayout.addView(navButton("↓", new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda13
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BrowserPage.this.lambda$new$7(view);
            }
        }));
        Button buttonNavButton = navButton("⋮", new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BrowserPage.this.showMenu(view);
            }
        });
        ((LinearLayout.LayoutParams) buttonNavButton.getLayoutParams()).setMargins(0, 0, 0, 0);
        linearLayout.addView(buttonNavButton);
        this.progress = new ProgressBar(this.act, null, android.R.attr.progressBarStyleHorizontal);
        this.progress.setMax(100);
        addView(this.progress, new LinearLayout.LayoutParams(-1, Ui.dp(this.act, 3.0f)));
        FrameLayout frameLayout = new FrameLayout(this.act);
        addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.web = new WebView(this.act);
        this.web.setVisibility(8);
        frameLayout.addView(this.web, new FrameLayout.LayoutParams(-1, -1));
        this.torrentPanel = buildTorrentPanel();
        this.torrentPanel.setVisibility(8);
        frameLayout.addView(this.torrentPanel, new FrameLayout.LayoutParams(-1, -1));
        this.searchPanel = new BrowserSearchPanel(this.act, this);
        frameLayout.addView(this.searchPanel, new FrameLayout.LayoutParams(-1, -1));
        setupWebView();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(View view) {
        onBackPressed();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1(View view) {
        if (this.searchMode || !this.web.canGoForward()) {
            return;
        }
        this.web.goForward();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$2(View view) {
        if (this.searchMode) {
            this.searchPanel.refresh();
            return;
        }
        if (this.readerMode) {
            exitReader();
        }
        this.web.reload();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$3(View view) {
        showSearchPage(true, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$4(View view, boolean z) {
        if (!z || this.searchMode) {
            return;
        }
        this.urlBar.selectAll();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$new$5(TextView textView, int i, KeyEvent keyEvent) {
        if (i == 2 || (keyEvent != null && keyEvent.getKeyCode() == 66)) {
            navigate(this.urlBar.getText().toString());
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$6(View view) {
        toggleReader();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$7(View view) {
        toggleTorrentPanel();
    }

    public void setSearchChromeVisible(boolean z) {
        if (this.chromeBar != null) {
            this.chromeBar.setVisibility(z ? 0 : 8);
        }
    }

    private Button navButton(String str, View.OnClickListener onClickListener) {
        return navButton(str, 40, 17.0f, onClickListener);
    }

    private Button navButton(String str, int i, float f, View.OnClickListener onClickListener) {
        Button button = new Button(this.act);
        button.setText(str);
        button.setTextSize(f);
        button.setTextColor(Ui.TEXT);
        button.setBackground(Ui.roundedStroke(this.act, translucent(Ui.SURFACE2, 204), 9.0f, Ui.LINE));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(0, 0, 0, 0);
        button.setIncludeFontPadding(false);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(this.act, i), Ui.dp(this.act, 40.0f));
        layoutParams.setMargins(0, 0, Ui.dp(this.act, 6.0f), 0);
        button.setLayoutParams(layoutParams);
        button.setOnClickListener(onClickListener);
        return button;
    }

    private void setupWebView() {
        WebSettings settings = this.web.getSettings();
        settings.setJavaScriptEnabled(Prefs.jsOn(this.act));
        settings.setDomStorageEnabled(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setSafeBrowsingEnabled(true);
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(this.web, false);
        this.web.setDownloadListener(new DownloadListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda19
            @Override // android.webkit.DownloadListener
            public final void onDownloadStart(String str, String str2, String str3, String str4, long j) {
                BrowserPage.this.lambda$setupWebView$8(str, str2, str3, str4, j);
            }
        });
        this.web.addJavascriptInterface(new ReaderBridge(), "ReaderBridge");
        this.web.setWebChromeClient(new WebChromeClient() { // from class: app.control.launcher.BrowserPage.2
            @Override // android.webkit.WebChromeClient
            public void onProgressChanged(WebView webView, int i) {
                BrowserPage.this.progress.setProgress(i);
                BrowserPage.this.progress.setVisibility(i >= 100 ? 8 : 0);
            }
        });
        this.web.setWebViewClient(new WebViewClient() { // from class: app.control.launcher.BrowserPage.3
            @Override // android.webkit.WebViewClient
            public WebResourceResponse shouldInterceptRequest(WebView webView, WebResourceRequest webResourceRequest) {
                Uri url = webResourceRequest.getUrl();
                String scheme = url.getScheme();
                if (("http".equals(scheme) || "https".equals(scheme)) && Blocklist.isBlocked(BrowserPage.this.act, url.getHost())) {
                    return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
                }
                return super.shouldInterceptRequest(webView, webResourceRequest);
            }

            @Override // android.webkit.WebViewClient
            public boolean shouldOverrideUrlLoading(WebView webView, WebResourceRequest webResourceRequest) {
                String scheme = webResourceRequest.getUrl().getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) {
                    if (BrowserPage.this.readerMode) {
                        BrowserPage.this.exitReader();
                        return false;
                    }
                    return false;
                }
                if ("magnet".equals(scheme)) {
                    BrowserPage.this.addMagnet(webResourceRequest.getUrl().toString());
                    return true;
                }
                try {
                    BrowserPage.this.act.startActivity(new Intent("android.intent.action.VIEW", webResourceRequest.getUrl()));
                } catch (Exception e) {
                }
                return true;
            }

            @Override // android.webkit.WebViewClient
            public void onPageStarted(WebView webView, String str, Bitmap bitmap) {
                BrowserPage.this.currentUrl = str;
                BrowserPage.this.readerScriptsInjected = false;
                if (!BrowserPage.this.readerMode) {
                    BrowserPage.this.suppressUrlWatcher = true;
                    BrowserPage.this.urlBar.setText(BrowserPage.this.displayUrl(str));
                    BrowserPage.this.suppressUrlWatcher = false;
                    BrowserPage.this.readButton.setVisibility(8);
                }
            }

            @Override // android.webkit.WebViewClient
            public void onPageFinished(WebView webView, String str) {
                if (!BrowserPage.this.readerMode) {
                    BrowserPage.this.detectReaderable();
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setupWebView$8(String str, String str2, String str3, String str4, long j) {
        startBrowserDownload(str, str3, str4);
    }

    private LinearLayout buildTorrentPanel() {
        LinearLayout linearLayout = new LinearLayout(this.act);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(translucent(Ui.BG, 51));
        linearLayout.setPadding(Ui.dp(this.act, 14.0f), Ui.dp(this.act, 10.0f), Ui.dp(this.act, 14.0f), Ui.dp(this.act, 10.0f));
        linearLayout.addView(scrim(Ui.text(this.act, "Downloads", 20.0f, Ui.TEXT)));
        linearLayout.addView(scrim(Ui.body(this.act, "Files downloaded with the browser and torrent downloads, in one place. Tap a finished file to open it.")));
        linearLayout.addView(scrim(Ui.text(this.act, "Browser downloads", 15.0f, Ui.TEXT)));
        this.browserDownloadList = Ui.column(this.act);
        this.browserDownloadList.setBackgroundColor(0);
        linearLayout.addView(this.browserDownloadList, Ui.wrap(0, 4, 0, 10, this.act));
        linearLayout.addView(scrim(Ui.text(this.act, "Torrents", 15.0f, Ui.TEXT)));
        linearLayout.addView(scrim(Ui.body(this.act, "Paste a magnet link or tap one on a page. Downloads keep running in the background and resume where they left off.")));
        this.torrentBox = new EditText(this.act);
        this.torrentBox.setHint("magnet:?xt=urn:btih:…");
        this.torrentBox.setTextColor(Ui.TEXT);
        this.torrentBox.setHintTextColor(Ui.DIM);
        this.torrentBox.setBackground(Ui.roundedStroke(this.act, translucent(Ui.SURFACE, NfcShare.INS_GET_BUNDLE_HEADER), 12.0f, Ui.LINE));
        this.torrentBox.setPadding(Ui.dp(this.act, 12.0f), Ui.dp(this.act, 10.0f), Ui.dp(this.act, 12.0f), Ui.dp(this.act, 10.0f));
        this.torrentBox.setMinLines(2);
        linearLayout.addView(this.torrentBox, Ui.wrap(0, 10, 0, 8, this.act));
        LinearLayout linearLayoutRow = Ui.row(this.act);
        Button button = Ui.button(this.act, "Add torrent", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BrowserPage.this.lambda$buildTorrentPanel$9(view);
            }
        });
        Button button2 = Ui.button(this.act, "Back to page", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BrowserPage.this.lambda$buildTorrentPanel$10(view);
            }
        });
        linearLayoutRow.addView(button);
        linearLayoutRow.addView(button2);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 0, 0, 10, this.act));
        ScrollView scrollView = new ScrollView(this.act);
        this.torrentList = Ui.column(this.act);
        this.torrentList.setBackgroundColor(0);
        scrollView.addView(this.torrentList);
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTorrentPanel$9(View view) {
        String strTrim = this.torrentBox.getText().toString().trim();
        if (!strTrim.isEmpty()) {
            addMagnet(strTrim);
            this.torrentBox.setText("");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTorrentPanel$10(View view) {
        toggleTorrentPanel();
    }

    private void toggleTorrentPanel() {
        boolean z = this.torrentPanel.getVisibility() != 0;
        this.torrentPanel.setVisibility(z ? 0 : 8);
        this.web.setVisibility((z || this.searchMode) ? 8 : 0);
        this.searchPanel.setVisibility((z || !this.searchMode) ? 8 : 0);
        if (z) {
            TorrentEngine.get(this.act).setListener(new TorrentEngine.Listener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda20
                @Override // app.control.launcher.TorrentEngine.Listener
                public final void onChanged() {
                    BrowserPage.this.lambda$toggleTorrentPanel$11();
                }
            });
            renderDownloads();
        }
        notifySceneVisibility();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$toggleTorrentPanel$11() {
        this.act.runOnUiThread(new Runnable() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda21
            @Override // java.lang.Runnable
            public final void run() {
                BrowserPage.this.renderDownloads();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void addMagnet(String str) {
        if (TorrentEngine.get(this.act).addMagnet(str) == null) {
            Toast.makeText(this.act, "That doesn't look like a magnet link.", 1).show();
            return;
        }
        if (this.torrentPanel.getVisibility() != 0) {
            toggleTorrentPanel();
        }
        renderTorrents();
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

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:30:0x00c5  */
    private void renderTorrents() {
        String str;
        if (this.torrentList == null) {
            return;
        }
        final TorrentEngine torrentEngine = TorrentEngine.get(this.act);
        this.torrentList.removeAllViews();
        if (torrentEngine.torrents.isEmpty()) {
            this.torrentList.addView(scrim(Ui.body(this.act, "No torrents yet. Add a magnet link above.")));
            return;
        }
        for (final TorrentEngine.Torrent torrent : torrentEngine.torrents) {
            LinearLayout linearLayoutColumn = Ui.column(this.act);
            linearLayoutColumn.setBackground(Ui.roundedStroke(this.act, translucent(Ui.SURFACE, 235), 14.0f, Ui.LINE));
            linearLayoutColumn.setPadding(Ui.dp(this.act, 12.0f), Ui.dp(this.act, 10.0f), Ui.dp(this.act, 12.0f), Ui.dp(this.act, 10.0f));
            linearLayoutColumn.addView(Ui.text(this.act, torrent.name, 15.0f, Ui.TEXT));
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
            linearLayoutColumn.addView(Ui.body(this.act, str + " · " + fmtBytes(torrent.downloaded) + " of " + fmtBytes(torrent.totalSize) + " · " + torrent.peerCount + " peers" + (torrent.speedBps > 0 ? " · " + fmtBytes(torrent.speedBps) + "/s" : "") + (torrent.uploaded > 0 ? " · ↑ " + fmtBytes(torrent.uploaded) : "")));
            ProgressBar progressBar = new ProgressBar(this.act, null, android.R.attr.progressBarStyleHorizontal);
            progressBar.setMax(1000);
            progressBar.setProgress((int) (torrent.progress() * 1000.0d));
            linearLayoutColumn.addView(progressBar, Ui.wrap(0, 6, 0, 6, this.act));
            LinearLayout linearLayoutRow = Ui.row(this.act);
            Button button = Ui.button(this.act, torrent.running ? "Pause" : "Resume", false);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    BrowserPage.this.lambda$renderTorrents$12(torrent, torrentEngine, view);
                }
            });
            Button button2 = Ui.button(this.act, "Remove", false);
            button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda1
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    BrowserPage.this.lambda$renderTorrents$13(torrentEngine, torrent, view);
                }
            });
            Button button3 = Ui.button(this.act, "Remove + files", false);
            button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda2
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    BrowserPage.this.lambda$renderTorrents$14(torrentEngine, torrent, view);
                }
            });
            linearLayoutRow.addView(button);
            linearLayoutRow.addView(button2);
            linearLayoutRow.addView(button3);
            linearLayoutColumn.addView(linearLayoutRow);
            if (torrent.complete()) {
                for (final TorrentEngine.FileEntry fileEntry : torrent.files) {
                    Button button4 = Ui.button(this.act, "Open " + fileEntry.path.substring(fileEntry.path.lastIndexOf(47) + 1), false);
                    button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda3
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            BrowserPage.this.lambda$renderTorrents$15(torrentEngine, fileEntry, view);
                        }
                    });
                    linearLayoutColumn.addView(button4, Ui.wrap(0, 6, 0, 0, this.act));
                }
            }
            this.torrentList.addView(linearLayoutColumn, Ui.wrap(0, 0, 0, 10, this.act));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderTorrents$12(TorrentEngine.Torrent torrent, TorrentEngine torrentEngine, View view) {
        if (torrent.running) {
            torrentEngine.pause(torrent);
        } else {
            torrentEngine.start(torrent);
        }
        renderTorrents();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderTorrents$13(TorrentEngine torrentEngine, TorrentEngine.Torrent torrent, View view) {
        torrentEngine.remove(torrent, false);
        renderTorrents();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderTorrents$14(TorrentEngine torrentEngine, TorrentEngine.Torrent torrent, View view) {
        torrentEngine.remove(torrent, true);
        renderTorrents();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderTorrents$15(TorrentEngine torrentEngine, TorrentEngine.FileEntry fileEntry, View view) {
        openDownloadedFile(new File(torrentEngine.downloadRoot(), fileEntry.path));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void renderDownloads() {
        renderBrowserDownloads();
        renderTorrents();
    }

    private File browserDownloadsFile() {
        return new File(this.act.getFilesDir(), "browser-downloads.json");
    }

    private JSONArray loadBrowserDownloads() {
        try {
            File fileBrowserDownloadsFile = browserDownloadsFile();
            return !fileBrowserDownloadsFile.exists() ? new JSONArray() : new JSONArray(new String(Files.readAllBytes(fileBrowserDownloadsFile.toPath()), StandardCharsets.UTF_8));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private void saveBrowserDownloads(JSONArray jSONArray) {
        try {
            FileWriter fileWriter = new FileWriter(browserDownloadsFile());
            try {
                fileWriter.write(jSONArray.toString());
                fileWriter.close();
            } catch (Throwable th) {
                try {
                    fileWriter.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Exception e) {
        }
    }

    private void startBrowserDownload(final String str, String str2, String str3) {
        try {
            String strGuessFileName = URLUtil.guessFileName(str, str2, str3);
            if (!strGuessFileName.toLowerCase(Locale.US).endsWith(".torrent") && !"application/x-bittorrent".equals(str3)) {
                DownloadManager downloadManager = (DownloadManager) this.act.getSystemService("download");
                DownloadManager.Request request = new DownloadManager.Request(Uri.parse(str));
                request.setTitle(strGuessFileName);
                request.setNotificationVisibility(1);
                request.setDestinationInExternalFilesDir(this.act, Environment.DIRECTORY_DOWNLOADS, "Control Downloads/" + strGuessFileName);
                long jEnqueue = downloadManager.enqueue(request);
                JSONArray jSONArrayLoadBrowserDownloads = loadBrowserDownloads();
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("id", jEnqueue);
                jSONObject.put(FinderChrome.SORT_NAME, strGuessFileName);
                jSONObject.put("url", str);
                jSONObject.put("time", System.currentTimeMillis());
                jSONArrayLoadBrowserDownloads.put(jSONObject);
                saveBrowserDownloads(jSONArrayLoadBrowserDownloads);
                Toast.makeText(this.act, "Downloading " + strGuessFileName, 0).show();
                if (this.torrentPanel.getVisibility() == 0) {
                    renderDownloads();
                }
                return;
            }
            new Thread(new Runnable() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda22
                @Override // java.lang.Runnable
                public final void run() {
                    BrowserPage.this.lambda$startBrowserDownload$18(str);
                }
            }).start();
        } catch (Exception e) {
            Toast.makeText(this.act, "Download couldn't start.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startBrowserDownload$18(String str) {
        try {
            HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(str).openConnection();
            httpURLConnection.setConnectTimeout(10000);
            httpURLConnection.setReadTimeout(15000);
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            InputStream inputStream = httpURLConnection.getInputStream();
            try {
                byte[] bArr = new byte[8192];
                while (true) {
                    int i = inputStream.read(bArr);
                    if (i <= 0) {
                        break;
                    } else {
                        byteArrayOutputStream.write(bArr, 0, i);
                    }
                    this.act.runOnUiThread(new Runnable() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda5
                        @Override // java.lang.Runnable
                        public final void run() {
                            BrowserPage.this.lambda$startBrowserDownload$17();
                        }
                    });
                }
                if (inputStream != null) {
                    inputStream.close();
                }
                final TorrentEngine.Torrent torrentAddTorrentFile = TorrentEngine.get(this.act).addTorrentFile(byteArrayOutputStream.toByteArray());
                this.act.runOnUiThread(new Runnable() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        BrowserPage.this.lambda$startBrowserDownload$16(torrentAddTorrentFile);
                    }
                });
            } catch (Throwable th) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            this.act.runOnUiThread(new Runnable() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    BrowserPage.this.lambda$startBrowserDownload$17();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startBrowserDownload$16(TorrentEngine.Torrent torrent) {
        if (torrent != null) {
            Toast.makeText(this.act, "Torrent added: " + torrent.name, 0).show();
            if (this.torrentPanel.getVisibility() != 0) {
                toggleTorrentPanel();
            }
            renderDownloads();
            return;
        }
        Toast.makeText(this.act, "That .torrent file couldn't be read.", 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startBrowserDownload$17() {
        Toast.makeText(this.act, "Torrent download failed.", 1).show();
    }

    private void openDownloadedFile(File file) {
        try {
            Uri uriUriFor = DownloadsProvider.uriFor(this.act, file);
            Intent intent = new Intent("android.intent.action.VIEW");
            intent.setDataAndType(uriUriFor, this.act.getContentResolver().getType(uriUriFor));
            intent.addFlags(1);
            this.act.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this.act, "No app found to open that file.", 1).show();
        }
    }

    private void renderBrowserDownloads() {
        JSONArray jSONArray;
        String str = "download"; // M2 catch-road init
        int i = 0; // M2: loop index copy, assigned per iteration
        String str2;
        String str3;
        long j;
        if (this.browserDownloadList == null) {
            return;
        }
        this.browserDownloadList.removeAllViews();
        JSONArray jSONArrayLoadBrowserDownloads = loadBrowserDownloads();
        if (jSONArrayLoadBrowserDownloads.length() == 0) {
            this.browserDownloadList.addView(scrim(Ui.body(this.act, "No browser downloads yet.")));
            return;
        }
        String str4 = "download";
        final DownloadManager downloadManager = (DownloadManager) this.act.getSystemService("download");
        int i2 = 1;
        int length = jSONArrayLoadBrowserDownloads.length() - 1;
        while (length >= 0) {
            try {
                JSONObject jSONObject = jSONArrayLoadBrowserDownloads.getJSONObject(length);
                long j2 = -1;
                final long jOptLong = jSONObject.optLong("id", -1L);
                String strOptString = jSONObject.optString(FinderChrome.SORT_NAME, str4);
                DownloadManager.Query query = new DownloadManager.Query();
                long[] jArr = new long[i2];
                jArr[0] = jOptLong;
                Cursor cursorQuery = downloadManager.query(query.setFilterById(jArr));
                String str5 = "Queued";
                if (cursorQuery != null && cursorQuery.moveToFirst()) {
                    int i3 = cursorQuery.getInt(cursorQuery.getColumnIndexOrThrow("status"));
                    long j3 = cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("bytes_so_far"));
                    long j4 = cursorQuery.getLong(cursorQuery.getColumnIndexOrThrow("total_size"));
                    String string = cursorQuery.getString(cursorQuery.getColumnIndexOrThrow("local_uri"));
                    String path = string != null ? Uri.parse(string).getPath() : null;
                    if (i3 == 8) {
                        str5 = "Done";
                    } else if (i3 == 16) {
                        str5 = "Failed";
                    } else if (i3 == 2) {
                        str5 = "Downloading";
                    } else if (i3 == 4) {
                        str5 = "Paused";
                    }
                    str3 = path;
                    str2 = str5;
                    j = j3;
                    j2 = j4;
                } else {
                    str2 = "Queued";
                    str3 = null;
                    j = 0;
                }
                if (cursorQuery != null) {
                    cursorQuery.close();
                }
                LinearLayout linearLayoutColumn = Ui.column(this.act);
                jSONArray = jSONArrayLoadBrowserDownloads;
                try {
                    str = str4;
                    try {
                        i = length;
                        try {
                            linearLayoutColumn.setBackground(Ui.roundedStroke(this.act, translucent(Ui.SURFACE, 235), 14.0f, Ui.LINE));
                            linearLayoutColumn.setPadding(Ui.dp(this.act, 12.0f), Ui.dp(this.act, 10.0f), Ui.dp(this.act, 12.0f), Ui.dp(this.act, 10.0f));
                            linearLayoutColumn.addView(Ui.text(this.act, strOptString, 15.0f, Ui.TEXT));
                            linearLayoutColumn.addView(Ui.body(this.act, str2 + " · " + fmtBytes(j) + " of " + fmtBytes(j2)));
                            if (j2 > 0) {
                                ProgressBar progressBar = new ProgressBar(this.act, null, android.R.attr.progressBarStyleHorizontal);
                                progressBar.setMax(1000);
                                progressBar.setProgress((int) (Math.min(1.0d, j / j2) * 1000.0d));
                                linearLayoutColumn.addView(progressBar, Ui.wrap(0, 6, 0, 6, this.act));
                            }
                            LinearLayout linearLayoutRow = Ui.row(this.act);
                            if ("Done".equals(str2) && str3 != null) {
                                final File file = new File(str3);
                                Button button = Ui.button(this.act, "Open", false);
                                button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda17
                                    @Override // android.view.View.OnClickListener
                                    public final void onClick(View view) {
                                        BrowserPage.this.lambda$renderBrowserDownloads$19(file, view);
                                    }
                                });
                                linearLayoutRow.addView(button);
                            }
                            final int iIndex = i;
                            Button button2 = Ui.button(this.act, "Remove", false);
                            button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda18
                                @Override // android.view.View.OnClickListener
                                public final void onClick(View view) {
                                    BrowserPage.this.lambda$renderBrowserDownloads$20(downloadManager, jOptLong, iIndex, view);
                                }
                            });
                            linearLayoutRow.addView(button2);
                            linearLayoutColumn.addView(linearLayoutRow);
                            this.browserDownloadList.addView(linearLayoutColumn, Ui.wrap(0, 0, 0, 10, this.act));
                        } catch (Exception e) {
                        }
                    } catch (Exception e2) {
                        i = length;
                    }
                } catch (Exception e3) {
                    str = str4;
                    i = length;
                    length = i - 1;
                    jSONArrayLoadBrowserDownloads = jSONArray;
                    str4 = str;
                    i2 = 1;
                }
            } catch (Exception e4) {
                jSONArray = jSONArrayLoadBrowserDownloads;
            }
            length = i - 1;
            jSONArrayLoadBrowserDownloads = jSONArray;
            str4 = str;
            i2 = 1;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderBrowserDownloads$19(File file, View view) {
        openDownloadedFile(file);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderBrowserDownloads$20(DownloadManager downloadManager, long j, int i, View view) {
        try {
            downloadManager.remove(j);
            JSONArray jSONArrayLoadBrowserDownloads = loadBrowserDownloads();
            JSONArray jSONArray = new JSONArray();
            for (int i2 = 0; i2 < jSONArrayLoadBrowserDownloads.length(); i2++) {
                if (i2 != i) {
                    jSONArray.put(jSONArrayLoadBrowserDownloads.get(i2));
                }
            }
            saveBrowserDownloads(jSONArray);
        } catch (Exception e) {
        }
        renderDownloads();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String displayUrl(String str) {
        return str;
    }

    private void navigate(String str) {
        String str2;
        String strTrim = str.trim();
        if (strTrim.isEmpty()) {
            return;
        }
        if (strTrim.startsWith("magnet:?")) {
            addMagnet(strTrim);
            return;
        }
        if (strTrim.startsWith("http://") || strTrim.startsWith("https://")) {
            str2 = strTrim;
        } else if (strTrim.contains(".") && !strTrim.contains(StringUtils.SPACE)) {
            str2 = "https://" + strTrim;
        } else {
            str2 = "https://duckduckgo.com/?q=" + Uri.encode(strTrim);
        }
        if (this.searchPanel != null) {
            this.searchPanel.recordSearch(strTrim);
        }
        loadWeb(str2);
    }

    private void loadWeb(String str) {
        if (str == null || str.isEmpty()) {
            return;
        }
        exitReader();
        this.searchMode = false;
        this.searchPanel.setVisibility(8);
        this.torrentPanel.setVisibility(8);
        this.web.setVisibility(0);
        notifySceneVisibility();
        this.web.loadUrl(str);
        this.web.requestFocus();
        hideKeyboard();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showSearchPage(boolean z, boolean z2) {
        exitReader();
        this.searchMode = true;
        this.torrentPanel.setVisibility(8);
        this.web.setVisibility(8);
        this.progress.setVisibility(8);
        this.readButton.setVisibility(8);
        this.searchPanel.setVisibility(0);
        notifySceneVisibility();
        if (z) {
            this.suppressUrlWatcher = true;
            this.urlBar.setText("");
            this.suppressUrlWatcher = false;
            this.searchPanel.showStart();
        } else {
            this.suppressUrlWatcher = true;
            this.urlBar.setText(this.searchPanel.query());
            this.suppressUrlWatcher = false;
        }
        if (z2) {
            this.urlBar.requestFocus();
            this.urlBar.setSelection(this.urlBar.getText().length());
            InputMethodManager inputMethodManager = (InputMethodManager) this.act.getSystemService("input_method");
            if (inputMethodManager != null) {
                inputMethodManager.showSoftInput(this.urlBar, 1);
            }
        }
    }

    private void hideKeyboard() {
        try {
            InputMethodManager inputMethodManager = (InputMethodManager) this.act.getSystemService("input_method");
            if (inputMethodManager != null) {
                inputMethodManager.hideSoftInputFromWindow(this.urlBar.getWindowToken(), 0);
            }
        } catch (Exception e) {
        }
    }

    public boolean onBackPressed() {
        if (this.torrentPanel != null && this.torrentPanel.getVisibility() == 0) {
            toggleTorrentPanel();
            return true;
        }
        if (this.searchMode) {
            return false;
        }
        if (this.readerMode) {
            exitReader();
            this.web.loadUrl(this.currentUrl);
            return true;
        }
        if (this.web != null && this.web.canGoBack()) {
            this.web.goBack();
            return true;
        }
        showSearchPage(false, false);
        return true;
    }

    @Override // app.control.launcher.BrowserSearchPanel.Host
    public void openWeb(String str, String str2) {
        if (str2 != null && !str2.trim().isEmpty()) {
            this.searchPanel.recordSearch(str2);
        }
        loadWeb(str);
        if (this.act instanceof MainActivity) {
            ((MainActivity) this.act).showBrowserPage();
        }
    }

    @Override // app.control.launcher.BrowserSearchPanel.Host
    public void openMessage(String str, String str2, String str3) {
        if (this.act instanceof MainActivity) {
            ((MainActivity) this.act).openMessagesSearch(str, str2, str3);
        } else {
            MessagesActivity.openFloating(this.act);
        }
    }

    @Override // app.control.launcher.BrowserSearchPanel.Host
    public void openMessagesHome() {
        if (this.act instanceof MainActivity) {
            ((MainActivity) this.act).openMessagesHome();
        } else {
            MessagesActivity.openFloating(this.act);
        }
    }

    @Override // app.control.launcher.BrowserSearchPanel.Host
    public void openApps() {
        if (this.act instanceof MainActivity) {
            ((MainActivity) this.act).openAllAppsRing();
        }
    }

    @Override // app.control.launcher.BrowserSearchPanel.Host
    public void openSearchRing(List<RingItems.Item> list, String str) {
        if (this.act instanceof MainActivity) {
            try {
                InputMethodManager inputMethodManager = (InputMethodManager) this.act.getSystemService("input_method");
                if (inputMethodManager != null) {
                    inputMethodManager.hideSoftInputFromWindow(this.urlBar.getWindowToken(), 0);
                }
            } catch (Exception e) {
            }
            ((MainActivity) this.act).openSearchRing(list, str);
        }
    }

    public void setRingSearchQuery(String str) {
        if (this.searchPanel != null) {
            this.searchPanel.setQuery(str);
        }
    }

    public void setRingSearchMode(boolean z) {
        if (this.searchPanel != null) {
            this.searchPanel.setRingMode(z);
        }
    }

    public List<RingItems.Item> searchRingSnapshot() {
        if (this.searchPanel == null) {
            return new ArrayList();
        }
        return this.searchPanel.ringSnapshot();
    }

    public String searchRingTitle() {
        return this.searchPanel == null ? "Search" : this.searchPanel.ringSnapshotTitle();
    }

    @Override // app.control.launcher.BrowserSearchPanel.Host
    public boolean updateSearchRing(List<RingItems.Item> list, String str) {
        return (this.act instanceof MainActivity) && ((MainActivity) this.act).updateSearchRing(list, str);
    }

    @Override // app.control.launcher.BrowserSearchPanel.Host
    public void onSearchResultChosen() {
        if (this.act instanceof MainActivity) {
            ((MainActivity) this.act).hideRingSearch();
        }
    }

    @Override // app.control.launcher.BrowserSearchPanel.Host
    public void setSearchQuery(String str) {
        showSearchPage(false, true);
        EditText editText = this.urlBar;
        if (str == null) {
            str = "";
        }
        editText.setText(str);
        this.urlBar.setSelection(this.urlBar.getText().length());
    }

    @Override // app.control.launcher.BrowserSearchPanel.Host
    public List<String[]> webHistory() {
        ArrayList arrayList = new ArrayList();
        try {
            WebBackForwardList webBackForwardListCopyBackForwardList = this.web.copyBackForwardList();
            if (webBackForwardListCopyBackForwardList != null) {
                for (int size = webBackForwardListCopyBackForwardList.getSize() - 1; size >= 0; size--) {
                    WebHistoryItem itemAtIndex = webBackForwardListCopyBackForwardList.getItemAtIndex(size);
                    if (itemAtIndex != null) {
                        arrayList.add(new String[]{itemAtIndex.getTitle(), itemAtIndex.getUrl()});
                    }
                }
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showMenu(View view) {
        PopupMenu popupMenu = new PopupMenu(this.act, view);
        popupMenu.getMenu().add("Reload");
        popupMenu.getMenu().add("Downloads");
        popupMenu.getMenu().add("Bookmark this page");
        popupMenu.getMenu().add("Bookmarks");
        popupMenu.getMenu().add("Share page");
        popupMenu.getMenu().add("Open in another browser");
        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda23
            @Override // android.widget.PopupMenu.OnMenuItemClickListener
            public final boolean onMenuItemClick(MenuItem menuItem) {
                return BrowserPage.this.lambda$showMenu$21(menuItem);
            }
        });
        popupMenu.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showMenu$21(MenuItem menuItem) {
        String string = menuItem.getTitle().toString();
        if (string.equals("Reload")) {
            if (this.readerMode) {
                exitReader();
            }
            this.web.reload();
        } else if (string.equals("Downloads")) {
            if (this.torrentPanel.getVisibility() != 0) {
                toggleTorrentPanel();
            }
            renderDownloads();
        } else if (string.equals("Bookmark this page")) {
            if (this.searchMode || this.currentUrl == null || this.currentUrl.isEmpty()) {
                Toast.makeText(this.act, "Open a web page first.", 0).show();
                return true;
            }
            Profile.addBookmark(this.act, this.web.getTitle(), this.currentUrl);
            Toast.makeText(this.act, "Bookmarked", 0).show();
        } else if (string.equals("Bookmarks")) {
            this.act.startActivity(new Intent(this.act, (Class<?>) BookmarksActivity.class));
        } else if (string.equals("Share page")) {
            Intent intent = new Intent("android.intent.action.SEND");
            intent.setType("text/plain");
            intent.putExtra("android.intent.extra.TEXT", this.currentUrl);
            this.act.startActivity(Intent.createChooser(intent, "Share page"));
        } else if (string.equals("Open in another browser")) {
            Intent intent2 = new Intent("android.intent.action.VIEW", Uri.parse(this.currentUrl));
            intent2.addCategory("android.intent.category.BROWSABLE");
            try {
                this.act.startActivity(Intent.createChooser(intent2, "Open with"));
            } catch (Exception e) {
                Toast.makeText(this.act, "No other browser found", 0).show();
            }
        }
        return true;
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageDestroy() {
        if (this.destroyed) {
            return;
        }
        this.destroyed = true;
        if (this.searchPanel != null) {
            this.searchPanel.destroy();
        }
        if (this.web != null) {
            this.web.destroy();
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageShown() {
        if (this.web == null || this.searchMode) {
            return;
        }
        this.web.onResume();
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageHidden() {
        if (this.web != null) {
            this.web.onPause();
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public boolean ownsHorizontalGesture(float f, float f2) {
        return !this.searchMode && this.web != null && this.web.getVisibility() == 0 && f >= ((float) this.web.getLeft()) && f < ((float) this.web.getRight()) && f2 >= ((float) this.web.getTop()) && f2 < ((float) this.web.getBottom());
    }

    public void openUrl(String str) {
        if (str == null || str.isEmpty()) {
            return;
        }
        loadWeb(str);
    }

    // M2: try-with-resources corrupted by jadx (close+throw inside read
    // loop). Restored clean form; failure returns "" as before.
    private String assetText(String str) {
        try (InputStream inputStreamOpen = this.act.getAssets().open(str);
             BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStreamOpen, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            char[] cArr = new char[8192];
            int i;
            while ((i = bufferedReader.read(cArr)) > 0) {
                sb.append(cArr, 0, i);
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void detectReaderable() {
        if (this.readerableJs == null) {
            this.readerableJs = assetText("Readability-readerable.js");
        }
        if (this.readerableJs.isEmpty()) {
            return;
        }
        this.web.evaluateJavascript(this.readerableJs + "\n;isProbablyReaderable(document, {minContentLength: 300});", new ValueCallback() { // from class: app.control.launcher.BrowserPage$$ExternalSyntheticLambda24
            @Override // android.webkit.ValueCallback
            public final void onReceiveValue(Object obj) {
                BrowserPage.this.lambda$detectReaderable$22((String) obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$detectReaderable$22(String str) {
        if ("true".equals(str)) {
            this.readButton.setVisibility(0);
        }
    }

    private void toggleReader() {
        if (this.readerMode) {
            exitReader();
            this.web.loadUrl(this.currentUrl);
            return;
        }
        if (this.readabilityJs == null) {
            this.readabilityJs = assetText("Readability.js");
        }
        this.web.evaluateJavascript(this.readabilityJs + "\n;try {  var clone = document.cloneNode(true);  var article = new Readability(clone).parse();  if (!article) { ReaderBridge.onArticle(''); }  else {    var holder = document.createElement('div');    holder.innerHTML = article.content;    holder.querySelectorAll('script,iframe,object,embed,form,button,link,style')      .forEach(function(n){ n.remove(); });    holder.querySelectorAll('*').forEach(function(n){      for (var i = n.attributes.length - 1; i >= 0; i--) {        var a = n.attributes[i];        if (a.name.toLowerCase().indexOf('on') === 0            || ((a.name === 'href' || a.name === 'src')                && a.value.toLowerCase().indexOf('javascript:') === 0)) {          n.removeAttribute(a.name);        }      }    });    article.content = holder.innerHTML;    ReaderBridge.onArticle(JSON.stringify(article));  }} catch (e) { ReaderBridge.onArticle(''); }", null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void exitReader() {
        if (this.readerMode) {
            this.readerMode = false;
            this.readButton.setText("Read");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    class ReaderBridge {
        private ReaderBridge() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onArticle$0(String str) {
            BrowserPage.this.showReader(str);
        }

        @JavascriptInterface
        public void onArticle(final String str) {
            BrowserPage.this.act.runOnUiThread(new Runnable() { // from class: app.control.launcher.BrowserPage$ReaderBridge$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    ReaderBridge.this.lambda$onArticle$0(str);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:33:0x005f  */
    public void showReader(String str) {
        String strOptString;
        String strOptString2;
        String strOptString3;
        String strOptString4;
        String strOptString5;
        int iOptInt = 0; // M2 catch-road init
        String str2 = "";
        if (str != null) {
            try {
                if (!str.isEmpty()) {
                    JSONObject jSONObject = new JSONObject(str);
                    strOptString = jSONObject.optString("title", "");
                    try {
                        strOptString2 = jSONObject.optString("byline", "");
                        try {
                            strOptString3 = jSONObject.optString("publishedTime", "");
                            try {
                                strOptString4 = jSONObject.optString("siteName", "");
                                try {
                                    strOptString5 = jSONObject.optString("content", "");
                                    try {
                                        iOptInt = jSONObject.optInt("length", 0);
                                    } catch (Exception e) {
                                        iOptInt = 0;
                                    }
                                } catch (Exception e2) {
                                    strOptString5 = "";
                                }
                            } catch (Exception e3) {
                                strOptString4 = "";
                                strOptString5 = strOptString4;
                                iOptInt = 0;
                                if (iOptInt >= 400) {
                                }
                                Toast.makeText(this.act, "No readable article found on this page.", 0).show();
                                return;
                            }
                        } catch (Exception e4) {
                            strOptString3 = "";
                            strOptString4 = strOptString3;
                            strOptString5 = strOptString4;
                            iOptInt = 0;
                            if (iOptInt >= 400) {
                            }
                            Toast.makeText(this.act, "No readable article found on this page.", 0).show();
                            return;
                        }
                    } catch (Exception e5) {
                        strOptString2 = "";
                        strOptString3 = strOptString2;
                        strOptString4 = strOptString3;
                        strOptString5 = strOptString4;
                        iOptInt = 0;
                        if (iOptInt >= 400) {
                        }
                        Toast.makeText(this.act, "No readable article found on this page.", 0).show();
                        return;
                    }
                    if (iOptInt < 400 || strOptString5.isEmpty()) { // M2: jadx inverted length gate
                        Toast.makeText(this.act, "No readable article found on this page.", 0).show();
                        return;
                    }
                    StringBuilder sb = new StringBuilder();
                    if (!strOptString2.isEmpty()) {
                        sb.append(escapeHtml(strOptString2));
                    }
                    if (!strOptString3.isEmpty()) {
                        if (sb.length() > 0) {
                            sb.append(" · ");
                        }
                        sb.append(escapeHtml(strOptString3.substring(0, Math.min(10, strOptString3.length()))));
                    }
                    if (!strOptString4.isEmpty()) {
                        if (sb.length() > 0) {
                            sb.append(" · ");
                        }
                        sb.append(escapeHtml(strOptString4));
                    }
                    String strEscapeHtml = escapeHtml(strOptString);
                    if (sb.length() > 0) {
                        str2 = "<p class=\"meta\">" + String.valueOf(sb) + "</p>";
                    }
                    this.readerMode = true;
                    this.readButton.setVisibility(0);
                    this.readButton.setText("Full page");
                    this.web.loadDataWithBaseURL(this.currentUrl, "<!DOCTYPE html><html><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><style>html{background:#101613}body{margin:0;padding:28px 20px 48px;background:#101613;color:#E8EDE9;font-family:sans-serif;font-size:18px;line-height:1.65}article{max-width:680px;margin:0 auto}h1{font-size:30px;line-height:1.25;font-weight:600;margin:0 0 10px}h2{font-size:24px;line-height:1.3;margin:30px 0 10px}h3{font-size:20px;margin:26px 0 8px}p{margin:0 0 18px}.meta{color:#93A399;font-size:14px;margin-bottom:26px}a{color:#4ADE80}img,figure img{max-width:100%;height:auto;border-radius:6px}figure{margin:22px 0}figcaption{color:#93A399;font-size:14px;margin-top:6px}blockquote{border-left:3px solid #4ADE80;margin:22px 0;padding:4px 0 4px 16px;color:#C4CFC6}pre,code{font-size:14px}pre{overflow-x:auto;background:#171E1A;padding:12px;border-radius:6px}ul,ol{margin:0 0 18px;padding-left:24px}li{margin-bottom:8px}table{border-collapse:collapse}td,th{border:1px solid #2A332D;padding:6px 10px}</style></head><body><article><h1>" + strEscapeHtml + "</h1>" + str2 + strOptString5 + "</article></body></html>", "text/html", "utf-8", null);
                    return;
                }
            } catch (Exception e6) {
                strOptString = "";
                strOptString2 = strOptString;
            }
        }
        Toast.makeText(this.act, "No readable article found on this page.", 0).show(); // M2: jadx throw tail
    }

    private static String escapeHtml(String str) {
        return str.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
