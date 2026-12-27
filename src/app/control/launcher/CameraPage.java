/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public class CameraPage extends FrameLayout implements PagerLayout.PagerPage {
    private static final long FRAME_UI_MIN_MS = 200;
    private static final int MAX_GRID_STREAMS = 4;
    private final Activity act;
    private TextView detailAddr;
    private Button detailEdit;
    private ImageView detailImage;
    private boolean detailIsProxy;
    private String detailKey;
    private TextView detailName;
    private Button detailRefresh;
    private Button detailRemove;
    private LinearLayout detailRoot;
    private TextView detailStatus;
    private TextView emptyView;
    private LinearLayout gridRoot;
    private LinearLayout gridRows;
    private final Handler main;
    private boolean pageVisible;
    private final CamProxyClient proxyClient;
    private BaseAdapter scanAdapter;
    private AlertDialog scanDialog;
    private final List<CamDiscovery.Found> scanResults;
    private CamScanner scanner;
    private Switch shareSwitch;
    private TextView statusView;
    private final Runnable tick;
    private final Map<String, TileViews> tileViews;
    private final Map<String, Tile> tiles;

    /* JADX INFO: Access modifiers changed from: private */
    static final class Tile {
        boolean authFailed;
        Bitmap bitmap;
        String cameraId;
        String key;
        long lastFrameUiMs;
        long lastGoodAt;
        boolean liveBadge;
        String name;
        long nextFetchAt;
        String phoneName;
        boolean proxy;
        String proxyIp;
        int proxyPort;
        CamRecord record;
        String status;
        CamFetcher.Stream stream;
        long unreachableSince;

        private Tile() {
            this.proxyIp = "";
            this.phoneName = "";
            this.cameraId = "";
            this.name = "";
            this.status = "";
        }
    }

    private static final class TileViews {
        TextView badge;
        ImageView image;
        TextView name;
        TextView status;
        View tile;
        TextView time;

        private TileViews() {
        }
    }

    public CameraPage(Activity activity) {
        super(activity);
        this.main = new Handler(Looper.getMainLooper());
        this.tiles = new LinkedHashMap();
        this.tileViews = new HashMap();
        this.proxyClient = new CamProxyClient();
        this.scanResults = new ArrayList();
        this.tick = new Runnable() { // from class: app.control.launcher.CameraPage.1
            @Override // java.lang.Runnable
            public void run() {
                if (CameraPage.this.pageVisible) {
                    CameraPage.this.refreshDue();
                    CameraPage.this.main.postDelayed(this, 1000L);
                }
            }
        };
        this.act = activity;
        setBackgroundColor(0);
        buildGridView();
        buildDetailView();
        this.detailRoot.setVisibility(8);
        this.proxyClient.setListener(new CamProxyClient.Listener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda4
            @Override // app.control.launcher.CamProxyClient.Listener
            public final void onProxiedChanged(List list) {
                CameraPage.this.lambda$new$0(list);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(List list) {
        if (this.pageVisible) {
            syncProxied(list);
        }
    }

    private void buildGridView() {
        this.gridRoot = Ui.column(this.act);
        this.gridRoot.setBackgroundColor(0);
        int iDp = Ui.dp(this.act, 20.0f);
        this.gridRoot.setPadding(iDp, Ui.dp(this.act, 20.0f), iDp, Ui.dp(this.act, 16.0f));
        LinearLayout linearLayoutRow = Ui.row(this.act);
        linearLayoutRow.addView(Ui.screenTitle(this.act, "Cameras"));
        this.gridRoot.addView(linearLayoutRow);
        LinearLayout linearLayoutRow2 = Ui.row(this.act);
        Button button = Ui.button(this.act, "Scan for cameras", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CameraPage.this.lambda$buildGridView$1(view);
            }
        });
        linearLayoutRow2.addView(button, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button2 = Ui.button(this.act, "Add manually", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CameraPage.this.lambda$buildGridView$2(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this.act, 8.0f), 0, 0, 0);
        linearLayoutRow2.addView(button2, layoutParams);
        Button button3 = Ui.button(this.act, "Refresh all", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CameraPage.this.lambda$buildGridView$3(view);
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams2.setMargins(Ui.dp(this.act, 8.0f), 0, 0, 0);
        linearLayoutRow2.addView(button3, layoutParams2);
        this.gridRoot.addView(linearLayoutRow2, Ui.wrap(0, 4, 0, 0, this.act));
        LinearLayout linearLayoutRow3 = Ui.row(this.act);
        linearLayoutRow3.setPadding(0, Ui.dp(this.act, 10.0f), 0, 0);
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setBackgroundColor(0);
        linearLayoutColumn.addView(Ui.text(this.act, "Share cameras with the mesh", 15.0f, Ui.TEXT));
        linearLayoutColumn.addView(Ui.text(this.act, "Other Control phones nearby can view these cameras. They get pictures only — never addresses or passwords.", 13.0f, Ui.DIM));
        linearLayoutRow3.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.shareSwitch = new Switch(this.act);
        this.shareSwitch.setChecked(Prefs.get(this.act).getBoolean(Prefs.KEY_CAM_SHARE, false));
        this.shareSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda11
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                CameraPage.this.lambda$buildGridView$4(compoundButton, z);
            }
        });
        linearLayoutRow3.addView(this.shareSwitch);
        this.gridRoot.addView(linearLayoutRow3);
        this.statusView = Ui.text(this.act, "", 13.0f, Ui.DIM);
        this.statusView.setTypeface(Typeface.MONOSPACE);
        this.gridRoot.addView(this.statusView, Ui.wrap(0, 8, 0, 0, this.act));
        this.emptyView = Ui.body(this.act, "No cameras yet. Scan finds cameras on this Wi-Fi network or hotspot; add one by hand when you know its address.\n\nCloud-only cameras (Ring, Nest, Wyze cloud, and the like) cannot be pulled directly — they show their picture only through the maker's app. This page shows snapshots, and live view where a camera offers it. It does not record, watch for motion, or move cameras.");
        this.gridRoot.addView(this.emptyView, Ui.wrap(0, 12, 0, 0, this.act));
        ScrollView scrollView = new ScrollView(this.act);
        this.gridRows = Ui.column(this.act);
        this.gridRows.setBackgroundColor(0);
        scrollView.addView(this.gridRows, new ViewGroup.LayoutParams(-1, -2));
        this.gridRoot.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        addView(this.gridRoot, new FrameLayout.LayoutParams(-1, -1));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildGridView$1(View view) {
        openScanDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildGridView$2(View view) {
        openEditDialog(null, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildGridView$3(View view) {
        refreshAllNow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildGridView$4(CompoundButton compoundButton, boolean z) {
        Prefs.get(this.act).edit().putBoolean(Prefs.KEY_CAM_SHARE, z).apply();
        CamProxyServer.reconcile(this.act);
        updateStatusLine();
    }

    private void buildDetailView() {
        this.detailRoot = Ui.column(this.act);
        this.detailRoot.setBackgroundColor(Ui.BG);
        int iDp = Ui.dp(this.act, 20.0f);
        this.detailRoot.setPadding(iDp, Ui.dp(this.act, 20.0f), iDp, Ui.dp(this.act, 16.0f));
        this.detailImage = new ImageView(this.act);
        this.detailImage.setBackgroundColor(-16777216);
        this.detailImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        this.detailImage.setAdjustViewBounds(false);
        this.detailRoot.addView(this.detailImage, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.detailName = Ui.text(this.act, "", 20.0f, Ui.TEXT);
        this.detailName.setTypeface(Typeface.DEFAULT_BOLD);
        this.detailRoot.addView(this.detailName, Ui.wrap(0, 12, 0, 0, this.act));
        this.detailAddr = Ui.text(this.act, "", 13.0f, Ui.DIM);
        this.detailAddr.setTypeface(Typeface.MONOSPACE);
        this.detailRoot.addView(this.detailAddr);
        this.detailStatus = Ui.text(this.act, "", 13.0f, Ui.DIM);
        this.detailRoot.addView(this.detailStatus, Ui.wrap(0, 4, 0, 0, this.act));
        LinearLayout linearLayoutRow = Ui.row(this.act);
        this.detailRefresh = Ui.button(this.act, "Refresh", true);
        this.detailRefresh.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CameraPage.this.lambda$buildDetailView$5(view);
            }
        });
        linearLayoutRow.addView(this.detailRefresh, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.detailEdit = Ui.button(this.act, "Edit", false);
        this.detailEdit.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda13
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CameraPage.this.lambda$buildDetailView$6(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this.act, 8.0f), 0, 0, 0);
        linearLayoutRow.addView(this.detailEdit, layoutParams);
        this.detailRemove = Ui.button(this.act, "Remove", false);
        this.detailRemove.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CameraPage.this.lambda$buildDetailView$7(view);
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams2.setMargins(Ui.dp(this.act, 8.0f), 0, 0, 0);
        linearLayoutRow.addView(this.detailRemove, layoutParams2);
        this.detailRoot.addView(linearLayoutRow, Ui.wrap(0, 12, 0, 0, this.act));
        Button button = Ui.button(this.act, "Back to cameras", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CameraPage.this.lambda$buildDetailView$8(view);
            }
        });
        this.detailRoot.addView(button, Ui.wrap(0, 8, 0, 0, this.act));
        addView(this.detailRoot, new FrameLayout.LayoutParams(-1, -1));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDetailView$5(View view) {
        refreshDetailNow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDetailView$6(View view) {
        openEditDialog(this.detailKey, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDetailView$7(View view) {
        confirmRemoveDetail();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildDetailView$8(View view) {
        closeDetail();
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageShown() {
        this.pageVisible = true;
        this.shareSwitch.setChecked(Prefs.get(this.act).getBoolean(Prefs.KEY_CAM_SHARE, false));
        CamProxyServer.reconcile(this.act);
        rebuildTiles();
        this.proxyClient.start();
        syncProxied(this.proxyClient.current());
        this.main.removeCallbacks(this.tick);
        this.main.post(this.tick);
        startGridStreams();
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageHidden() {
        this.pageVisible = false;
        this.main.removeCallbacks(this.tick);
        stopAllStreams();
        this.proxyClient.stop();
        stopScan();
        if (this.detailRoot.getVisibility() == 0) {
            closeDetail();
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageDestroy() {
        onPageHidden();
        for (Tile tile : this.tiles.values()) {
            if (tile.bitmap != null) {
                tile.bitmap.recycle();
            }
        }
        this.tiles.clear();
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public boolean ownsHorizontalGesture(float f, float f2) {
        return false;
    }

    public boolean onBackPressed() {
        if (this.detailRoot.getVisibility() == 0) {
            closeDetail();
            return true;
        }
        return false;
    }

    private void rebuildTiles() {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        try {
            for (CamRecord camRecord : CamStore.list(this.act)) {
                Tile tile = this.tiles.get(camRecord.id);
                if (tile == null) {
                    tile = new Tile();
                    tile.key = camRecord.id;
                    tile.proxy = false;
                    tile.cameraId = camRecord.id;
                    tile.nextFetchAt = 0L;
                    tile.liveBadge = camRecord.mjpegUrl().isEmpty() ? false : true;
                    byte[] bArrLastImage = CamStore.lastImage(this.act, camRecord.id);
                    if (bArrLastImage != null) {
                        tile.bitmap = decode(bArrLastImage);
                        tile.lastGoodAt = camRecord.lastGoodAt;
                        tile.status = tile.bitmap != null ? "Last picture" : "";
                    }
                } else {
                    tile.record = camRecord;
                    tile.liveBadge = camRecord.mjpegUrl().isEmpty() ? false : true;
                    if (tile.stream != null && tile.liveBadge) {
                        tile.stream.stop();
                        tile.stream = null;
                    }
                }
                tile.record = camRecord;
                linkedHashMap.put(camRecord.id, tile);
            }
        } catch (CamStore.CorruptException e) {
            Toast.makeText(this.act, "The saved cameras could not be read.", 1).show();
        }
        for (Tile tile2 : this.tiles.values()) {
            if (!tile2.proxy && !linkedHashMap.containsKey(tile2.key)) {
                if (tile2.stream != null) {
                    tile2.stream.stop();
                }
                if (tile2.bitmap != null) {
                    tile2.bitmap.recycle();
                }
            }
        }
        for (Tile tile3 : this.tiles.values()) {
            if (tile3.proxy) {
                linkedHashMap.put(tile3.key, tile3);
            }
        }
        this.tiles.clear();
        this.tiles.putAll(linkedHashMap);
        renderGrid();
        updateStatusLine();
    }

    private void syncProxied(List<CamProxyClient.Proxied> list) {
        HashMap map = new HashMap();
        for (CamProxyClient.Proxied proxied : list) {
            map.put(proxied.key(), proxied);
        }
        ArrayList arrayList = new ArrayList();
        for (Tile tile : this.tiles.values()) {
            if (tile.proxy && !map.containsKey(tile.key)) {
                arrayList.add(tile.key);
            }
        }
        Iterator it = arrayList.iterator();
        boolean z = false;
        while (it.hasNext()) {
            Tile tileRemove = this.tiles.remove((String) it.next());
            if (tileRemove != null && tileRemove.bitmap != null) {
                tileRemove.bitmap.recycle();
            }
            z = true;
        }
        for (CamProxyClient.Proxied proxied2 : list) {
            if (!this.tiles.containsKey(proxied2.key())) {
                Tile tile2 = new Tile();
                tile2.key = proxied2.key();
                tile2.proxy = true;
                tile2.proxyIp = proxied2.proxyIp;
                tile2.phoneName = proxied2.phoneName;
                tile2.cameraId = proxied2.cameraId;
                tile2.name = proxied2.displayName();
                tile2.proxyPort = proxied2.proxyPort;
                tile2.nextFetchAt = 0L;
                tile2.status = "";
                this.tiles.put(tile2.key, tile2);
                z = true;
            }
        }
        if (z) {
            renderGrid();
            updateStatusLine();
        }
    }

    private void renderGrid() {
        int i;
        this.gridRows.removeAllViews();
        this.tileViews.clear();
        ArrayList arrayList = new ArrayList(this.tiles.values());
        this.emptyView.setVisibility(arrayList.isEmpty() ? 0 : 8);
        int iDp = Ui.dp(this.act, 10.0f);
        int i2 = 0;
        while (i2 < arrayList.size()) {
            LinearLayout linearLayout = new LinearLayout(this.act);
            linearLayout.setOrientation(0);
            int i3 = i2;
            while (true) {
                i = i2 + 2;
                if (i3 >= Math.min(i, arrayList.size())) {
                    break;
                }
                View viewBuildTile = buildTile((Tile) arrayList.get(i3));
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
                if (i3 > i2) {
                    layoutParams.setMargins(iDp, 0, 0, 0);
                }
                layoutParams.setMargins(i3 > i2 ? iDp : 0, 0, 0, iDp);
                linearLayout.addView(viewBuildTile, layoutParams);
                i3++;
            }
            if (i2 + 1 >= arrayList.size()) {
                View view = new View(this.act);
                LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
                layoutParams2.setMargins(iDp, 0, 0, 0);
                linearLayout.addView(view, layoutParams2);
            }
            this.gridRows.addView(linearLayout);
            i2 = i;
        }
    }

    private View buildTile(final Tile tile) {
        LinearLayout linearLayoutCard = Ui.card(this.act);
        linearLayoutCard.setPadding(Ui.dp(this.act, 8.0f), Ui.dp(this.act, 8.0f), Ui.dp(this.act, 8.0f), Ui.dp(this.act, 8.0f));
        TileViews tileViews = new TileViews();
        tileViews.tile = linearLayoutCard;
        FrameLayout frameLayout = new FrameLayout(this.act);
        tileViews.image = new ImageView(this.act);
        tileViews.image.setBackgroundColor(-16777216);
        tileViews.image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frameLayout.addView(tileViews.image, new FrameLayout.LayoutParams(-1, Ui.dp(this.act, 110.0f)));
        tileViews.badge = Ui.text(this.act, "LIVE", 11.0f, Ui.ACCENT_INK);
        tileViews.badge.setBackground(Ui.rounded(this.act, Ui.ACCENT, 999.0f));
        tileViews.badge.setPadding(Ui.dp(this.act, 6.0f), Ui.dp(this.act, 2.0f), Ui.dp(this.act, 6.0f), Ui.dp(this.act, 2.0f));
        tileViews.badge.setTypeface(Typeface.MONOSPACE);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2);
        layoutParams.gravity = 8388661;
        layoutParams.setMargins(0, Ui.dp(this.act, 4.0f), Ui.dp(this.act, 4.0f), 0);
        frameLayout.addView(tileViews.badge, layoutParams);
        linearLayoutCard.addView(frameLayout);
        tileViews.name = Ui.text(this.act, tileName(tile), 15.0f, Ui.TEXT);
        tileViews.name.setMaxLines(1);
        tileViews.name.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutCard.addView(tileViews.name, Ui.wrap(0, 6, 0, 0, this.act));
        tileViews.status = Ui.text(this.act, "", 12.0f, Ui.DIM);
        tileViews.status.setMaxLines(2);
        linearLayoutCard.addView(tileViews.status);
        tileViews.time = Ui.text(this.act, "", 12.0f, Ui.DIM);
        tileViews.time.setTypeface(Typeface.MONOSPACE);
        linearLayoutCard.addView(tileViews.time);
        linearLayoutCard.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CameraPage.this.lambda$buildTile$9(tile, view);
            }
        });
        this.tileViews.put(tile.key, tileViews);
        bindTile(tile);
        return linearLayoutCard;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTile$9(Tile tile, View view) {
        openDetail(tile.key);
    }

    private String tileName(Tile tile) {
        if (tile.proxy) {
            return tile.name.isEmpty() ? "Shared camera" : tile.name;
        }
        return tile.record == null ? "" : tile.record.displayName();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bindTile(Tile tile) {
        String str;
        TileViews tileViews = this.tileViews.get(tile.key);
        if (tileViews == null) {
            return;
        }
        tileViews.name.setText(tileName(tile));
        if (tile.bitmap != null) {
            tileViews.image.setImageBitmap(tile.bitmap);
            if (tile.unreachableSince > 0) {
                tileViews.image.setColorFilter(-7829368);
                tileViews.image.setAlpha(0.55f);
            } else {
                tileViews.image.clearColorFilter();
                tileViews.image.setAlpha(1.0f);
            }
        } else {
            tileViews.image.setImageDrawable(null);
        }
        tileViews.badge.setVisibility((!tile.liveBadge || tile.stream == null) ? 8 : 0);
        String str2 = tile.status;
        if (tile.authFailed) {
            str2 = "Check the username and password";
        } else if (tile.unreachableSince > 0) {
            str2 = "Unreachable since " + timeOf(tile.unreachableSince);
        } else if (tile.proxy) {
            str2 = "Via " + tile.phoneName;
        } else if (tile.bitmap == null && tile.status.isEmpty()) {
            str2 = "No picture yet";
        }
        tileViews.status.setText(str2);
        tileViews.status.setTextColor((tile.authFailed || tile.unreachableSince > 0) ? Ui.SIGNAL : Ui.DIM);
        TextView textView = tileViews.time;
        if (tile.lastGoodAt > 0) {
            str = "Last picture " + timeOf(tile.lastGoodAt);
        } else {
            str = "";
        }
        textView.setText(str);
    }

    private void updateStatusLine() {
        Iterator<Tile> it = this.tiles.values().iterator();
        int i = 0;
        int i2 = 0;
        while (it.hasNext()) {
            if (it.next().proxy) {
                i2++;
            } else {
                i++;
            }
        }
        this.statusView.setText(i + " camera" + (i == 1 ? "" : "s") + (i2 > 0 ? " · " + i2 + " shared" : "") + " · " + (Prefs.get(this.act).getBoolean(Prefs.KEY_CAM_SHARE, false) ? "sharing on" : "sharing off"));
    }

    private static String timeOf(long j) {
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date(j));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Bitmap decode(byte[] bArr) {
        try {
            return BitmapFactory.decodeByteArray(bArr, 0, bArr.length);
        } catch (Exception e) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshDue() {
        long jCurrentTimeMillis = System.currentTimeMillis();
        for (Tile tile : this.tiles.values()) {
            if (tile.stream == null && !tile.authFailed) {
                if (tile.proxy) {
                    if (jCurrentTimeMillis >= tile.nextFetchAt) {
                        fetchProxiedTile(tile);
                    }
                } else if (tile.record != null && tile.record.fetchable() && tile.record.refreshSeconds != 0 && jCurrentTimeMillis >= tile.nextFetchAt) {
                    fetchTile(tile);
                }
            }
        }
    }

    private void refreshAllNow() {
        for (Tile tile : this.tiles.values()) {
            tile.authFailed = false;
            tile.nextFetchAt = 0L;
            if (tile.stream == null) {
                if (tile.proxy) {
                    fetchProxiedTile(tile);
                } else if (tile.record != null && tile.record.fetchable()) {
                    fetchTile(tile);
                }
            }
        }
    }

    private void fetchTile(Tile tile) {
        CamRecord camRecord = tile.record;
        if (camRecord == null) {
            return;
        }
        tile.nextFetchAt = System.currentTimeMillis() + (((long) camRecord.refreshSeconds) * 1000);
        CamFetcher.fetchSnapshot(this.act, camRecord, new AnonymousClass2(tile, camRecord));
    }

    /* JADX INFO: renamed from: app.control.launcher.CameraPage$2, reason: invalid class name */
    class AnonymousClass2 implements CamFetcher.SnapshotCallback {
        final /* synthetic */ CamRecord val$rec;
        final /* synthetic */ Tile val$t;

        AnonymousClass2(Tile tile, CamRecord camRecord) {
            this.val$t = tile;
            this.val$rec = camRecord;
        }

        @Override // app.control.launcher.CamFetcher.SnapshotCallback
        public void onOk(final byte[] bArr) {
            Handler handler = CameraPage.this.main;
            final Tile tile = this.val$t;
            final CamRecord camRecord = this.val$rec;
            handler.post(new Runnable() { // from class: app.control.launcher.CameraPage$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onOk$0(tile, camRecord, bArr);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onOk$0(Tile tile, CamRecord camRecord, byte[] bArr) {
            Tile tile2 = (Tile) CameraPage.this.tiles.get(tile.key);
            if (tile2 == null || tile2.record != camRecord) {
                return;
            }
            CameraPage.this.setTileBitmap(tile2, CameraPage.decode(bArr));
            tile2.lastGoodAt = System.currentTimeMillis();
            tile2.unreachableSince = 0L;
            tile2.authFailed = false;
            tile2.status = "";
            CameraPage.this.bindTile(tile2);
            if (CameraPage.this.detailKey == null || !CameraPage.this.detailKey.equals(tile2.key)) {
                return;
            }
            CameraPage.this.bindDetail(tile2);
        }

        @Override // app.control.launcher.CamFetcher.SnapshotCallback
        public void onFail(final String str, final boolean z) {
            Handler handler = CameraPage.this.main;
            final Tile tile = this.val$t;
            final CamRecord camRecord = this.val$rec;
            handler.post(new Runnable() { // from class: app.control.launcher.CameraPage$2$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onFail$1(tile, camRecord, z, str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onFail$1(Tile tile, CamRecord camRecord, boolean z, String str) {
            Tile tile2 = (Tile) CameraPage.this.tiles.get(tile.key);
            if (tile2 == null || tile2.record != camRecord) {
                return;
            }
            if (z) {
                tile2.authFailed = true;
                tile2.status = str;
            } else if (tile2.unreachableSince == 0) {
                tile2.unreachableSince = System.currentTimeMillis();
            }
            CameraPage.this.bindTile(tile2);
            if (CameraPage.this.detailKey == null || !CameraPage.this.detailKey.equals(tile2.key)) {
                return;
            }
            CameraPage.this.bindDetail(tile2);
        }
    }

    private void fetchProxiedTile(Tile tile) {
        tile.nextFetchAt = System.currentTimeMillis() + SoundExchange.ACK_WINDOW_MS;
        CamProxyClient.fetchProxied(new CamProxyClient.Proxied(tile.proxyIp, tile.phoneName, tile.cameraId, tile.name, tile.proxyPort, System.currentTimeMillis()), new AnonymousClass3(tile));
    }

    /* JADX INFO: renamed from: app.control.launcher.CameraPage$3, reason: invalid class name */
    class AnonymousClass3 implements CamFetcher.SnapshotCallback {
        final /* synthetic */ Tile val$t;

        AnonymousClass3(Tile tile) {
            this.val$t = tile;
        }

        @Override // app.control.launcher.CamFetcher.SnapshotCallback
        public void onOk(final byte[] bArr) {
            Handler handler = CameraPage.this.main;
            final Tile tile = this.val$t;
            handler.post(new Runnable() { // from class: app.control.launcher.CameraPage$3$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass3.this.lambda$onOk$0(tile, bArr);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onOk$0(Tile tile, byte[] bArr) {
            Tile tile2 = (Tile) CameraPage.this.tiles.get(tile.key);
            if (tile2 == null) {
                return;
            }
            CameraPage.this.setTileBitmap(tile2, CameraPage.decode(bArr));
            tile2.lastGoodAt = System.currentTimeMillis();
            tile2.unreachableSince = 0L;
            CameraPage.this.bindTile(tile2);
            if (CameraPage.this.detailKey == null || !CameraPage.this.detailKey.equals(tile2.key)) {
                return;
            }
            CameraPage.this.bindDetail(tile2);
        }

        @Override // app.control.launcher.CamFetcher.SnapshotCallback
        public void onFail(String str, boolean z) {
            Handler handler = CameraPage.this.main;
            final Tile tile = this.val$t;
            handler.post(new Runnable() { // from class: app.control.launcher.CameraPage$3$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass3.this.lambda$onFail$1(tile);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onFail$1(Tile tile) {
            Tile tile2 = (Tile) CameraPage.this.tiles.get(tile.key);
            if (tile2 == null) {
                return;
            }
            if (tile2.unreachableSince == 0) {
                tile2.unreachableSince = System.currentTimeMillis();
            }
            CameraPage.this.bindTile(tile2);
            if (CameraPage.this.detailKey == null || !CameraPage.this.detailKey.equals(tile2.key)) {
                return;
            }
            CameraPage.this.bindDetail(tile2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setTileBitmap(Tile tile, Bitmap bitmap) {
        if (bitmap == null) {
            return;
        }
        Bitmap bitmap2 = tile.bitmap;
        tile.bitmap = bitmap;
        if (bitmap2 == null || bitmap2 == bitmap) {
            return;
        }
        bitmap2.recycle();
    }

    private void startGridStreams() {
        if (this.detailRoot.getVisibility() == 0) {
            return;
        }
        int i = 0;
        for (Tile tile : this.tiles.values()) {
            if (i < 4) {
                if (!tile.proxy && tile.record != null && tile.stream == null && !tile.record.mjpegUrl().isEmpty()) {
                    startTileStream(tile);
                    i++;
                }
            } else {
                return;
            }
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.CameraPage$4, reason: invalid class name */
    class AnonymousClass4 implements CamFetcher.StreamListener {
        final /* synthetic */ CamRecord val$rec;
        final /* synthetic */ Tile val$t;

        AnonymousClass4(Tile tile, CamRecord camRecord) {
            this.val$t = tile;
            this.val$rec = camRecord;
        }

        @Override // app.control.launcher.CamFetcher.StreamListener
        public void onFrame(byte[] bArr) {
            long jCurrentTimeMillis = System.currentTimeMillis();
            if (jCurrentTimeMillis - this.val$t.lastFrameUiMs < CameraPage.FRAME_UI_MIN_MS) {
                return;
            }
            this.val$t.lastFrameUiMs = jCurrentTimeMillis;
            final Bitmap bitmapDecode = CameraPage.decode(bArr);
            if (bitmapDecode == null) {
                return;
            }
            Handler handler = CameraPage.this.main;
            final Tile tile = this.val$t;
            final CamRecord camRecord = this.val$rec;
            handler.post(new Runnable() { // from class: app.control.launcher.CameraPage$4$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass4.this.lambda$onFrame$0(tile, camRecord, bitmapDecode);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onFrame$0(Tile tile, CamRecord camRecord, Bitmap bitmap) {
            Tile tile2 = (Tile) CameraPage.this.tiles.get(tile.key);
            if (tile2 == null || tile2.record != camRecord || tile2.stream == null) {
                bitmap.recycle();
                return;
            }
            CameraPage.this.setTileBitmap(tile2, bitmap);
            tile2.lastGoodAt = System.currentTimeMillis();
            tile2.unreachableSince = 0L;
            tile2.authFailed = false;
            CameraPage.this.bindTile(tile2);
            if (CameraPage.this.detailKey == null || !CameraPage.this.detailKey.equals(tile2.key)) {
                return;
            }
            CameraPage.this.bindDetail(tile2);
        }

        @Override // app.control.launcher.CamFetcher.StreamListener
        public void onEnded(String str) {
            Handler handler = CameraPage.this.main;
            final Tile tile = this.val$t;
            final CamRecord camRecord = this.val$rec;
            handler.post(new Runnable() { // from class: app.control.launcher.CameraPage$4$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass4.this.lambda$onEnded$1(tile, camRecord);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onEnded$1(Tile tile, CamRecord camRecord) {
            Tile tile2 = (Tile) CameraPage.this.tiles.get(tile.key);
            if (tile2 == null || tile2.record != camRecord) {
                return;
            }
            tile2.stream = null;
            tile2.nextFetchAt = 0L;
            CameraPage.this.bindTile(tile2);
        }
    }

    private void startTileStream(Tile tile) {
        CamRecord camRecord = tile.record;
        tile.stream = CamFetcher.startStream(this.act, camRecord, new AnonymousClass4(tile, camRecord));
        bindTile(tile);
    }

    private void stopAllStreams() {
        for (Tile tile : this.tiles.values()) {
            if (tile.stream != null) {
                tile.stream.stop();
                tile.stream = null;
            }
        }
    }

    private void openDetail(String str) {
        Tile tile = this.tiles.get(str);
        if (tile == null) {
            return;
        }
        this.detailKey = str;
        this.detailIsProxy = tile.proxy;
        stopAllStreams();
        this.gridRoot.setVisibility(8);
        this.detailRoot.setVisibility(0);
        this.detailEdit.setVisibility(tile.proxy ? 8 : 0);
        this.detailRemove.setVisibility(tile.proxy ? 8 : 0);
        bindDetail(tile);
        if (!tile.proxy && tile.record != null && !tile.record.mjpegUrl().isEmpty()) {
            startTileStream(tile);
        } else if (tile.bitmap == null) {
            refreshDetailNow();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bindDetail(Tile tile) {
        String str;
        String str2;
        this.detailName.setText(tileName(tile));
        String str3 = "";
        if (tile.proxy) {
            this.detailAddr.setText("Shared by " + tile.phoneName + " · via the mesh");
        } else if (tile.record != null) {
            TextView textView = this.detailAddr;
            String str4 = tile.record.host;
            int i = tile.record.port;
            if (tile.record.vendor.isEmpty()) {
                str = "";
            } else {
                str = " · " + tile.record.vendor;
            }
            textView.setText(str4 + ":" + i + str);
        }
        if (tile.bitmap != null) {
            this.detailImage.setImageBitmap(tile.bitmap);
            if (tile.unreachableSince > 0) {
                this.detailImage.setColorFilter(-7829368);
                this.detailImage.setAlpha(0.55f);
            } else {
                this.detailImage.clearColorFilter();
                this.detailImage.setAlpha(1.0f);
            }
        } else {
            this.detailImage.setImageDrawable(null);
        }
        if (tile.authFailed) {
            str2 = "Check the username and password, then refresh.";
        } else if (tile.unreachableSince > 0) {
            str2 = "Unreachable since " + timeOf(tile.unreachableSince) + " — showing the last picture. Refresh to retry.";
        } else if (tile.stream != null) {
            if (tile.lastGoodAt > 0) {
                str3 = " · last frame " + timeOf(tile.lastGoodAt);
            }
            str2 = "Live view" + str3;
        } else if (tile.lastGoodAt > 0) {
            str2 = "Last picture " + timeOf(tile.lastGoodAt);
        } else {
            str2 = "No picture yet — refresh to fetch one.";
        }
        if (tile.proxy) {
            str2 = str2 + " · shared by " + tile.phoneName;
        }
        this.detailStatus.setText(str2);
    }

    private void refreshDetailNow() {
        Tile tile = this.detailKey == null ? null : this.tiles.get(this.detailKey);
        if (tile == null) {
            return;
        }
        tile.authFailed = false;
        tile.nextFetchAt = 0L;
        if (tile.stream != null) {
            return;
        }
        if (!tile.proxy) {
            if (tile.record == null || !tile.record.fetchable()) {
                return;
            }
            fetchTile(tile);
            return;
        }
        fetchProxiedTile(tile);
    }

    private void closeDetail() {
        this.detailKey = null;
        stopAllStreams();
        this.detailRoot.setVisibility(8);
        this.gridRoot.setVisibility(0);
        if (this.pageVisible) {
            startGridStreams();
        }
    }

    private void confirmRemoveDetail() {
        Tile tile = this.detailKey == null ? null : this.tiles.get(this.detailKey);
        if (tile == null || tile.proxy || tile.record == null) {
            return;
        }
        final CamRecord camRecord = tile.record;
        Ui.dialogBuilder(this.act).setTitle("Remove this camera?").setMessage("“" + camRecord.displayName() + "” will be removed from this phone. Its saved password goes with it.").setNegativeButton("Keep", (DialogInterface.OnClickListener) null).setPositiveButton("Remove", new DialogInterface.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda0
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                CameraPage.this.lambda$confirmRemoveDetail$10(camRecord, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmRemoveDetail$10(CamRecord camRecord, DialogInterface dialogInterface, int i) {
        try {
            CamStore.delete(this.act, camRecord.id);
            closeDetail();
            rebuildTiles();
        } catch (Exception e) {
            Toast.makeText(this.act, "Could not remove the camera.", 0).show();
        }
    }

    public List<CamRecord> ringCameras() {
        ArrayList arrayList = new ArrayList();
        try {
            arrayList.addAll(CamStore.list(this.act));
        } catch (Exception e) {
        }
        return arrayList;
    }

    public boolean openCameraById(String str) {
        if (str == null) {
            return false;
        }
        if (!this.tiles.containsKey(str)) {
            rebuildTiles();
        }
        if (!this.tiles.containsKey(str)) {
            return false;
        }
        openDetail(str);
        return true;
    }

    private void openScanDialog() {
        stopScan();
        this.scanResults.clear();
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setBackgroundColor(0);
        linearLayoutColumn.setPadding(Ui.dp(this.act, 16.0f), Ui.dp(this.act, 8.0f), Ui.dp(this.act, 16.0f), 0);
        final TextView textViewText = Ui.text(this.act, "Scanning this network…", 14.0f, Ui.DIM);
        linearLayoutColumn.addView(textViewText);
        ListView listView = new ListView(this.act);
        listView.setDivider(null);
        this.scanAdapter = new BaseAdapter() { // from class: app.control.launcher.CameraPage.5
            @Override // android.widget.Adapter
            public int getCount() {
                return CameraPage.this.scanResults.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i) {
                return CameraPage.this.scanResults.get(i);
            }

            @Override // android.widget.Adapter
            public long getItemId(int i) {
                return i;
            }

            @Override // android.widget.Adapter
            public View getView(int i, View view, ViewGroup viewGroup) {
                String str;
                CamDiscovery.Found found = (CamDiscovery.Found) CameraPage.this.scanResults.get(i);
                LinearLayout linearLayout = new LinearLayout(CameraPage.this.act);
                linearLayout.setOrientation(1);
                linearLayout.setPadding(Ui.dp(CameraPage.this.act, 12.0f), Ui.dp(CameraPage.this.act, 10.0f), Ui.dp(CameraPage.this.act, 12.0f), Ui.dp(CameraPage.this.act, 10.0f));
                linearLayout.setBackground(Ui.roundedStroke(CameraPage.this.act, Ui.SURFACE, 14.0f, Ui.LINE));
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
                layoutParams.setMargins(0, Ui.dp(CameraPage.this.act, 4.0f), 0, Ui.dp(CameraPage.this.act, 4.0f));
                linearLayout.setLayoutParams(layoutParams);
                Activity activity = CameraPage.this.act;
                String strDisplayName = found.displayName();
                if (found.vendor.isEmpty()) {
                    str = "";
                } else {
                    str = " · " + found.vendor;
                }
                linearLayout.addView(Ui.text(activity, strDisplayName + str, 16.0f, Ui.TEXT));
                linearLayout.addView(Ui.text(CameraPage.this.act, (found.confirmed() ? "Camera" : "Possible camera") + " · " + found.ip, 13.0f, Ui.DIM));
                return linearLayout;
            }
        };
        listView.setAdapter((ListAdapter) this.scanAdapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda5
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                CameraPage.this.lambda$openScanDialog$11(adapterView, view, i, j);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, Ui.dp(this.act, 300.0f));
        layoutParams.setMargins(0, Ui.dp(this.act, 8.0f), 0, 0);
        linearLayoutColumn.addView(listView, layoutParams);
        this.scanDialog = Ui.dialogBuilder(this.act).setTitle("Scan for cameras").setView(linearLayoutColumn).setNegativeButton("Stop", new DialogInterface.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda6
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                CameraPage.this.lambda$openScanDialog$12(dialogInterface, i);
            }
        }).setOnDismissListener(new DialogInterface.OnDismissListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda7
            @Override // android.content.DialogInterface.OnDismissListener
            public final void onDismiss(DialogInterface dialogInterface) {
                CameraPage.this.lambda$openScanDialog$13(dialogInterface);
            }
        }).show();
        this.scanner = new CamScanner(this.act, new CamScanner.Listener() { // from class: app.control.launcher.CameraPage.6
            @Override // app.control.launcher.CamScanner.Listener
            public void onFound(CamDiscovery.Found found) {
                boolean z;
                Iterator it = CameraPage.this.scanResults.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        z = false;
                        break;
                    } else if (((CamDiscovery.Found) it.next()).ip.equals(found.ip)) {
                        z = true;
                        break;
                    }
                }
                if (!z) {
                    CameraPage.this.scanResults.add(found);
                }
                CameraPage.this.scanAdapter.notifyDataSetChanged();
                textViewText.setText(CameraPage.this.scanResults.size() + " device" + (CameraPage.this.scanResults.size() == 1 ? "" : "s") + " found — tap one to add it");
            }

            @Override // app.control.launcher.CamScanner.Listener
            public void onDone(List<CamDiscovery.Found> list) {
                String str;
                CameraPage.this.scanAdapter.notifyDataSetChanged();
                TextView textView = textViewText;
                if (list.isEmpty()) {
                    str = "No cameras found on this network. Try Add manually, or check the camera is on the same Wi-Fi or hotspot.";
                } else {
                    str = list.size() + " device" + (list.size() == 1 ? "" : "s") + " found — tap one to add it";
                }
                textView.setText(str);
            }
        });
        this.scanner.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openScanDialog$11(AdapterView adapterView, View view, int i, long j) {
        CamDiscovery.Found found = this.scanResults.get(i);
        stopScan();
        if (this.scanDialog != null) {
            this.scanDialog.dismiss();
        }
        openEditDialog(null, found);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openScanDialog$12(DialogInterface dialogInterface, int i) {
        stopScan();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openScanDialog$13(DialogInterface dialogInterface) {
        stopScan();
    }

    private void stopScan() {
        if (this.scanner != null) {
            this.scanner.stop();
            this.scanner = null;
        }
    }

    private void openEditDialog(String str, CamDiscovery.Found found) {
        int i;
        String[] strArrUnsealCreds;
        int iIntValue;
        CamRecord camRecordById = str == null ? null : CamStore.byId(this.act, str);
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setBackgroundColor(0);
        linearLayoutColumn.setPadding(Ui.dp(this.act, 16.0f), Ui.dp(this.act, 8.0f), Ui.dp(this.act, 16.0f), 0);
        final EditText editTextInput = Ui.input(this.act, "Name, e.g. Front door");
        final EditText editTextInput2 = Ui.input(this.act, "Address, e.g. 192.168.1.20");
        final EditText editTextInput3 = Ui.input(this.act, "Port, e.g. 80");
        editTextInput3.setInputType(2);
        final EditText editTextInput4 = Ui.input(this.act, "Snapshot address, e.g. /snapshot.jpg");
        final EditText editTextInput5 = Ui.input(this.act, "Live view address (optional)");
        final EditText editTextInput6 = Ui.input(this.act, "Camera username");
        final EditText editTextInput7 = Ui.input(this.act, "Camera password");
        editTextInput7.setInputType(129);
        final Spinner spinner = new Spinner(this.act);
        int length = CamFeed.REFRESH_INTERVALS.length;
        String[] strArr = new String[length];
        for (int i2 = 0; i2 < length; i2++) {
            strArr[i2] = CamFeed.refreshLabel(CamFeed.REFRESH_INTERVALS[i2]);
        }
        spinner.setAdapter((SpinnerAdapter) new ArrayAdapter(this.act, android.R.layout.simple_spinner_dropdown_item, strArr));
        String str2 = "";
        final TextView textViewText = Ui.text(this.act, "", 13.0f, Ui.DIM);
        String[] strArr2 = {"", ""};
        if (camRecordById != null) {
            editTextInput.setText(camRecordById.name);
            editTextInput2.setText(camRecordById.host);
            editTextInput3.setText(String.valueOf(camRecordById.port));
            editTextInput4.setText(camRecordById.snapshotPath);
            editTextInput5.setText(camRecordById.mjpegPath);
            i = camRecordById.refreshSeconds;
            try {
                strArrUnsealCreds = CamStore.unsealCreds(camRecordById.credCipher);
            } catch (Exception e) {
                Toast.makeText(this.act, "The saved password could not be read — enter it again.", 1).show();
                strArrUnsealCreds = strArr2;
                i = i;
            }
        } else {
            if (found != null) {
                editTextInput.setText(found.name);
                editTextInput2.setText(found.ip);
                if (found.ports.isEmpty() || (iIntValue = found.ports.first().intValue()) == 554 || iIntValue == 443) {
                    iIntValue = 80;
                }
                editTextInput3.setText(String.valueOf(iIntValue));
                editTextInput4.setText("");
            } else {
                editTextInput3.setText("80");
            }
            i = 10;
            strArrUnsealCreds = strArr2;
        }
        editTextInput6.setText(strArrUnsealCreds[0]);
        editTextInput7.setText(strArrUnsealCreds[1]);
        for (int i3 = 0; i3 < CamFeed.REFRESH_INTERVALS.length; i3++) {
            if (CamFeed.REFRESH_INTERVALS[i3] == i) {
                spinner.setSelection(i3);
                break;
            }
        }
        List<String> list = found == null ? null : found.xaddrs;
        if (camRecordById != null) {
            str2 = camRecordById.vendor;
        } else if (found != null) {
            str2 = found.vendor;
        }
        linearLayoutColumn.addView(editTextInput);
        linearLayoutColumn.addView(editTextInput2);
        linearLayoutColumn.addView(editTextInput3);
        linearLayoutColumn.addView(editTextInput4);
        linearLayoutColumn.addView(editTextInput5);
        linearLayoutColumn.addView(editTextInput6);
        linearLayoutColumn.addView(editTextInput7);
        linearLayoutColumn.addView(spinner);
        linearLayoutColumn.addView(textViewText);
        final Button button = Ui.button(this.act, "Find the snapshot address", false);
        final String str3 = str2;
        final List<String> list2 = list;
        final String str4 = str2;
        final CamRecord camRecord = camRecordById;
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CameraPage.this.lambda$openEditDialog$14(editTextInput2, editTextInput3, textViewText, button, str3, list2, editTextInput6, editTextInput7, editTextInput4, editTextInput5, view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 8, 0, 0, this.act));
        linearLayoutColumn.addView(Ui.body(this.act, "The password is stored encrypted on this phone only. It is never sent anywhere except to this camera, and it never leaves in a profile backup."));
        Ui.dialogBuilder(this.act).setTitle(camRecord != null ? "Edit camera" : "Add a camera").setView(linearLayoutColumn).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Save", new DialogInterface.OnClickListener() { // from class: app.control.launcher.CameraPage$$ExternalSyntheticLambda2
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i4) {
                CameraPage.this.lambda$openEditDialog$15(editTextInput, editTextInput2, editTextInput3, editTextInput4, editTextInput5, editTextInput6, editTextInput7, camRecord, str4, spinner, dialogInterface, i4);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openEditDialog$14(EditText editText, EditText editText2, TextView textView, Button button, String str, List list, EditText editText3, EditText editText4, EditText editText5, EditText editText6, View view) {
        String strTrim = editText.getText().toString().trim();
        int portField = parsePortField(editText2.getText().toString().trim());
        if (!CamRecord.validHost(strTrim) || portField < 0) {
            textView.setText("Enter a valid address and port first.");
            return;
        }
        textView.setText("Looking for the snapshot address…");
        button.setEnabled(false);
        CamFetcher.resolveFeed(strTrim, portField, str, list, editText3.getText().toString(), editText4.getText().toString(), new AnonymousClass7(button, editText5, strTrim, portField, editText6, textView));
    }

    /* JADX INFO: renamed from: app.control.launcher.CameraPage$7, reason: invalid class name */
    class AnonymousClass7 implements CamFetcher.ResolveCallback {
        final /* synthetic */ Button val$findButton;
        final /* synthetic */ String val$host;
        final /* synthetic */ EditText val$mjpegField;
        final /* synthetic */ int val$p;
        final /* synthetic */ TextView val$resolveStatus;
        final /* synthetic */ EditText val$snapField;

        AnonymousClass7(Button button, EditText editText, String str, int i, EditText editText2, TextView textView) {
            this.val$findButton = button;
            this.val$snapField = editText;
            this.val$host = str;
            this.val$p = i;
            this.val$mjpegField = editText2;
            this.val$resolveStatus = textView;
        }

        @Override // app.control.launcher.CamFetcher.ResolveCallback
        public void onResolved(final CamFeed.Resolved resolved) {
            Handler handler = CameraPage.this.main;
            final Button button = this.val$findButton;
            final EditText editText = this.val$snapField;
            final String str = this.val$host;
            final int i = this.val$p;
            final EditText editText2 = this.val$mjpegField;
            final TextView textView = this.val$resolveStatus;
            handler.post(new Runnable() { // from class: app.control.launcher.CameraPage$7$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    CameraPage.AnonymousClass7.lambda$onResolved$0(button, editText, resolved, str, i, editText2, textView);
                }
            });
        }

        static /* synthetic */ void lambda$onResolved$0(Button button, EditText editText, CamFeed.Resolved resolved, String str, int i, EditText editText2, TextView textView) {
            button.setEnabled(true);
            editText.setText(CameraPage.toStoredPath(resolved.snapshotUrl, str, i));
            if (!resolved.mjpegUrl.isEmpty()) {
                editText2.setText(CameraPage.toStoredPath(resolved.mjpegUrl, str, i));
            }
            textView.setText("Found it" + (resolved.mjpegUrl.isEmpty() ? "" : " (live view too)") + " — save to keep it.");
        }

        @Override // app.control.launcher.CamFetcher.ResolveCallback
        public void onFailed(final String str, boolean z) {
            Handler handler = CameraPage.this.main;
            final Button button = this.val$findButton;
            final TextView textView = this.val$resolveStatus;
            handler.post(new Runnable() { // from class: app.control.launcher.CameraPage$7$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    CameraPage.AnonymousClass7.lambda$onFailed$1(button, textView, str);
                }
            });
        }

        static /* synthetic */ void lambda$onFailed$1(Button button, TextView textView, String str) {
            button.setEnabled(true);
            textView.setText(str);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openEditDialog$15(EditText editText, EditText editText2, EditText editText3, EditText editText4, EditText editText5, EditText editText6, EditText editText7, CamRecord camRecord, String str, Spinner spinner, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        String strTrim2 = editText2.getText().toString().trim();
        int portField = parsePortField(editText3.getText().toString().trim());
        String strTrim3 = editText4.getText().toString().trim();
        String strTrim4 = editText5.getText().toString().trim();
        String string = editText6.getText().toString();
        String string2 = editText7.getText().toString();
        if (!CamRecord.validHost(strTrim2) || portField < 0) {
            Toast.makeText(this.act, "Enter a valid address and port.", 1).show();
            return;
        }
        if (strTrim3.isEmpty()) {
            Toast.makeText(this.act, "Enter a snapshot address, or use “Find the snapshot address”.", 1).show();
            return;
        }
        if (string.contains(StringUtils.LF) || string2.contains(StringUtils.LF)) {
            Toast.makeText(this.act, "The username and password cannot contain line breaks.", 1).show();
            return;
        }
        if (camRecord == null) {
            camRecord = new CamRecord();
        }
        camRecord.name = strTrim;
        camRecord.host = strTrim2;
        camRecord.port = portField;
        camRecord.snapshotPath = strTrim3;
        camRecord.mjpegPath = strTrim4;
        camRecord.vendor = str;
        camRecord.refreshSeconds = CamFeed.REFRESH_INTERVALS[spinner.getSelectedItemPosition()];
        try {
            camRecord.credCipher = CamStore.sealCreds(string, string2);
            CamStore.save(this.act, camRecord);
            rebuildTiles();
            Tile tile = this.tiles.get(camRecord.id);
            if (tile != null) {
                tile.nextFetchAt = 0L;
                tile.authFailed = false;
                fetchTile(tile);
            }
            startGridStreams();
            Toast.makeText(this.act, "Camera saved.", 0).show();
        } catch (Exception e) {
            Toast.makeText(this.act, "Could not save the camera: " + e.getMessage(), 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String toStoredPath(String str, String str2, int i) {
        if (str == null) {
            return "";
        }
        CamHttp.Url url = CamHttp.parseUrl(str);
        return (url != null && url.host.equals(str2) && url.port == i) ? url.target : str;
    }

    private static int parsePortField(String str) {
        try {
            int i = Integer.parseInt(str.trim());
            if (i < 1 || i > 65535) {
                return -1;
            }
            return i;
        } catch (Exception e) {
            return -1;
        }
    }
}
