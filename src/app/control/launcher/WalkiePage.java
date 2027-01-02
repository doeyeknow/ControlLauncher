/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.ToneGenerator;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.p2p.WifiP2pConfig;
import android.net.wifi.p2p.WifiP2pDevice;
import android.net.wifi.p2p.WifiP2pDeviceList;
import android.net.wifi.p2p.WifiP2pInfo;
import android.net.wifi.p2p.WifiP2pManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumSet;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.crypto.signers.mldsa.MLDSAEngine;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONArray;
import org.json.JSONObject;

public class WalkiePage extends LinearLayout implements PagerLayout.PagerPage {
    private static final String BRIDGE_BODY = "Messages received on one road are passed live to the other roads connected right now — so a message sent on the mesh reaches people on the internet relay, and the other way around. A phone with data publishes mesh and Bluetooth messages to this channel on the relay as they arrive. Bridging is live only: nothing is stored for later, so a message that arrives while no phone has data stays within the mesh, and only new messages publish once a phone gains data. A relayed message is marked with the phone that relayed it — that phone vouches for delivery, not for who wrote it. Private channels are bridged only by phones holding the channel key. Turn it off and each road stays separate, as before.";
    private static final ExecutorService BRIDGE_POOL = Executors.newCachedThreadPool();
    private static final int LCD_BG = -4601437;
    private static final int LCD_INK = -14536676;
    private static final int LCD_INK_DIM = -12364742;
    private static final String LOW_DATA_BODY = "Sends text instead of audio. You talk, this phone transcribes your words on-device, and you check them before anything is sent. The other phone reads the text aloud in a synthetic voice profile you choose per contact — recognizable, but not their real voice. Transcription works fully offline once the speech model is downloaded.";
    private static final int MAX_BRIDGE_SPURT_ADPCM = 480000;
    private static final int MAX_BRIDGE_SPURT_PCM = 1920000;
    private static final String READ_ALOUD_BODY = "Every text this phone receives in a walkie channel is read aloud in the sender's voice profile — a synthetic voice you choose per contact, recognizable, but not their real voice. Never speaks while Quiet is on.";
    private static final int SAMPLE_RATE = 16000;
    private static final String SUBSCRIBE_BODY = "Keep listening to this channel over the internet relay, even when you're tuned elsewhere. Messages arrive in this channel's thread and are read aloud, just as if you were tuned here. The relay wakes this phone the moment a subscribed channel goes active — no polling while connected, so the phone sleeps between messages. Quiet silences the read-aloud, as always. The mesh and Bluetooth roads are not affected: they only ever hear the tuned channel.";
    public static volatile WalkiePage ringInstance;
    private final Activity act;
    private Switch autoReadSwitch;
    private TextView badgeText;
    private TextView bigNumber;
    private TextView bridgeState;
    private String bridgeStateFull;
    private Switch bridgeSwitch;
    private BtWalkie bt;
    private final AtomicBoolean btBridgeBusy;
    private Adpcm btDecoder;
    private Adpcm btEncoder;
    private final BtWalkie.Listener btListener;
    private boolean btLive;
    private final ByteArrayOutputStream btPending;
    private final ByteArrayOutputStream btSpurtAdpcm;
    private final Object btSpurtLock;
    private BridgeRule.Relayed btSpurtMeta;
    private String btSpurtMid;
    private boolean btSpurtOverflow;
    private String btSpurtTalker;
    private Button channelActionBtn;
    private int channelNumber;
    private Button channelsBtn;
    private EditText composer;
    private boolean downloadingModel;
    private WalkieMode.Mode effectiveMode;
    private HistoryAdapter historyAdapter;
    private Button historyButton;
    private final List<JSONObject> historyEntries;
    private String identity;
    private Button inviteBtn;
    private final AudioKeyAudio.Player joinPlayer;
    private boolean joinPlaying;
    private LanDiscovery lan;
    private volatile InetAddress lanFoundAddr;
    private volatile String lanFoundName;
    private volatile long lanFoundTs;
    private boolean lanHosting;
    private String lastBtPeer;
    private int lastMemberCount;
    private WalkieMode.Probe lastProbe;
    private long lastRttMs;
    private TextView lcdTicker;
    private final Map<String, Adpcm> liveDecoders;
    private volatile boolean livePlaying;
    private final ArrayBlockingQueue<byte[]> liveQueue;
    private Thread liveWriter;
    private final Set<String> localPlayedSpurtMids;
    private boolean lowDataRecording;
    private TextView lowDataStatus;
    private String lowDataStatusFull;
    private TextView membersText;
    private View menuPanelView;
    private MeshNet mesh;
    private final AtomicBoolean meshBridgeBusy;
    private boolean meshHost;
    private final MeshNet.Listener meshListener;
    private boolean meshLive;
    private final Object meshSpurtLock;
    private BridgeRule.Relayed meshSpurtMeta;
    private String meshSpurtMid;
    private boolean meshSpurtOverflow;
    private final ByteArrayOutputStream meshSpurtPcm;
    private String meshSpurtTalker;
    private Button messagesButton;
    private View messagesPanelView;
    private TextView modeText;
    private LinearLayout modelBlock;
    private Button modelButton;
    private ProgressBar modelProgress;
    private TextView modelStatus;
    private LinearLayout onAirBlock;
    private String onAirSig;
    private WifiP2pManager p2p;
    private WifiP2pManager.Channel p2pChannel;
    private BroadcastReceiver p2pReceiver;
    private boolean pageDead;
    private boolean pageVisible;
    private AlertDialog panelDialog;
    private LinearLayout panelHolder;
    private final List<WifiP2pDevice> peers;
    private LinearLayout playBlock;
    private TextView playCaption;
    private String playForIdentity;
    private Button playJoinButton;
    private ProgressBar playProgress;
    private AudioTrack playTrack;
    private final Runnable probeTick;
    private boolean probing;
    private View pttAnchor;
    private Button pttButton;
    private TextView readAloudStatus;
    private String readAloudStatusFull;
    private TextView readoutFreq;
    private TextView readoutLabel;
    private Thread recordThread;
    private AudioRecord recorder;
    private volatile boolean recording;
    private final AtomicBoolean relayBridgeBusy;
    private String relayChannelId;
    private int relayGen;
    private int relayPullInFlight379;
    private long relayErrUntil379;
    private byte[] relayKeyBytes;
    private boolean relayLiveActive;
    private String relayLiveChannel;
    private Adpcm relayLiveEncoder;
    private OpusLive380.Encoder relayOpusEncoder380;
    private final Map<String, OpusLive380.Decoder> liveOpusDecoders380 = new HashMap();
    private byte[] relayLiveKey;
    private final ByteArrayOutputStream relayLivePcm;
    private volatile boolean relayLivePostBusy;
    private int relayLivePostInFlight379;
    private final ArrayDeque<PendingLivePost> relayLivePostQueue;
    private int relayLiveSeq;
    private String relayLiveSpurtMid;
    private volatile boolean relayRunning;
    private boolean ringActive;
    private TextView roadText;
    private int scanChannel;
    private final Runnable scanStep;
    private boolean scanning;
    private final Set<String> seenCmids;
    private String sessionRoad;
    private View shownPanel;
    private JSONObject slot;
    private LowDataSpeaker speaker;
    private String spurtMid;
    private final ByteArrayOutputStream spurtPcm;
    private TextView statusText;
    private TextView subscribeState;
    private String subscribeStateFull;
    private Switch subscribeSwitch;
    private BroadcastReceiver subscriptionReceiver;
    private boolean suppressRetune;
    private TextView talkerText;
    private ThreadAdapter threadAdapter;
    private TextView threadEmptyHint;
    private final List<JSONObject> threadEntries;
    private ListView threadList;
    private ToneGenerator tones;
    private SpeechTranscriber transcriber;
    private volatile boolean transcribing;
    private TunerView tuner;
    private View tunerAnchor;
    private final Handler ui;
    private final Map<Long, byte[]> voiceCache;

    private static final class PendingLivePost {
        final String blob;
        final String channel;
        final String cmid;
        final JSONObject entry;
        final boolean finalChunk;
        final boolean otherRoadsCarried;
        final String spurtMid;
        long startedAt383;

        PendingLivePost(String str, String str2, String str3, String str4, boolean z, JSONObject jSONObject, boolean z2) {
            this.channel = str;
            this.spurtMid = str2;
            this.cmid = str3;
            this.blob = str4;
            this.finalChunk = z;
            this.entry = jSONObject;
            this.otherRoadsCarried = z2;
        }
    }

    public WalkiePage(Activity activity) {
        super(activity);
        this.onAirSig = "";
        this.playForIdentity = "";
        this.joinPlayer = new AudioKeyAudio.Player();
        this.threadEntries = new ArrayList();
        this.historyEntries = new ArrayList();
        this.ui = new Handler(Looper.getMainLooper());
        this.spurtPcm = new ByteArrayOutputStream();
        this.voiceCache = new HashMap();
        this.lowDataStatusFull = "";
        this.readAloudStatusFull = "";
        this.subscribeStateFull = "";
        this.effectiveMode = WalkieMode.Mode.VOICE;
        this.lastProbe = WalkieMode.Probe.NONE;
        this.lastBtPeer = "";
        this.peers = new ArrayList();
        this.relayChannelId = "";
        this.seenCmids = new HashSet();
        this.relayLivePcm = new ByteArrayOutputStream();
        this.relayLiveSpurtMid = "";
        this.relayLiveChannel = "";
        this.relayLivePostQueue = new ArrayDeque<>();
        this.liveQueue = new ArrayBlockingQueue<>(8);
        this.localPlayedSpurtMids = new LinkedHashSet();
        this.liveDecoders = new HashMap();
        this.bridgeStateFull = "";
        this.relayBridgeBusy = new AtomicBoolean();
        this.meshBridgeBusy = new AtomicBoolean();
        this.btBridgeBusy = new AtomicBoolean();
        this.meshSpurtLock = new Object();
        this.meshSpurtPcm = new ByteArrayOutputStream();
        this.meshSpurtTalker = "";
        this.meshSpurtMid = "";
        this.btSpurtLock = new Object();
        this.btSpurtAdpcm = new ByteArrayOutputStream();
        this.btSpurtTalker = "";
        this.btSpurtMid = "";
        this.spurtMid = "";
        this.scanStep = new Runnable() { // from class: app.control.launcher.WalkiePage.1
            @Override // java.lang.Runnable
            public void run() {
                if (WalkiePage.this.scanning) {
                    WalkiePage.this.scanChannel = (WalkiePage.this.scanChannel % 50) + 1;
                    WalkiePage.this.suppressRetune = true;
                    WalkiePage.this.tuner.tuneTo(WalkiePage.this.scanChannel, true);
                    WalkiePage.this.updateReadout(WalkiePage.this.scanChannel);
                    if (WalkiePage.this.channelHasRecentActivity(WalkiePage.this.scanChannel)) {
                        WalkiePage.this.statusText.setText("Scan paused — activity on channel " + WalkiePage.this.scanChannel + ".");
                        WalkiePage.this.suppressRetune = false;
                        if (WalkiePage.this.scanChannel != WalkiePage.this.channelNumber) {
                            WalkiePage.this.bindChannel(WalkiePage.this.scanChannel);
                        }
                        WalkiePage.this.ui.postDelayed(this, NotifyPolicy.TALKING_REFRESH_MS);
                        return;
                    }
                    WalkiePage.this.ui.postDelayed(this, 1100L);
                }
            }
        };
        this.probeTick = new Runnable() { // from class: app.control.launcher.WalkiePage.4
            @Override // java.lang.Runnable
            public void run() {
                WalkiePage.this.maybeProbe();
                WalkiePage.this.refreshOnAir();
                WalkiePage.this.ui.postDelayed(this, 60000L);
            }
        };
        this.sessionRoad = "Nearby mesh";
        this.btPending = new ByteArrayOutputStream();
        this.meshListener = new AnonymousClass8();
        this.btListener = new AnonymousClass13();
        this.act = activity;
        ringInstance = this;
        setOrientation(1);
        setBackgroundColor(0);
        this.tones = new ToneGenerator(3, 60);
        this.transcriber = new SpeechTranscriber();
        this.speaker = new LowDataSpeaker(activity);
        this.channelNumber = Prefs.get(this.act).getInt("last_channel_number", 1);
        this.effectiveMode = WalkieMode.decide(modeChoice(), WalkieMode.Mode.VOICE, false, WalkieMode.Probe.NONE, 0L);
        buildUi();
        retune(this.channelNumber);
        this.tuner.tuneTo(this.channelNumber, false);
        startRelayLoop();
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageShown() {
        this.pageVisible = true;
        int i = Prefs.get(this.act).getInt("last_channel_number", this.channelNumber);
        if (i != this.channelNumber) {
            this.tuner.tuneTo(i, false);
            retune(i);
        } else if (!Profile.slotIdentity(Profile.slot(this.act, this.channelNumber)).equals(this.identity)) {
            bindChannel(this.channelNumber);
        } else {
            updateReadout(this.channelNumber);
            refreshChannelAction();
            refreshPlayBlock();
        }
        registerP2pReceiver();
        registerSubscriptionReceiver();
        refreshModeSection();
        refreshSubscriptionSection();
        refreshBridgeSection();
        refreshChannelsButton();
        refreshFaceIndicators();
        refreshOnAir();
        autoRoads();
        refreshModeLine();
        reloadThread();
        bridgePendingRelayEntries();
        maybeProbe();
        this.ui.removeCallbacks(this.probeTick);
        this.ui.postDelayed(this.probeTick, 60000L);
        SubscriptionService.setForegroundChannel(this.relayChannelId);
        MessageNotifier.setVisibleWalkieChannel(this.channelNumber);
        SubscriptionService.reconcile(this.act);
        restartRelayLoop();
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageHidden() {
        this.pageVisible = false;
        if (!this.ringActive) {
            SubscriptionService.setForegroundChannel("");
            MessageNotifier.setVisibleWalkieChannel(0);
            unregisterReceivers();
        }
        stopJoinPlay();
        this.ui.removeCallbacks(this.probeTick);
    }

    private void unregisterReceivers() {
        if (this.p2pReceiver != null) {
            try {
                this.act.unregisterReceiver(this.p2pReceiver);
            } catch (Exception e) {
            }
            this.p2pReceiver = null;
        }
        if (this.subscriptionReceiver != null) {
            try {
                this.act.unregisterReceiver(this.subscriptionReceiver);
            } catch (Exception e2) {
            }
            this.subscriptionReceiver = null;
        }
    }

    public int currentChannelNumber() {
        return this.channelNumber;
    }

    public boolean isRingTalking() {
        return this.recording;
    }

    public void setRingActive(boolean z) {
        if (this.ringActive == z) {
            return;
        }
        this.ringActive = z;
        if (z) {
            registerP2pReceiver();
            registerSubscriptionReceiver();
            SubscriptionService.setForegroundChannel(this.relayChannelId);
            MessageNotifier.setVisibleWalkieChannel(this.channelNumber);
            SubscriptionService.reconcile(this.act);
            autoRoads();
            restartRelayLoop();
            return;
        }
        if (!this.pageVisible) {
            if (this.recording) {
                stopSpurt();
            }
            SubscriptionService.setForegroundChannel("");
            MessageNotifier.setVisibleWalkieChannel(0);
            unregisterReceivers();
        }
    }

    public void pressRingPtt() {
        if (lowDataOn()) {
            startLowDataSpurt();
        } else {
            startSpurt();
        }
    }

    public void releaseRingPtt() {
        stopSpurt();
    }

    private void registerSubscriptionReceiver() {
        if (this.subscriptionReceiver != null) {
            return;
        }
        this.subscriptionReceiver = new BroadcastReceiver() { // from class: app.control.launcher.WalkiePage.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                if (intent == null) {
                    return;
                }
                String action = intent.getAction();
                if (SubscriptionService.ACTION_MESSAGE.equals(action)) {
                    String stringExtra = intent.getStringExtra(SubscriptionService.EXTRA_IDENTITY);
                    if (stringExtra != null && stringExtra.equals(WalkiePage.this.identity)) {
                        WalkiePage.this.reloadThread();
                        WalkiePage.this.bridgePendingRelayEntries();
                    }
                    WalkiePage.this.refreshChannelsButton();
                    return;
                }
                if (SubscriptionService.ACTION_STATE.equals(action)) {
                    WalkiePage.this.refreshSubscriptionSection();
                }
            }
        };
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(SubscriptionService.ACTION_MESSAGE);
        intentFilter.addAction(SubscriptionService.ACTION_STATE);
        if (Build.VERSION.SDK_INT >= 33) {
            this.act.registerReceiver(this.subscriptionReceiver, intentFilter, 4);
        } else {
            this.act.registerReceiver(this.subscriptionReceiver, intentFilter);
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageDestroy() {
        if (ringInstance == this) {
            ringInstance = null;
        }
        this.pageDead = true;
        this.pageVisible = false;
        SubscriptionService.setForegroundChannel("");
        MessageNotifier.setVisibleWalkieChannel(0);
        MessageNotifier.clearTalking(this.act);
        this.ui.removeCallbacks(this.probeTick);
        stopJoinPlay();
        this.relayRunning = false;
        this.relayGen++;
        stopLocalSessions();
        if (this.lan != null) {
            this.lan.stop();
        }
        if (this.tones != null) {
            this.tones.release();
        }
        if (this.transcriber != null) {
            this.transcriber.shutdown();
        }
        if (this.speaker != null) {
            this.speaker.shutdown();
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public boolean ownsHorizontalGesture(float f, float f2) {
        return inside(this.tunerAnchor, f, f2) || inside(this.pttAnchor, f, f2);
    }

    private boolean inside(View view, float f, float f2) {
        if (view == null) {
            return false;
        }
        int[] iArr = new int[2];
        int[] iArr2 = new int[2];
        getLocationOnScreen(iArr);
        view.getLocationOnScreen(iArr2);
        float f3 = iArr2[0] - iArr[0];
        float f4 = iArr2[1] - iArr[1];
        if (f < f3 || f >= f3 + view.getWidth() || f2 < f4 || f2 >= f4 + view.getHeight()) {
            return false;
        }
        return true;
    }

    private Button compactButton(String str) {
        Button buttonSmallButton = Ui.smallButton(this.act, str);
        buttonSmallButton.setMinHeight(Ui.dp(this.act, 32.0f));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.setMargins(0, 0, Ui.dp(this.act, 6.0f), 0);
        buttonSmallButton.setLayoutParams(layoutParams);
        return CustomIcons291.decorateWalkieButton(buttonSmallButton);
    }

    private LinearLayout switchRow(Switch r7, TextView textView) {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.addView(r7, new LinearLayout.LayoutParams(-1, -2));
        textView.setSingleLine(false);
        textView.setEllipsize(null);
        textView.setPadding(0, Ui.dp(this.act, 2.0f), 0, Ui.dp(this.act, 6.0f));
        linearLayoutColumn.addView(textView, new LinearLayout.LayoutParams(-1, -2));
        return linearLayoutColumn;
    }

    private void showSwitchInfo(String str, String str2, String str3) {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setPadding(Ui.dp(this.act, 12.0f), Ui.dp(this.act, 8.0f), Ui.dp(this.act, 12.0f), Ui.dp(this.act, 8.0f));
        linearLayoutColumn.addView(Ui.body(this.act, str2));
        if (str3 != null && !str3.isEmpty()) {
            linearLayoutColumn.addView(Ui.text(this.act, str3, 13.0f, Ui.TEXT), Ui.wrap(0, 10, 0, 0, this.act));
        }
        ScrollView scrollView = new ScrollView(this.act);
        scrollView.addView(linearLayoutColumn);
        CustomIcons291.decorateWalkieDialog292(Ui.dialogBuilder(this.act).setTitle(str).setView(scrollView).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show());
    }

    private void showPanelDialog(String str, View view, boolean z) {
        View view2;
        closePanelDialog();
        CustomIcons291.decorateWalkieButtonsIn292(view);
        if (view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
        if (!z) {
            view2 = view;
        } else {
            LinearLayout linearLayoutColumn = Ui.column(this.act);
            linearLayoutColumn.setPadding(Ui.dp(this.act, 12.0f), Ui.dp(this.act, 4.0f), Ui.dp(this.act, 12.0f), Ui.dp(this.act, 8.0f));
            linearLayoutColumn.addView(view);
            ScrollView scrollView = new ScrollView(this.act);
            scrollView.addView(linearLayoutColumn);
            view2 = scrollView;
        }
        this.shownPanel = view;
        AlertDialog alertDialogShow = Ui.dialogBuilder(this.act).setTitle(str).setView(view2).setPositiveButton("Close", (DialogInterface.OnClickListener) null).setOnDismissListener(new DialogInterface.OnDismissListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda39
            @Override // android.content.DialogInterface.OnDismissListener
            public final void onDismiss(DialogInterface dialogInterface) {
                WalkiePage.this.lambda$showPanelDialog$0(dialogInterface);
            }
        }).show();
        this.panelDialog = alertDialogShow;
        CustomIcons291.decorateWalkieDialog292(alertDialogShow);
        if (!z && this.panelDialog.getWindow() != null) {
            this.panelDialog.getWindow().setSoftInputMode(16);
        }
        if (view == this.messagesPanelView) {
            refreshThreadBottomPadding();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showPanelDialog$0(DialogInterface dialogInterface) {
        returnPanel();
    }

    private void returnPanel() {
        if (this.shownPanel != null && this.panelHolder != null) {
            if (this.shownPanel.getParent() instanceof ViewGroup) {
                ((ViewGroup) this.shownPanel.getParent()).removeView(this.shownPanel);
            }
            this.panelHolder.addView(this.shownPanel);
            this.shownPanel = null;
        }
        this.panelDialog = null;
    }

    private void closePanelDialog() {
        if (this.panelDialog != null) {
            AlertDialog alertDialog = this.panelDialog;
            this.panelDialog = null;
            alertDialog.dismiss();
        }
    }

    private void buildUi() {
        int iDp = Ui.dp(this.act, 16.0f);
        setPadding(iDp, Ui.dp(this.act, 8.0f), iDp, Ui.dp(this.act, 4.0f));
        this.playBlock = Ui.column(this.act);
        this.playBlock.setGravity(1);
        this.playBlock.setBackgroundColor(Ui.SURFACE);
        this.playBlock.setPadding(iDp, Ui.dp(this.act, 8.0f), iDp, Ui.dp(this.act, 8.0f));
        this.playJoinButton = Ui.button(this.act, "Play join sound", true);
        this.playJoinButton.setMinHeight(Ui.dp(this.act, 36.0f));
        this.playJoinButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda27
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$buildUi$1(view);
            }
        });
        this.playBlock.addView(this.playJoinButton);
        this.playProgress = new ProgressBar(this.act, null, android.R.attr.progressBarStyleHorizontal);
        this.playProgress.setMax(1000);
        this.playProgress.setProgress(0);
        this.playProgress.setVisibility(8);
        this.playBlock.addView(this.playProgress, new LinearLayout.LayoutParams(-1, -2));
        this.playCaption = Ui.text(this.act, "", 11.0f, Ui.DIM);
        this.playCaption.setGravity(17);
        this.playBlock.addView(this.playCaption, Ui.wrap(0, 6, 0, 0, this.act));
        this.playBlock.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda28
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$buildUi$2(view);
            }
        });
        this.playBlock.setVisibility(8);
        LinearLayout linearLayoutRow = Ui.row(this.act);
        linearLayoutRow.addView(Ui.text(this.act, "WALKIE-TALKIE", 13.0f, Ui.DIM), new LinearLayout.LayoutParams(0, -2, 1.0f));
        addView(linearLayoutRow);
        LinearLayout linearLayout = new LinearLayout(this.act);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(Ui.roundedStroke(this.act, Ui.SURFACE, 18.0f, Ui.LINE));
        linearLayout.setPadding(iDp, Ui.dp(this.act, 10.0f), iDp, Ui.dp(this.act, 10.0f));
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setBackground(Ui.roundedStroke(this.act, LCD_BG, 12.0f, LCD_INK_DIM));
        linearLayoutColumn.setPadding(iDp, Ui.dp(this.act, 6.0f), iDp, Ui.dp(this.act, 6.0f));
        LinearLayout linearLayoutRow2 = Ui.row(this.act);
        this.bigNumber = Ui.text(this.act, "1", 34.0f, LCD_INK);
        Ui.display(this.bigNumber);
        linearLayoutRow2.addView(this.bigNumber);
        LinearLayout linearLayoutColumn2 = Ui.column(this.act);
        linearLayoutColumn2.setBackgroundColor(0);
        linearLayoutColumn2.setPadding(Ui.dp(this.act, 10.0f), 0, 0, 0);
        this.readoutFreq = Ui.text(this.act, "", 15.0f, LCD_INK);
        this.readoutFreq.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn2.addView(this.readoutFreq);
        this.readoutLabel = Ui.text(this.act, "", 14.0f, LCD_INK);
        this.readoutLabel.setSingleLine(true);
        this.readoutLabel.setTypeface(Typeface.MONOSPACE);
        this.readoutLabel.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutColumn2.addView(this.readoutLabel);
        linearLayoutRow2.addView(linearLayoutColumn2);
        linearLayoutColumn.addView(linearLayoutRow2);
        LinearLayout linearLayoutRow3 = Ui.row(this.act);
        this.roadText = Ui.text(this.act, "", 12.0f, LCD_INK_DIM);
        this.roadText.setTypeface(Typeface.MONOSPACE);
        this.roadText.setSingleLine(true);
        this.roadText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutRow3.addView(this.roadText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.modeText = Ui.text(this.act, "", 12.0f, LCD_INK);
        this.modeText.setSingleLine(true);
        this.modeText.setPadding(Ui.dp(this.act, 8.0f), 0, 0, 0);
        linearLayoutRow3.addView(this.modeText);
        this.badgeText = Ui.text(this.act, "", 12.0f, LCD_INK);
        this.badgeText.setSingleLine(true);
        this.badgeText.setPadding(Ui.dp(this.act, 8.0f), 0, 0, 0);
        this.badgeText.setVisibility(8);
        linearLayoutRow3.addView(this.badgeText);
        linearLayoutColumn.addView(linearLayoutRow3, Ui.wrap(0, 2, 0, 0, this.act));
        this.lcdTicker = Ui.text(this.act, WalkieLcd.EMPTY_TICKER, 12.0f, LCD_INK);
        this.lcdTicker.setTypeface(Typeface.MONOSPACE);
        this.lcdTicker.setSingleLine(true);
        this.lcdTicker.setMarqueeRepeatLimit(-1);
        this.lcdTicker.setFocusable(false);
        this.lcdTicker.setFocusableInTouchMode(false);
        linearLayoutColumn.addView(this.lcdTicker, Ui.wrap(0, 4, 0, 0, this.act));
        linearLayoutColumn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda29
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$buildUi$3(view);
            }
        });
        linearLayout.addView(linearLayoutColumn);
        FrameLayout frameLayout = new FrameLayout(this.act);
        frameLayout.setMinimumHeight(Ui.dp(this.act, 170.0f));
        frameLayout.addView(new SpeakerGrilleView(this.act), new FrameLayout.LayoutParams(-1, -1));
        this.tuner = new TunerView(this.act);
        this.tuner.setOnTuneListener(new TunerView.OnTuneListener() { // from class: app.control.launcher.WalkiePage.3
            @Override // app.control.launcher.TunerView.OnTuneListener
            public void onPreview(int i) {
                WalkiePage.this.updateReadout(i);
            }

            @Override // app.control.launcher.TunerView.OnTuneListener
            public void onSettled(int i) {
                if (WalkiePage.this.suppressRetune) {
                    WalkiePage.this.updateReadout(i);
                    return;
                }
                WalkiePage.this.stopScan();
                if (i != WalkiePage.this.channelNumber) {
                    WalkiePage.this.bindChannel(i);
                }
            }
        });
        this.tunerAnchor = this.tuner;
        frameLayout.addView(this.tuner, new FrameLayout.LayoutParams(-1, -1));
        this.pttButton = new Button(this.act);
        this.pttAnchor = this.pttButton;
        this.pttButton.setText("HOLD TO\nTALK");
        this.pttButton.setTextSize(16.0f);
        this.pttButton.setTypeface(Typeface.MONOSPACE, 1);
        this.pttButton.setLetterSpacing(0.12f);
        this.pttButton.setTextColor(Ui.ACCENT);
        this.pttButton.setBackground(pttDrawable(false));
        int iDp2 = Ui.dp(this.act, 128.0f);
        frameLayout.addView(this.pttButton, new FrameLayout.LayoutParams(iDp2, iDp2, 17));
        this.pttButton.setOnTouchListener(new View.OnTouchListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda30
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return WalkiePage.this.lambda$buildUi$4(view, motionEvent);
            }
        });
        Button buttonCompactButton = compactButton("CH −");
        buttonCompactButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda31
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$buildUi$5(view);
            }
        });
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2, 8388691);
        layoutParams.setMargins(0, 0, 0, Ui.dp(this.act, 2.0f));
        frameLayout.addView(buttonCompactButton, layoutParams);
        Button buttonCompactButton2 = compactButton("CH +");
        buttonCompactButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$buildUi$6(view);
            }
        });
        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-2, -2, 8388693);
        layoutParams2.setMargins(0, 0, 0, Ui.dp(this.act, 2.0f));
        frameLayout.addView(buttonCompactButton2, layoutParams2);
        linearLayout.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.statusText = Ui.text(this.act, "", 12.0f, Ui.DIM);
        this.statusText.setSingleLine(true);
        this.statusText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(this.statusText, Ui.wrap(0, 6, 0, 0, this.act));
        this.talkerText = Ui.text(this.act, "", 12.0f, Ui.ACCENT);
        this.talkerText.setSingleLine(true);
        this.talkerText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(this.talkerText);
        this.membersText = Ui.text(this.act, "", 12.0f, Ui.DIM);
        this.membersText.setSingleLine(true);
        this.membersText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(this.membersText);
        this.onAirBlock = Ui.column(this.act);
        this.onAirBlock.setBackgroundColor(0);
        this.onAirBlock.setVisibility(8);
        linearLayout.addView(this.onAirBlock, Ui.wrap(0, 6, 0, 0, this.act));
        addView(linearLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        LinearLayout linearLayoutRow4 = Ui.row(this.act);
        this.messagesButton = compactButton("Messages");
        this.messagesButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda33
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$buildUi$7(view);
            }
        });
        linearLayoutRow4.addView(this.messagesButton);
        Button buttonCompactButton3 = compactButton("Menu");
        buttonCompactButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda34
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$buildUi$8(view);
            }
        });
        linearLayoutRow4.addView(buttonCompactButton3);
        addView(linearLayoutRow4, Ui.wrap(0, 6, 0, 0, this.act));
        this.panelHolder = Ui.column(this.act);
        this.panelHolder.setVisibility(8);
        this.messagesPanelView = messagesPanel();
        this.menuPanelView = menuPanel();
        this.panelHolder.addView(this.messagesPanelView);
        this.panelHolder.addView(this.menuPanelView);
        addView(this.panelHolder);
        CustomIcons291.decorateWalkieButtonsIn292(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildUi$1(View view) {
        onPlayJoinTapped();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildUi$2(View view) {
        onPlayJoinTapped();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildUi$3(View view) {
        directTuneDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$buildUi$4(View view, MotionEvent motionEvent) {
        if (motionEvent.getAction() == 0) {
            if (lowDataOn()) {
                startLowDataSpurt();
            } else {
                startSpurt();
            }
        }
        if (motionEvent.getAction() == 1 || motionEvent.getAction() == 3) {
            stopSpurt();
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildUi$5(View view) {
        step(-1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildUi$6(View view) {
        step(1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildUi$7(View view) {
        showPanelDialog("Channel " + this.channelNumber + " messages", this.messagesPanelView, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildUi$8(View view) {
        showPanelDialog("Radio menu", this.menuPanelView, true);
    }

    private View messagesPanel() {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setLayoutParams(new LinearLayout.LayoutParams(-1, Ui.dp(this.act, 480.0f)));
        FrameLayout frameLayout = new FrameLayout(this.act);
        this.threadList = new ListView(this.act);
        this.threadList.setDivider(null);
        this.threadList.setClipToPadding(false);
        this.threadAdapter = new ThreadAdapter();
        this.historyAdapter = new HistoryAdapter();
        this.threadList.setAdapter((ListAdapter) this.threadAdapter);
        this.threadList.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda43
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                WalkiePage.this.lambda$messagesPanel$9(adapterView, view, i, j);
            }
        });
        this.threadList.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda44
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return WalkiePage.this.lambda$messagesPanel$10(adapterView, view, i, j);
            }
        });
        frameLayout.addView(this.threadList, new FrameLayout.LayoutParams(-1, -1));
        this.threadEmptyHint = Ui.text(this.act, "Nothing unplayed here. Messages you have heard are in History.", 13.0f, Ui.DIM);
        this.threadEmptyHint.setVisibility(8);
        frameLayout.addView(this.threadEmptyHint, new FrameLayout.LayoutParams(-2, -2, 8388659));
        frameLayout.addView(this.playBlock, new FrameLayout.LayoutParams(-1, -2, 80));
        linearLayoutColumn.addView(frameLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        LinearLayout linearLayoutRow = Ui.row(this.act);
        this.historyButton = compactButton("History");
        this.historyButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda45
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$messagesPanel$11(view);
            }
        });
        linearLayoutRow.addView(this.historyButton);
        this.composer = Ui.input(this.act, "Text this channel…");
        this.composer.setPadding(Ui.dp(this.act, 12.0f), Ui.dp(this.act, 8.0f), Ui.dp(this.act, 12.0f), Ui.dp(this.act, 8.0f));
        linearLayoutRow.addView(this.composer, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = Ui.button(this.act, "Send", true);
        button.setMinHeight(Ui.dp(this.act, 38.0f));
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda46
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$messagesPanel$12(view);
            }
        });
        linearLayoutRow.addView(button);
        linearLayoutColumn.addView(linearLayoutRow, Ui.wrap(0, 2, 0, 0, this.act));
        return linearLayoutColumn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$messagesPanel$9(AdapterView adapterView, View view, int i, long j) {
        JSONObject jSONObject = this.threadEntries.get(i);
        if (WalkieMode.STORE_VOICE.equals(jSONObject.optString("kind"))) {
            playEntry(jSONObject);
        } else if (!jSONObject.optBoolean("mine")) {
            replayEntry(jSONObject);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$messagesPanel$10(AdapterView adapterView, View view, int i, long j) {
        showEntryMenu(view, this.threadEntries.get(i));
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$messagesPanel$11(View view) {
        showHistoryDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$messagesPanel$12(View view) {
        String strTrim = this.composer.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        this.composer.setText("");
        sendChannelText(strTrim);
    }

    private View menuPanel() {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setBackgroundColor(0);
        LinearLayout linearLayoutRow = Ui.row(this.act);
        this.channelsBtn = compactButton("Channels");
        this.channelsBtn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$menuPanel$13(view);
            }
        });
        linearLayoutRow.addView(this.channelsBtn);
        Button buttonCompactButton = compactButton("Channel settings");
        buttonCompactButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$menuPanel$14(view);
            }
        });
        linearLayoutRow.addView(buttonCompactButton);
        linearLayoutColumn.addView(linearLayoutRow);
        LinearLayout linearLayoutRow2 = Ui.row(this.act);
        this.inviteBtn = compactButton("Invite");
        this.inviteBtn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda19
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$menuPanel$15(view);
            }
        });
        linearLayoutRow2.addView(this.inviteBtn);
        Button buttonCompactButton2 = compactButton("Listen for invite");
        buttonCompactButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda20
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$menuPanel$16(view);
            }
        });
        linearLayoutRow2.addView(buttonCompactButton2);
        linearLayoutColumn.addView(linearLayoutRow2, Ui.wrap(0, 2, 0, 0, this.act));
        linearLayoutColumn.addView(modeSection());
        linearLayoutColumn.addView(readAloudSection());
        refreshChannelAction();
        return linearLayoutColumn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$menuPanel$13(View view) {
        this.act.startActivity(new Intent(this.act, (Class<?>) ChannelsActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$menuPanel$14(View view) {
        showChannelSettings();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$menuPanel$15(View view) {
        invite();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$menuPanel$16(View view) {
        if (this.act instanceof MainActivity) {
            this.act.startActivityForResult(AudioKeyListenActivity.channelIntent(this.act), MainActivity.REQ_WALKIE_LISTEN);
        } else {
            this.act.startActivity(new Intent(this.act, (Class<?>) ChannelsActivity.class));
        }
    }

    public String lcdRoadLine() {
        return this.roadText == null ? "" : this.roadText.getText().toString();
    }

    public String lcdModeLine() {
        return this.modeText == null ? "" : this.modeText.getText().toString();
    }

    public String lcdBadgeLine() {
        return this.badgeText == null ? "" : this.badgeText.getText().toString();
    }

    public String lcdTickerText() {
        return WalkieLiveFix.tickerText(this, this.lcdTicker == null ? "" : this.lcdTicker.getText().toString());
    }

    public boolean lcdTickerScroll() {
        return this.lcdTicker != null && this.lcdTicker.isSelected();
    }

    public void showRingChannelSettings(int i) {
        if (i >= 1 && i != this.channelNumber) {
            tuneToChannel(i);
        }
        showChannelSettings();
    }

    // ---- 3.381 walkie channel submenu ----
    // Selecting a channel in the ring enters this
    // submenu (module walkie_channel_submenu).
    // Every item rides existing roads: tune/private
    // variant, presence, channel thread as board,
    // chat/join-sound invite, subscription, mute,
    // history, channel settings.

    public List<RingItems.Item> channelSubmenuItems381(
            final int encoded) {
        final int slot = PrivateWalkie271.decodeSlot(encoded);
        ArrayList<RingItems.Item> out = new ArrayList<>();
        if (slot < 1 || slot > 50) return out;
        if (slot != this.channelNumber
                || PrivateWalkie271.shouldTune(
                        this.act, encoded, this.channelNumber)) {
            tuneToChannel(encoded);
        }
        JSONObject slotObj = Profile.slot(this.act, slot);
        boolean privSlot = "private".equals(
                slotObj.optString("mode"));
        boolean tunedPublic = !privSlot
                || PrivateWalkie271.publicOverrideSlot() == slot;
        String label = slotObj.optString("label", "");
        String chanName = "Channel " + slot
                + (label.isEmpty() ? "" : " — " + label);
        int[] lc = listenerCounts381(slot);
        boolean subscribed = ChannelSubscriptions
                .isSubscribed(this.act, slot);
        boolean muted = WalkieChannel381.isMuted(this.act, slot);

        RingItems.Item talk = RingItems.Item.glyph(
                "Talk", 2, RingItems.Action.runnable(
                        new Runnable() {
                            @Override public void run() {
                                Toast.makeText(WalkiePage.this.act,
                                        "Hold the PTT button to talk on channel "
                                                + slot,
                                        Toast.LENGTH_SHORT).show();
                            }
                        }));
        talk.detail = chanName + " · "
                + (tunedPublic ? "public/open" : "private")
                + " · hold PTT";
        out.add(talk);

        // 3.382 lock/unlock this channel.
        if (WalkieLock382.moduleOn(this.act)) {
            final boolean locked382 =
                    WalkieLock382.isLocked(
                            this.act, encoded);
            RingItems.Item lock382 =
                    RingItems.Item.glyph(
                            locked382
                                    ? "Unlock channel"
                                    : "Lock channel",
                            11,
                            RingItems.Action.runnable(
                                    new Runnable() {
                                        @Override
                                        public void run() {
                                            int now =
                                                    WalkieLock382
                                                            .toggle(
                                                                    WalkiePage.this.act,
                                                                    encoded);
                                            Toast.makeText(
                                                    WalkiePage.this.act,
                                                    now != 0
                                                            ? "Locked to channel "
                                                                    + slot
                                                            : "Unlocked channel "
                                                                    + slot,
                                                    Toast.LENGTH_SHORT)
                                                    .show();
                                        }
                                    }));
            lock382.detail = locked382
                    ? "Swipe number or select to unlock tuning"
                    : "Swipe over channel number, or select, to lock tuning";
            out.add(lock382);
        }

        final String switchLabel = !privSlot
                ? "Make private"
                : tunedPublic ? "Switch to private"
                        : "Switch to public";
        RingItems.Item sw = RingItems.Item.glyph(
                switchLabel, 11, RingItems.Action.runnable(
                        new Runnable() {
                            @Override public void run() {
                                switchPrivatePublic381(slot);
                            }
                        }));
        sw.detail = !privSlot
                ? "Generate a channel key; only key holders join"
                : tunedPublic
                        ? "Tune the private variant of this slot"
                        : "Tune the public twin; private channel kept";
        out.add(sw);

        RingItems.Item listeners = RingItems.Item.glyph(
                "Listeners · " + (lc[0] + lc[1]), 19,
                RingItems.Action.runnable(new Runnable() {
                    @Override public void run() {
                        showListeners381(slot);
                    }
                }));
        listeners.detail = lc[0] + " tuned · " + lc[1]
                + " background";
        out.add(listeners);

        RingItems.Item board = RingItems.Item.glyph(
                "Message board", 18,
                RingItems.Action.runnable(new Runnable() {
                    @Override public void run() {
                        showBoard381(slot);
                    }
                }));
        board.detail = tunedPublic
                ? "Channel thread posts; open channel, not encrypted"
                : "Channel thread posts; sealed with channel key";
        out.add(board);

        RingItems.Item inviteItem = RingItems.Item.glyph(
                "Invite", 23, RingItems.Action.runnable(
                        new Runnable() {
                            @Override public void run() {
                                showInvite381(slot);
                            }
                        }));
        inviteItem.detail = privSlot
                ? "Contact invite, join sound, or share text"
                : "Share this open channel";
        out.add(inviteItem);

        RingItems.Item sub = RingItems.Item.glyph(
                subscribed ? "Unsubscribe" : "Subscribe", 7,
                RingItems.Action.runnable(new Runnable() {
                    @Override public void run() {
                        boolean now = ChannelSubscriptions
                                .isSubscribed(
                                        WalkiePage.this.act, slot);
                        onSubscribeToggled(!now);
                        Toast.makeText(WalkiePage.this.act,
                                !now ? "Listening to channel "
                                                + slot
                                                + " in the background"
                                        : "Stopped background listening on channel "
                                                + slot,
                                Toast.LENGTH_SHORT).show();
                    }
                }));
        sub.detail = subscribed
                ? "Background listening on; tap to stop"
                : "Hear this channel while tuned elsewhere";
        out.add(sub);

        RingItems.Item mute = RingItems.Item.glyph(
                muted ? "Unmute channel" : "Mute channel", 26,
                RingItems.Action.runnable(new Runnable() {
                    @Override public void run() {
                        boolean now = WalkieChannel381.isMuted(
                                WalkiePage.this.act, slot);
                        WalkieChannel381.setMuted(
                                WalkiePage.this.act, slot, !now);
                        Toast.makeText(WalkiePage.this.act,
                                !now ? "Channel " + slot
                                                + " muted in background"
                                        : "Channel " + slot + " unmuted",
                                Toast.LENGTH_SHORT).show();
                    }
                }));
        mute.detail = muted
                ? "Background audio/alerts silenced; posts still saved"
                : "Silence background audio/alerts; posts still saved";
        out.add(mute);

        RingItems.Item history = RingItems.Item.glyph(
                "History", 17, RingItems.Action.runnable(
                        new Runnable() {
                            @Override public void run() {
                                showHistoryDialog();
                            }
                        }));
        history.detail = "Heard messages on this channel";
        out.add(history);

        RingItems.Item settings = RingItems.Item.glyph(
                "Channel settings", 6,
                RingItems.Action.runnable(new Runnable() {
                    @Override public void run() {
                        showChannelSettings();
                    }
                }));
        settings.detail = "Configure, bridge, background listening";
        out.add(settings);
        return out;
    }

    private void switchPrivatePublic381(int slot) {
        JSONObject slotObj = Profile.slot(this.act, slot);
        boolean privSlot = "private".equals(
                slotObj.optString("mode"));
        if (!privSlot) {
            onChannelAction();
            return;
        }
        boolean tunedPublic = PrivateWalkie271
                .publicOverrideSlot() == slot;
        int newEnc382 = tunedPublic
                ? slot
                : slot + PrivateWalkie271.PUBLIC_OFFSET;
        tuneToChannel(newEnc382);
        // 3.382: lock follows private/public switch.
        int locked382 =
                WalkieLock382.lockedEncoded(this.act);
        if (locked382 != 0
                && PrivateWalkie271.decodeSlot(
                        locked382) == slot) {
            WalkieLock382.set(this.act, newEnc382);
        }
        Toast.makeText(this.act,
                tunedPublic
                        ? "Channel " + slot + " private"
                        : "Channel " + slot
                                + " public (private kept)",
                Toast.LENGTH_SHORT).show();
    }

    /** {tuned, background} for this slot/variant. */
    private int[] listenerCounts381(int slot) {
        int tuned = 0;
        int bg = 0;
        try {
            List<RelayPresence.Seen> seen = RelayPresence.merged(
                    this.act, PresenceStore.live(this.act),
                    this.channelNumber,
                    !MessageNotifier.isWalkieChannelVisible(
                            this.channelNumber));
            for (RelayPresence.Seen s : seen) {
                if (s.localSlot != slot) continue;
                if (!s.channelId.isEmpty()
                        && this.relayChannelId != null
                        && !this.relayChannelId.isEmpty()
                        && !s.channelId.equals(
                                this.relayChannelId)) {
                    continue;
                }
                if (s.bg) bg++; else tuned++;
            }
        } catch (Throwable ignored) {}
        return new int[]{tuned, bg};
    }

    private String listenersText381(int slot) {
        StringBuilder sb = new StringBuilder();
        try {
            List<RelayPresence.Seen> seen = RelayPresence.merged(
                    this.act, PresenceStore.live(this.act),
                    this.channelNumber,
                    !MessageNotifier.isWalkieChannelVisible(
                            this.channelNumber));
            for (RelayPresence.Seen s : seen) {
                if (s.localSlot != slot) continue;
                if (!s.channelId.isEmpty()
                        && this.relayChannelId != null
                        && !this.relayChannelId.isEmpty()
                        && !s.channelId.equals(
                                this.relayChannelId)) {
                    continue;
                }
                sb.append(s.name)
                        .append(s.bg
                                ? " · background\n"
                                : " · tuned\n");
            }
        } catch (Throwable ignored) {}
        if (sb.length() == 0) {
            sb.append("No listeners seen yet.\n");
        }
        sb.append("\nRelay presence + nearby mesh/Bluetooth. "
                + "Strangers show as Unnamed user; "
                + "counts can lag a minute.");
        return sb.toString();
    }

    private void showListeners381(final int slot) {
        final TextView body = Ui.body(this.act,
                listenersText381(slot));
        body.setPadding(Ui.dp(this.act, 16.0f),
                Ui.dp(this.act, 8.0f),
                Ui.dp(this.act, 16.0f),
                Ui.dp(this.act, 8.0f));
        CustomIcons291.decorateWalkieDialog292(
                Ui.dialogBuilder(this.act)
                        .setTitle("Channel " + slot
                                + " listeners")
                        .setView(body)
                        .setPositiveButton("Close",
                                (DialogInterface.OnClickListener) null)
                        .show());
        RelayPresence.refreshAsync(this.act, new Runnable() {
            @Override public void run() {
                body.setText(listenersText381(slot));
            }
        });
    }

    private String boardText381() {
        StringBuilder sb = new StringBuilder();
        try {
            List<JSONObject> thread = WalkieStore.thread(
                    this.act, this.identity);
            int from = Math.max(0, thread.size() - 40);
            for (int i = from; i < thread.size(); i++) {
                JSONObject e = thread.get(i);
                String when = DateFormat.getTimeInstance(3)
                        .format(new Date(e.optLong("ts")));
                sb.append(when).append("  ")
                        .append(e.optString("from", "?"))
                        .append(": ");
                if ("text".equals(e.optString("kind"))) {
                    sb.append(e.optString("text", ""));
                } else {
                    sb.append("[voice burst]");
                }
                if ("queued".equals(e.optString("state"))) {
                    sb.append("  (queued)");
                }
                sb.append("\n");
            }
        } catch (Throwable ignored) {}
        if (sb.length() == 0) {
            sb.append("No posts yet on this channel. "
                    + "Post below — it rides the same "
                    + "relay/mesh/Bluetooth roads as "
                    + "channel text.");
        }
        return sb.toString();
    }

    private void showBoard381(int slot) {
        LinearLayout col = Ui.column(this.act);
        col.setPadding(Ui.dp(this.act, 12.0f),
                Ui.dp(this.act, 4.0f),
                Ui.dp(this.act, 12.0f),
                Ui.dp(this.act, 8.0f));
        JSONObject slotObj = Profile.slot(this.act, slot);
        boolean priv = Profile.isPrivate(slotObj);
        col.addView(Ui.text(this.act,
                priv ? "Private channel — posts are sealed "
                                + "with the channel key."
                        : "Open channel — anyone tuned here "
                                + "can read posts. Not encrypted.",
                12.0f, Ui.DIM));
        final TextView body = Ui.body(this.act, boardText381());
        ScrollView scroll = new ScrollView(this.act);
        scroll.addView(body);
        col.addView(scroll, new LinearLayout.LayoutParams(
                -1, Ui.dp(this.act, 320.0f)));
        LinearLayout row = Ui.row(this.act);
        final EditText input = Ui.input(this.act,
                "Post to channel " + slot + "…");
        row.addView(input, new LinearLayout.LayoutParams(
                0, -2, 1.0f));
        Button post = compactButton("Post");
        post.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                String text = input.getText().toString().trim();
                if (text.isEmpty()) return;
                input.setText("");
                sendChannelText(text);
                WalkiePage.this.ui.postDelayed(
                        new Runnable() {
                            @Override public void run() {
                                body.setText(boardText381());
                            }
                        }, 350L);
            }
        });
        row.addView(post);
        col.addView(row, Ui.wrap(0, 6, 0, 0, this.act));
        CustomIcons291.decorateWalkieDialog292(
                Ui.dialogBuilder(this.act)
                        .setTitle("Channel " + slot
                                + " message board")
                        .setView(col)
                        .setPositiveButton("Close",
                                (DialogInterface.OnClickListener) null)
                        .show());
    }

    private void showInvite381(final int slot) {
        JSONObject slotObj = Profile.slot(this.act, slot);
        final boolean privSlot = "private".equals(
                slotObj.optString("mode"));
        LinearLayout col = Ui.column(this.act);
        col.setPadding(Ui.dp(this.act, 12.0f),
                Ui.dp(this.act, 4.0f),
                Ui.dp(this.act, 12.0f),
                Ui.dp(this.act, 8.0f));
        col.addView(Ui.body(this.act, privSlot
                ? "Private channel: a contact invite or the "
                        + "join sound carries the key. Share "
                        + "text alone does not — it never "
                        + "contains the key."
                : "Open channel: anyone with Control can "
                        + "tune in and listen."));
        Button contact = compactButton("Invite a contact");
        contact.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                invite();
            }
        });
        col.addView(contact, Ui.wrap(0, 6, 0, 0, this.act));
        if (privSlot) {
            Button sound = compactButton("Play join sound");
            sound.setOnClickListener(
                    new View.OnClickListener() {
                        @Override public void onClick(View view) {
                            openFullInvite();
                        }
                    });
            col.addView(sound, Ui.wrap(0, 2, 0, 0, this.act));
        }
        Button share = compactButton("Share invite text");
        share.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                String text = privSlot
                        ? "Join me on Control walkie channel "
                                + slot + " (private). Ask me "
                                + "for a contact invite or the "
                                + "join sound — the key isn't "
                                + "in this message."
                        : "Join me on Control walkie channel "
                                + slot + " (open/public). "
                                + "Tune to " + slot
                                + " and hold PTT to talk.";
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_TEXT, text);
                WalkiePage.this.act.startActivity(
                        Intent.createChooser(send,
                                "Invite to channel " + slot));
            }
        });
        col.addView(share, Ui.wrap(0, 2, 0, 0, this.act));
        Button listen = compactButton("Listen for invite");
        listen.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View view) {
                if (WalkiePage.this.act
                        instanceof MainActivity) {
                    WalkiePage.this.act.startActivityForResult(
                            AudioKeyListenActivity
                                    .channelIntent(
                                            WalkiePage.this.act),
                            MainActivity.REQ_WALKIE_LISTEN);
                } else {
                    WalkiePage.this.act.startActivity(
                            new Intent(WalkiePage.this.act,
                                    (Class<?>) ChannelsActivity.class));
                }
            }
        });
        col.addView(listen, Ui.wrap(0, 2, 0, 0, this.act));
        CustomIcons291.decorateWalkieDialog292(
                Ui.dialogBuilder(this.act)
                        .setTitle("Invite to channel " + slot)
                        .setView(col)
                        .setPositiveButton("Close",
                                (DialogInterface.OnClickListener) null)
                        .show());
    }

    private void showChannelSettings() {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setPadding(Ui.dp(this.act, 12.0f), Ui.dp(this.act, 4.0f), Ui.dp(this.act, 12.0f), Ui.dp(this.act, 8.0f));
        Button buttonCompactButton = compactButton("Channels");
        buttonCompactButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda49
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$showChannelSettings$17(view);
            }
        });
        linearLayoutColumn.addView(buttonCompactButton);
        Button buttonCompactButton2 = compactButton("Invite");
        buttonCompactButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda50
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$showChannelSettings$18(view);
            }
        });
        linearLayoutColumn.addView(buttonCompactButton2, Ui.wrap(0, 2, 0, 0, this.act));
        Button buttonCompactButton3 = compactButton("Listen for invite");
        buttonCompactButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda51
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$showChannelSettings$19(view);
            }
        });
        linearLayoutColumn.addView(buttonCompactButton3, Ui.wrap(0, 2, 0, 0, this.act));
        Button buttonCompactButton4 = compactButton("Configure");
        buttonCompactButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda52
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$showChannelSettings$20(view);
            }
        });
        linearLayoutColumn.addView(buttonCompactButton4, Ui.wrap(0, 2, 0, 0, this.act));
        this.channelActionBtn = compactButton("Make this channel private");
        this.channelActionBtn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda53
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$showChannelSettings$21(view);
            }
        });
        linearLayoutColumn.addView(this.channelActionBtn, Ui.wrap(0, 2, 0, 0, this.act));
        linearLayoutColumn.addView(subscriptionSection());
        linearLayoutColumn.addView(bridgeSection());
        refreshChannelAction();
        ScrollView scrollView = new ScrollView(this.act);
        scrollView.addView(linearLayoutColumn, new FrameLayout.LayoutParams(-1, -2));
        AlertDialog alertDialogShow = Ui.dialogBuilder(this.act).setTitle("Channel " + this.channelNumber + " settings").setView(scrollView).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
        CustomIcons291.decorateWalkieDialog292(alertDialogShow);
        if (alertDialogShow.getWindow() != null) {
            alertDialogShow.getWindow().setLayout((int) (this.act.getResources().getDisplayMetrics().widthPixels * 0.92f), -2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showChannelSettings$17(View view) {
        this.act.startActivity(new Intent(this.act, (Class<?>) ChannelsActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showChannelSettings$18(View view) {
        invite();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showChannelSettings$19(View view) {
        if (this.act instanceof MainActivity) {
            this.act.startActivityForResult(AudioKeyListenActivity.channelIntent(this.act), MainActivity.REQ_WALKIE_LISTEN);
        } else {
            this.act.startActivity(new Intent(this.act, (Class<?>) ChannelsActivity.class));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showChannelSettings$20(View view) {
        Intent intent = new Intent(this.act, (Class<?>) ChannelEditActivity.class);
        intent.putExtra(SubscriptionService.EXTRA_NUMBER, this.channelNumber);
        this.act.startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showChannelSettings$21(View view) {
        onChannelAction();
    }

    private void invite() {
        if (hasChatInviteContact()) {
            inviteByChat();
        } else {
            openFullInvite();
        }
    }

    private boolean hasChatInviteContact() {
        JSONArray jSONArrayContacts = Profile.contacts(this.act);
        for (int i = 0; i < jSONArrayContacts.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayContacts.optJSONObject(i);
            if (jSONObjectOptJSONObject != null && !jSONObjectOptJSONObject.optString("dmKey", "").isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private View subscriptionSection() {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setBackgroundColor(0);
        this.subscribeSwitch = new Switch(this.act);
        this.subscribeSwitch.setText("Listen in the background");
        this.subscribeSwitch.setTextColor(Ui.TEXT);
        this.subscribeSwitch.setTextSize(14.0f);
        this.subscribeSwitch.setPadding(0, Ui.dp(this.act, 2.0f), 0, Ui.dp(this.act, 2.0f));
        this.subscribeSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda21
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                WalkiePage.this.lambda$subscriptionSection$22(compoundButton, z);
            }
        });
        this.subscribeState = Ui.text(this.act, "", 12.0f, Ui.DIM);
        this.subscribeState.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda22
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$subscriptionSection$23(view);
            }
        });
        linearLayoutColumn.addView(switchRow(this.subscribeSwitch, this.subscribeState));
        refreshSubscriptionSection();
        return linearLayoutColumn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$subscriptionSection$22(CompoundButton compoundButton, boolean z) {
        onSubscribeToggled(z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$subscriptionSection$23(View view) {
        showSwitchInfo("Listen in the background", SUBSCRIBE_BODY, this.subscribeStateFull);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshSubscriptionSection() {
        if (this.subscribeSwitch == null || this.subscribeState == null) {
            return;
        }
        this.subscribeSwitch.setOnCheckedChangeListener(null);
        this.subscribeSwitch.setChecked(ChannelSubscriptions.isSubscribed(this.act, this.channelNumber));
        this.subscribeSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda2
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                WalkiePage.this.lambda$refreshSubscriptionSection$24(compoundButton, z);
            }
        });
        this.subscribeStateFull = "Channel " + this.channelNumber + " — " + subscriptionStateLine();
        this.subscribeState.setText(this.subscribeStateFull + " ⓘ");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshSubscriptionSection$24(CompoundButton compoundButton, boolean z) {
        onSubscribeToggled(z);
    }

    private String subscriptionStateLine() {
        if (!ChannelSubscriptions.isSubscribed(this.act, this.channelNumber)) {
            return "Not listening in the background — this channel is only heard while tuned here.";
        }
        switch (SubscriptionService.channelState(this.relayChannelId)) {
            case BLOCKED_NOT_MEMBER:
                return "The relay says this phone isn't a member of this private channel, so background listening can't hear it. Ask a member to send a chat invite — it adds this phone automatically. A join sound alone joins the local channel, not the relay room.";
            case BLOCKED_NOT_FOUND:
                return "This private channel doesn't exist on the relay yet — background listening retries, and starts hearing it once a member posts or sends a chat invite.";
            case RATE_LIMITED:
                return "The relay asked this phone to slow down — background listening is paused briefly.";
            case OFFLINE:
                return "Waiting — the relay can't be reached. Listening resumes on its own when the connection comes back.";
            case OK:
                return SubscriptionService.serviceAlive ? "Listening in the background." : "Listening resumes when the background service restarts — the tuned channel is still heard while this page is open.";
            default:
                return "Listening in the background.";
        }
    }

    private void onSubscribeToggled(boolean z) {
        ChannelSubscriptions.setSubscribed(this.act, this.channelNumber, z);
        if (z && Profile.isPrivate(this.slot)) {
            RelayMembership.sync(this.act, this.slot, this.relayChannelId);
        }
        SubscriptionService.reconcile(this.act);
        if (z) {
            SubscriptionService.kick(this.act);
        }
        refreshSubscriptionSection();
    }

    private View bridgeSection() {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setBackgroundColor(0);
        this.bridgeSwitch = new Switch(this.act);
        this.bridgeSwitch.setText("Bridge messages across transports");
        this.bridgeSwitch.setTextColor(Ui.TEXT);
        this.bridgeSwitch.setTextSize(14.0f);
        this.bridgeSwitch.setPadding(0, Ui.dp(this.act, 2.0f), 0, Ui.dp(this.act, 2.0f));
        this.bridgeSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda6
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                WalkiePage.this.lambda$bridgeSection$25(compoundButton, z);
            }
        });
        this.bridgeState = Ui.text(this.act, "", 12.0f, Ui.DIM);
        this.bridgeState.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$bridgeSection$26(view);
            }
        });
        linearLayoutColumn.addView(switchRow(this.bridgeSwitch, this.bridgeState));
        refreshBridgeSection();
        return linearLayoutColumn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bridgeSection$25(CompoundButton compoundButton, boolean z) {
        onBridgeToggled(z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bridgeSection$26(View view) {
        showSwitchInfo("Bridge messages across transports", BRIDGE_BODY, this.bridgeStateFull);
    }

    private void refreshBridgeSection() {
        String str;
        if (this.bridgeSwitch == null || this.bridgeState == null) {
            return;
        }
        this.bridgeSwitch.setOnCheckedChangeListener(null);
        this.bridgeSwitch.setChecked(bridgingOn());
        this.bridgeSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda42
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                WalkiePage.this.lambda$refreshBridgeSection$27(compoundButton, z);
            }
        });
        if (bridgingOn()) {
            str = "Messages pass live between the mesh, Bluetooth, and the internet relay. Nothing is stored for later.";
        } else {
            str = "Bridging off — each road stays separate, as before.";
        }
        this.bridgeStateFull = str;
        this.bridgeState.setText(this.bridgeStateFull + " ⓘ");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshBridgeSection$27(CompoundButton compoundButton, boolean z) {
        onBridgeToggled(z);
    }

    private void onBridgeToggled(boolean z) {
        Prefs.get(this.act).edit().putBoolean(Prefs.KEY_BRIDGE_ON, z).apply();
        refreshBridgeSection();
    }

    private boolean bridgingOn() {
        return Prefs.get(this.act).getBoolean(Prefs.KEY_BRIDGE_ON, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshChannelsButton() {
        if (this.channelsBtn == null) {
            return;
        }
        int iUnplayedTotalExcept = ChannelSubscriptions.unplayedTotalExcept(this.act, this.channelNumber);
        this.channelsBtn.setText(iUnplayedTotalExcept > 0 ? "Channels (" + iUnplayedTotalExcept + ")" : "Channels");
    }

    private boolean lowDataOn() {
        return this.effectiveMode == WalkieMode.Mode.TEXT;
    }

    private WalkieMode.Choice modeChoice() {
        return WalkieMode.Choice.AUTO;
    }

    private void setModeChoice(WalkieMode.Choice choice) {
        Prefs.get(this.act).edit().putString(Prefs.KEY_WALKIE_MODE, WalkieMode.storeChoice(choice)).apply();
        applyModeDecision();
        if (choice == WalkieMode.Choice.AUTO) {
            maybeProbe();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyModeDecision() {
        this.effectiveMode = WalkieMode.decide(modeChoice(), this.effectiveMode, localSessionLive(), this.lastProbe, this.lastRttMs);
        Prefs.get(this.act).edit().putBoolean(Prefs.KEY_LOWDATA_ON, lowDataOn()).apply();
        refreshModeLine();
        refreshFaceIndicators();
        refreshModeSection();
    }

    private boolean localSessionLive() {
        return this.meshLive || this.btLive;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshOnAir() {
        Presence presence;
        String str;
        if (this.onAirBlock == null) {
            return;
        }
        HashMap map = new HashMap();
        for (int i = 1; i <= 50; i++) {
            JSONObject jSONObjectSlot = Profile.slot(this.act, i);
            if (Profile.isPrivate(jSONObjectSlot)) {
                map.put(Profile.slotIdentity(jSONObjectSlot), Integer.valueOf(i));
            }
        }
        List<PresenceBook.Entry> listLive = PresenceStore.live(this.act);
        if (this.lcdTicker != null) {
            ArrayList arrayList = new ArrayList();
            for (PresenceBook.Entry entry : listLive) {
                arrayList.add(entry.presence.displayLine(ContactCard.senderName(this.act, entry.pub), map));
            }
            this.lcdTicker.setText(WalkieLiveFix.tickerText(this, WalkieLcd.tickerText(arrayList)));
            boolean zScrollEnabled = WalkieLcd.scrollEnabled(PowerSaver.isActive(this.act), Settings.Global.getFloat(this.act.getContentResolver(), "animator_duration_scale", 1.0f));
            this.lcdTicker.setEllipsize(zScrollEnabled ? TextUtils.TruncateAt.MARQUEE : TextUtils.TruncateAt.END);
            this.lcdTicker.setSelected(zScrollEnabled);
        }
        List<RelayPresence.Seen> listMerged = RelayPresence.merged(this.act, listLive, this.channelNumber, !MessageNotifier.isWalkieChannelVisible(this.channelNumber));
        if (RelayPresence.cacheStale()) {
            RelayPresence.refreshAsync(this.act, new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda55
                @Override // java.lang.Runnable
                public final void run() {
                    WalkiePage.this.refreshOnAir();
                }
            });
        }
        StringBuilder sb = new StringBuilder();
        for (RelayPresence.Seen seen : listMerged) {
            sb.append(seen.pubkey).append('|').append(seen.localSlot).append('|').append(seen.bg ? "bg" : "tuned").append('|').append(this.channelNumber).append(';');
        }
        if (sb.toString().equals(this.onAirSig)) {
            return;
        }
        this.onAirSig = sb.toString();
        this.onAirBlock.removeAllViews();
        ArrayList arrayList2 = new ArrayList();
        RelayPresence.Seen seen2 = null;
        for (RelayPresence.Seen seen3 : listMerged) {
            if (seen3.pubkey.isEmpty()) {
                seen2 = seen3;
            } else {
                arrayList2.add(seen3);
            }
        }
        if (!arrayList2.isEmpty()) {
            this.onAirBlock.addView(Ui.sectionLabel(this.act, "Connected"));
            ArrayList<RelayPresence.Seen> arrayList3 = new ArrayList();
            if (seen2 != null) {
                arrayList3.add(seen2);
            }
            arrayList3.addAll(arrayList2);
            for (RelayPresence.Seen seen4 : arrayList3) {
                LinearLayout linearLayoutRow = Ui.row(this.act);
                String str2 = seen4.bg ? "listening in background" : "tuned in";
                if (seen4.pubkey.isEmpty()) {
                    str = "You · channel " + this.channelNumber + " · " + str2;
                } else if (!seen4.channelId.isEmpty() && seen4.localSlot > 0) {
                    str = seen4.name + " · channel " + seen4.localSlot + (seen4.label.isEmpty() ? "" : " — " + seen4.label) + " · " + str2;
                } else if (seen4.channelId.isEmpty()) {
                    Iterator<PresenceBook.Entry> it = listLive.iterator();
                    while (true) {
                        if (!it.hasNext()) {
                            presence = null;
                            break;
                        }
                        PresenceBook.Entry next = it.next();
                        if (next.pub.equals(seen4.pubkey)) {
                            presence = next.presence;
                            break;
                        }
                    }
                    str = presence == null ? seen4.name + " · " + str2 : presence.displayLine(seen4.name, map) + " · " + str2;
                } else {
                    str = seen4.name + " · on a private channel · " + str2;
                }
                TextView textViewText = Ui.text(this.act, str, 13.0f, Ui.TEXT);
                textViewText.setSingleLine(true);
                textViewText.setEllipsize(TextUtils.TruncateAt.END);
                linearLayoutRow.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
                final int i2 = seen4.localSlot;
                if (i2 > 0 && i2 != this.channelNumber) {
                    Button buttonCompactButton = compactButton("Tune");
                    buttonCompactButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda56
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            WalkiePage.this.lambda$refreshOnAir$28(i2, view);
                        }
                    });
                    linearLayoutRow.addView(buttonCompactButton);
                } else if (i2 == this.channelNumber && !seen4.pubkey.isEmpty()) {
                    linearLayoutRow.addView(Ui.text(this.act, "tuned here", 12.0f, Ui.DIM));
                }
                if (!seen4.pubkey.isEmpty()) {
                    final String str3 = seen4.pubkey;
                    final String str4 = seen4.name;
                    ContactSubmenu.attachLongPress(linearLayoutRow, this.act, new ContactSubmenu.ContactSource() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda57
                        @Override // app.control.launcher.ContactSubmenu.ContactSource
                        public final SystemContacts.Contact get() {
                            return WalkiePage.this.lambda$refreshOnAir$29(str3, str4);
                        }
                    }, null);
                }
                this.onAirBlock.addView(linearLayoutRow, Ui.wrap(0, 4, 0, 0, this.act));
            }
            this.onAirBlock.addView(Ui.text(this.act, "Includes everyone on the relay for this channel — strangers show as Unnamed user.", 11.0f, Ui.DIM), Ui.wrap(0, 6, 0, 0, this.act));
            this.onAirBlock.setVisibility(0);
            return;
        }
        this.onAirBlock.setVisibility(8);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshOnAir$28(int i, View view) {
        tuneToChannel(i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ SystemContacts.Contact lambda$refreshOnAir$29(String str, String str2) {
        return ContactSubmenu.forRelayKey(this.act, str, str2);
    }

    private void autoRoads() {
        boolean z;
        if ((!this.pageVisible && !this.ringActive) || this.mesh != null || this.bt != null) {
            return;
        }
        boolean z2 = true;
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) this.act.getSystemService("connectivity");
            NetworkCapabilities networkCapabilities = null;
            Network activeNetwork = connectivityManager == null ? null : connectivityManager.getActiveNetwork();
            if (activeNetwork != null) {
                networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork);
            }
            z = networkCapabilities != null && networkCapabilities.hasTransport(1);
        } catch (Exception e) {
            z = false;
        }
        BluetoothAdapter bluetoothAdapterBtAdapter = btAdapter();
        boolean z3 = bluetoothAdapterBtAdapter != null && bluetoothAdapterBtAdapter.isEnabled();
        if (Build.VERSION.SDK_INT >= 31 && this.act.checkSelfPermission("android.permission.BLUETOOTH_CONNECT") != 0) {
            z2 = false;
        }
        switch (AutoRoads.chooseLocal(z, z3, z2)) {
            case LAN:
                hostLan();
                break;
            case BLUETOOTH:
                this.bt = new BtWalkie(myName(), this.identity, this.btListener);
                this.bt.listen(bluetoothAdapterBtAdapter);
                this.statusText.setText("Bluetooth: listening for a phone on channel " + this.channelNumber + "…");
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void maybeProbe() {
        if (!this.pageDead && modeChoice() == WalkieMode.Choice.AUTO) {
            if (localSessionLive()) {
                applyModeDecision();
            } else {
                if (this.recording || this.transcribing || this.probing) {
                    return;
                }
                this.probing = true;
                RelayClient.probe(this.act, new RelayClient.Cb<Long>() { // from class: app.control.launcher.WalkiePage.5
                    @Override // app.control.launcher.RelayClient.Cb
                    public void ok(Long l) {
                        WalkiePage.this.probing = false;
                        WalkiePage.this.lastProbe = WalkieMode.Probe.OK;
                        WalkiePage.this.lastRttMs = l.longValue();
                        WalkiePage.this.applyModeDecision();
                    }

                    @Override // app.control.launcher.RelayClient.Cb
                    public void err(String str, String str2) {
                        WalkiePage.this.probing = false;
                        WalkiePage.this.lastProbe = WalkieMode.Probe.FAILED;
                        WalkiePage.this.applyModeDecision();
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshModeLine() {
        if (this.modeText == null) {
            return;
        }
        this.modeText.setText(WalkieMode.describe(modeChoice(), this.effectiveMode, this.lastProbe, this.lastRttMs, localSessionLive(), !SpeechTranscriber.isModelReady(this.act)));
    }

    private void refreshFaceIndicators() {
        String str;
        String str2;
        String str3;
        if (this.roadText == null) {
            return;
        }
        if (this.meshLive) {
            String str4 = this.sessionRoad;
            if (this.lastMemberCount > 0) {
                str3 = " · " + this.lastMemberCount + " nearby";
            } else {
                str3 = " · open";
            }
            str = str4 + str3;
        } else if (this.btLive) {
            if (this.lastBtPeer.isEmpty()) {
                str2 = "";
            } else {
                str2 = " · " + this.lastBtPeer;
            }
            str = "Bluetooth" + str2;
        } else if (this.lastProbe == WalkieMode.Probe.FAILED) {
            str = "Relay unreachable";
        } else {
            str = "Internet";
        }
        this.roadText.setText(WalkieMode.signalText(this.lastProbe, this.lastRttMs, localSessionLive()) + StringUtils.SPACE + str);
        Iterator<JSONObject> it = this.threadEntries.iterator();
        int i = 0;
        while (it.hasNext()) {
            if (!it.next().optBoolean("mine")) {
                i++;
            }
        }
        if (i > 0) {
            this.badgeText.setText(i + " new");
            this.badgeText.setVisibility(0);
        } else {
            this.badgeText.setVisibility(8);
        }
        if (this.messagesButton != null) {
            this.messagesButton.setText(i > 0 ? "Messages (" + i + ")" : "Messages");
        }
    }

    private View modeSection() {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setBackgroundColor(0);
        this.lowDataStatus = Ui.text(this.act, "", 12.0f, Ui.DIM);
        this.lowDataStatus.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda37
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$modeSection$30(view);
            }
        });
        linearLayoutColumn.addView(this.lowDataStatus, Ui.wrap(0, 2, 0, 0, this.act));
        this.modelBlock = Ui.column(this.act);
        this.modelBlock.setBackgroundColor(0);
        this.modelStatus = Ui.text(this.act, "", 13.0f, Ui.SIGNAL);
        this.modelBlock.addView(this.modelStatus, Ui.wrap(0, 8, 0, 0, this.act));
        this.modelProgress = new ProgressBar(this.act, null, android.R.attr.progressBarStyleHorizontal);
        this.modelProgress.setMax(1000);
        this.modelProgress.setProgress(0);
        this.modelProgress.setVisibility(8);
        this.modelBlock.addView(this.modelProgress, new LinearLayout.LayoutParams(-1, -2));
        this.modelButton = Ui.button(this.act, "Download the speech model", true);
        this.modelButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda38
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$modeSection$31(view);
            }
        });
        this.modelBlock.addView(this.modelButton, Ui.wrap(0, 6, 0, 0, this.act));
        linearLayoutColumn.addView(this.modelBlock);
        refreshModeSection();
        return linearLayoutColumn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$modeSection$30(View view) {
        showSwitchInfo("Low-data mode", LOW_DATA_BODY, this.lowDataStatusFull);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$modeSection$31(View view) {
        onModelButton();
    }

    private View readAloudSection() {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setBackgroundColor(0);
        this.autoReadSwitch = new Switch(this.act);
        this.autoReadSwitch.setText("Read walkie messages aloud");
        this.autoReadSwitch.setTextColor(Ui.TEXT);
        this.autoReadSwitch.setTextSize(14.0f);
        this.autoReadSwitch.setPadding(0, Ui.dp(this.act, 2.0f), 0, Ui.dp(this.act, 2.0f));
        this.autoReadSwitch.setChecked(Prefs.get(this.act).getBoolean(Prefs.KEY_LOWDATA_AUTOREAD, true));
        this.autoReadSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda9
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                WalkiePage.this.lambda$readAloudSection$32(compoundButton, z);
            }
        });
        this.readAloudStatus = Ui.text(this.act, "", 12.0f, Ui.DIM);
        this.readAloudStatus.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WalkiePage.this.lambda$readAloudSection$33(view);
            }
        });
        linearLayoutColumn.addView(switchRow(this.autoReadSwitch, this.readAloudStatus));
        updateReadAloudStatus();
        return linearLayoutColumn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$readAloudSection$32(CompoundButton compoundButton, boolean z) {
        Prefs.get(this.act).edit().putBoolean(Prefs.KEY_LOWDATA_AUTOREAD, z).apply();
        updateReadAloudStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$readAloudSection$33(View view) {
        showSwitchInfo("Read aloud", READ_ALOUD_BODY, this.readAloudStatusFull);
    }

    private void updateReadAloudStatus() {
        String str;
        if (this.readAloudStatus == null) {
            return;
        }
        if (Prefs.get(this.act).getBoolean(Prefs.KEY_LOWDATA_AUTOREAD, true)) {
            str = "On — never speaks while Quiet is on.";
        } else {
            str = "Off.";
        }
        this.readAloudStatusFull = str;
        this.readAloudStatus.setText(this.readAloudStatusFull + " ⓘ");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshModeSection() {
        String str;
        if (this.lowDataStatus == null) {
            return;
        }
        WalkieMode.Choice choiceModeChoice = modeChoice();
        boolean zLowDataOn = lowDataOn();
        boolean zIsModelReady = SpeechTranscriber.isModelReady(this.act);
        if (choiceModeChoice == WalkieMode.Choice.AUTO) {
            this.lowDataStatusFull = "Auto — the connection speed is tested and the mode follows it. Now: " + (zLowDataOn ? "Text." : "Voice.");
        } else if (choiceModeChoice == WalkieMode.Choice.TEXT) {
            if (zIsModelReady) {
                str = "Text — hold to talk, then check the words before sending. Only the text goes out.";
            } else {
                str = "Text, but the speech model isn't downloaded yet — hold to talk is paused until it is.";
            }
            this.lowDataStatusFull = str;
        } else {
            this.lowDataStatusFull = "Voice — hold to talk sends voice bursts as usual.";
        }
        this.lowDataStatus.setText(this.lowDataStatusFull + " ⓘ");
        if (!zLowDataOn || zIsModelReady) {
            this.modelBlock.setVisibility(8);
            return;
        }
        this.modelBlock.setVisibility(0);
        if (!this.downloadingModel) {
            this.modelStatus.setText("The speech model is 39 MB, downloaded once, and works offline after that. It stays on this phone.");
            this.modelProgress.setVisibility(8);
            this.modelButton.setText("Download the speech model (39 MB)");
            this.modelButton.setEnabled(true);
        }
    }

    private void onModelButton() {
        if (this.downloadingModel) {
            this.transcriber.cancelDownload();
            return;
        }
        this.downloadingModel = true;
        this.modelButton.setText("Cancel download");
        this.modelButton.setEnabled(true);
        this.modelProgress.setVisibility(0);
        this.modelProgress.setProgress(0);
        this.modelStatus.setText("Downloading the speech model…");
        this.transcriber.downloadModel(this.act, new SpeechTranscriber.DownloadCb() { // from class: app.control.launcher.WalkiePage.6
            @Override // app.control.launcher.SpeechTranscriber.DownloadCb
            public void onProgress(long j, long j2) {
                WalkiePage.this.modelProgress.setProgress(Math.min(1000, j2 > 0 ? (int) ((1000 * j) / j2) : 0));
                WalkiePage.this.modelStatus.setText("Downloading the speech model… " + (j / FileUtils.ONE_MB) + " MB of " + (j2 / FileUtils.ONE_MB) + " MB");
            }

            @Override // app.control.launcher.SpeechTranscriber.DownloadCb
            public void onDone() {
                WalkiePage.this.downloadingModel = false;
                WalkiePage.this.modelProgress.setProgress(1000);
                WalkiePage.this.modelStatus.setText("Speech model ready — low-data mode works offline now.");
                Toast.makeText(WalkiePage.this.act, "Speech model downloaded. Low-data mode is on.", 1).show();
                WalkiePage.this.refreshModeSection();
                WalkiePage.this.refreshModeLine();
            }

            @Override // app.control.launcher.SpeechTranscriber.DownloadCb
            public void onError(String str) {
                WalkiePage.this.downloadingModel = false;
                WalkiePage.this.modelProgress.setVisibility(8);
                WalkiePage.this.modelStatus.setText("Download failed: " + str);
                WalkiePage.this.modelButton.setText("Try the download again");
                WalkiePage.this.modelButton.setEnabled(true);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateReadout(int i) {
        JSONObject jSONObjectSlot = Profile.slot(this.act, i);
        this.bigNumber.setText(String.valueOf(i));
        this.readoutFreq.setText(TunerView.frequencyText(i));
        this.readoutLabel.setText(WalkieLcd.readoutLine(i, jSONObjectSlot.optString(AnnotatedPrivateKey.LABEL, ""), Profile.isPrivate(jSONObjectSlot)));
    }

    public void tuneToChannel(int i) {
        int tuneEncoded = PrivateWalkie271.setTuneEncoded(this.act, i);
        if (tuneEncoded <= 0 || tuneEncoded < 1 || tuneEncoded > 50) {
            return;
        }
        this.tuner.tuneTo(tuneEncoded, false);
        retune(tuneEncoded);
    }

    private void retune(int i) {
        stopScan();
        bindChannel(i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bindChannel(int i) {
        PrivateWalkie271.loadOverride(this.act);
        this.channelNumber = i;
        Prefs.get(this.act).edit().putInt("last_channel_number", i).apply();
        this.slot = Profile.slot(this.act, i);
        this.identity = Profile.slotIdentity(this.slot);
        this.relayChannelId = RelayIds.walkieChannelId(RelayIds.wireNumber(i, this.slot.optString("wireId", "")), Profile.isPrivate(this.slot), this.slot.optString("key", ""));
        this.relayKeyBytes = Profile.isPrivate(this.slot) ? RelayIds.decodeKey(this.slot.optString("key", "")) : null;
        if (this.pageVisible || this.ringActive) {
            SubscriptionService.setForegroundChannel(this.relayChannelId);
            MessageNotifier.setVisibleWalkieChannel(i);
        }
        stopLocalSessions();
        SfuWalkie.start(this.act, this.relayChannelId);
        updateReadout(i);
        refreshChannelAction();
        refreshPlayBlock();
        refreshOnAir();
        autoRoads();
        reloadThread();
        this.seenCmids.clear();
        Iterator<JSONObject> it = WalkieStore.thread(this.act, this.identity).iterator();
        while (it.hasNext()) {
            String strOptString = it.next().optString("cmid", "");
            if (!strOptString.isEmpty()) {
                this.seenCmids.add(strOptString);
            }
        }
        this.statusText.setText(channelStatusLine());
        this.talkerText.setText("");
        this.membersText.setText("");
        syncRelayMembers();
        refreshSubscriptionSection();
        refreshChannelsButton();
        refreshFaceIndicators();
        refreshModeLine();
        tryFlushOutbox();
    }

    private void syncRelayMembers() {
        RelayMembership.sync(this.act, this.slot, this.relayChannelId);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String channelStatusLine() {
        if (Profile.isPrivate(this.slot)) {
            return "Private channel. Voice and text are sealed with the channel key on every road — the local sessions and the relay alike; the relay only ever stores sealed blobs.";
        }
        return "Open channel — anyone nearby on channel " + this.channelNumber + " can listen. Not encrypted.";
    }

    private void refreshChannelAction() {
        if (this.channelActionBtn == null) {
            return;
        }
        JSONObject jSONObjectSlot = Profile.slot(this.act, this.channelNumber);
        this.channelActionBtn.setText(Profile.isPrivate(jSONObjectSlot) ? "Share join sound" : "Make this channel private");
        if (this.inviteBtn != null) {
            this.inviteBtn.setVisibility(Profile.isPrivate(jSONObjectSlot) ? 0 : 8);
        }
    }

    private void inviteByChat() {
        JSONObject jSONObjectSlot = Profile.slot(this.act, this.channelNumber);
        ChatInviteUi.pickAndSend(this.act, KeyInvite.walkie(RelayIds.wireNumber(this.channelNumber, jSONObjectSlot.optString("wireId", "")), jSONObjectSlot.optString(AnnotatedPrivateKey.LABEL, ""), jSONObjectSlot.optString("key", "")));
    }

    private void onChannelAction() {
        JSONObject jSONObjectSlot = Profile.slot(this.act, this.channelNumber);
        if (Profile.isPrivate(jSONObjectSlot)) {
            openFullInvite();
            return;
        }
        final EditText editTextInput = Ui.input(this.act, "Label (optional), e.g. Worksite");
        editTextInput.setText(jSONObjectSlot.optString(AnnotatedPrivateKey.LABEL, ""));
        CustomIcons291.decorateWalkieDialog292(Ui.dialogBuilder(this.act).setTitle("Make channel " + this.channelNumber + " private").setMessage("A channel key is generated on this phone. Only devices with the key can join — and the join sound plays from the messages panel, ready to share.").setView(editTextInput).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Make private", new DialogInterface.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda36
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                WalkiePage.this.lambda$onChannelAction$34(editTextInput, dialogInterface, i);
            }
        }).show());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onChannelAction$34(EditText editText, DialogInterface dialogInterface, int i) {
        try {
            JSONObject jSONObjectSlot = Profile.slot(this.act, this.channelNumber);
            jSONObjectSlot.put(AnnotatedPrivateKey.LABEL, editText.getText().toString().trim());
            jSONObjectSlot.put("mode", "private");
            if (jSONObjectSlot.optString("key", "").isEmpty()) {
                jSONObjectSlot.put("key", Profile.newChannelKey());
            }
            Profile.saveSlot(this.act, jSONObjectSlot);
        } catch (Exception e) {
        }
        bindChannel(this.channelNumber);
        openFullInvite();
    }

    private void openFullInvite() {
        this.act.startActivity(AudioKeyPlayActivity.channelIntent(this.act, Profile.slot(this.act, this.channelNumber)));
    }

    private void refreshPlayBlock() {
        if (this.playBlock == null) {
            return;
        }
        JSONObject jSONObjectSlot = Profile.slot(this.act, this.channelNumber);
        if (!Profile.isPrivate(jSONObjectSlot)) {
            stopJoinPlay();
            this.playBlock.setVisibility(8);
            this.playForIdentity = "";
            refreshThreadBottomPadding();
            return;
        }
        String str = Profile.slotIdentity(jSONObjectSlot) + "|" + jSONObjectSlot.optString(AnnotatedPrivateKey.LABEL, "");
        if (!str.equals(this.playForIdentity)) {
            stopJoinPlay();
            this.playCaption.setText("Channel " + this.channelNumber + " join sound — tap to play the high-pitched share sound for the other phone.\nThis sound IS the key: anyone who hears or records it can capture the key and join this channel. It is not inaudible and not secure: most people will hear it. The high-pitched share sound needs Control 1.93 or newer on the listening phone.");
            this.playJoinButton.setText("Play high-pitched join sound");
            this.playProgress.setProgress(0);
            this.playProgress.setVisibility(8);
            this.playForIdentity = str;
        }
        this.playBlock.setVisibility(0);
        refreshThreadBottomPadding();
    }

    private void refreshThreadBottomPadding() {
        if (this.threadList == null || this.playBlock == null) {
            return;
        }
        this.threadList.post(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda54
            @Override // java.lang.Runnable
            public final void run() {
                WalkiePage.this.lambda$refreshThreadBottomPadding$35();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshThreadBottomPadding$35() {
        this.threadList.setPadding(0, 0, 0, this.playBlock.getVisibility() == 0 ? this.playBlock.getHeight() + Ui.dp(this.act, 8.0f) : 0);
    }

    private void onPlayJoinTapped() {
        if (this.joinPlaying) {
            stopJoinPlay();
            this.playCaption.setText("Stopped. Tap to play the join sound again.");
            return;
        }
        final JSONObject jSONObjectSlot = Profile.slot(this.act, this.channelNumber);
        byte[] bArrChannelForSound = AudioKeyPayload.channelForSound(this.channelNumber, true, jSONObjectSlot.optString(AnnotatedPrivateKey.LABEL, ""), jSONObjectSlot.optString("key", ""));
        short[] sArrEncodeFast = bArrChannelForSound == null ? null : AudioModem.encodeFast(bArrChannelForSound);
        if (sArrEncodeFast == null) {
            Toast.makeText(this.act, "Couldn't build the join sound.", 1).show();
            return;
        }
        this.joinPlaying = true;
        this.playJoinButton.setText("Stop");
        this.playProgress.setVisibility(0);
        this.playProgress.setProgress(0);
        this.playCaption.setText("Playing… hold the phones near each other.");
        this.joinPlayer.play(sArrEncodeFast, new AudioKeyAudio.Player.Cb() { // from class: app.control.launcher.WalkiePage.7
            @Override // app.control.launcher.AudioKeyAudio.Player.Cb
            public void onProgress(float f) {
                WalkiePage.this.playProgress.setProgress(Math.round(f * 1000.0f));
            }

            @Override // app.control.launcher.AudioKeyAudio.Player.Cb
            public void onDone() {
                WalkiePage.this.joinPlaying = false;
                WalkiePage.this.playJoinButton.setText("Play again");
                WalkiePage.this.playProgress.setProgress(1000);
                WalkiePage.this.playCaption.setText("Played. If the other phone missed it, play it again.");
                OwnLog.log(WalkiePage.this.act, "Key share", "Played Channel join sound for " + Profile.slotDisplayName(jSONObjectSlot) + " (" + Profile.slotIdentity(jSONObjectSlot) + "), origin UI");
            }

            @Override // app.control.launcher.AudioKeyAudio.Player.Cb
            public void onError(String str) {
                WalkiePage.this.joinPlaying = false;
                WalkiePage.this.playJoinButton.setText("Play short join sound");
                WalkiePage.this.playCaption.setText(str);
            }
        });
    }

    private void stopJoinPlay() {
        this.joinPlaying = false;
        this.joinPlayer.stop();
    }

    public void handleHeardText(String str) {
        if (str == null) {
            return;
        }
        try {
            JSONObject jSONObject = new JSONObject(str);
            if ("control-mesh-join".equals(jSONObject.optString("app", ""))) {
                handleMeshJoin(jSONObject);
                return;
            }
        } catch (Exception e) {
        }
        ChannelInvite.JoinResult joinResultJoin = ChannelInvite.join(this.act, str);
        if (joinResultJoin != null) {
            Toast.makeText(this.act, joinResultJoin.message, 1).show();
            if (joinResultJoin.joined) {
                this.tuner.tuneTo(joinResultJoin.placedNumber, false);
                retune(joinResultJoin.placedNumber);
                return;
            }
            return;
        }
        Toast.makeText(this.act, "That sound wasn't a channel invite.", 1).show();
    }

    private void shareMeshBySound() {
        if (!this.meshHost || !this.meshLive || this.mesh == null) {
            Toast.makeText(this.act, "Host a mesh group or start a LAN session first, then share it by sound.", 1).show();
            return;
        }
        if ("LAN".equals(this.sessionRoad)) {
            shareMeshLan();
        } else if (this.sessionRoad != null && this.sessionRoad.contains(AudioKeyListenActivity.EXPECT_MESH)) {
            shareMeshP2p();
        } else {
            Toast.makeText(this.act, "No mesh or LAN session is live to share.", 1).show();
        }
    }

    private void shareMeshP2p() {
        if (ensureP2p()) {
            if (Build.VERSION.SDK_INT < 29) {
                Toast.makeText(this.act, "This phone can't share its mesh by sound: reading its own Wi-Fi Direct address needs Android 10 or newer.", 1).show();
            } else {
                this.p2p.requestDeviceInfo(this.p2pChannel, new WifiP2pManager.DeviceInfoListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda26
                    @Override // android.net.wifi.p2p.WifiP2pManager.DeviceInfoListener
                    public final void onDeviceInfoAvailable(WifiP2pDevice wifiP2pDevice) {
                        WalkiePage.this.lambda$shareMeshP2p$36(wifiP2pDevice);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shareMeshP2p$36(WifiP2pDevice wifiP2pDevice) {
        String str = wifiP2pDevice == null ? null : wifiP2pDevice.deviceAddress;
        if (str == null || str.isEmpty()) {
            Toast.makeText(this.act, "Couldn't read this phone's Wi-Fi Direct address — the mesh sound can't be built.", 1).show();
        } else {
            if (MeshHotspotGuard.walkieShareBySound(this, str)) {
                return;
            }
            this.act.startActivity(AudioKeyPlayActivity.meshIntent(this.act, 1, myName(), str, this.identity, Profile.slotDisplayName(this.slot), Profile.isPrivate(this.slot)));
        }
    }

    private void shareMeshLan() {
        String strOwnLanAddress = ownLanAddress();
        if (strOwnLanAddress == null) {
            Toast.makeText(this.act, "Couldn't find this phone's address on this Wi-Fi network — the mesh sound can't be built.", 1).show();
        } else {
            this.act.startActivity(AudioKeyPlayActivity.meshIntent(this.act, 2, myName(), strOwnLanAddress, this.identity, Profile.slotDisplayName(this.slot), Profile.isPrivate(this.slot)));
        }
    }

    private static String ownLanAddress() {
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterfaceNextElement = networkInterfaces.nextElement();
                if (networkInterfaceNextElement.isUp() && !networkInterfaceNextElement.isLoopback() && !networkInterfaceNextElement.isVirtual()) {
                    Enumeration<InetAddress> inetAddresses = networkInterfaceNextElement.getInetAddresses();
                    while (inetAddresses.hasMoreElements()) {
                        InetAddress inetAddressNextElement = inetAddresses.nextElement();
                        if (!inetAddressNextElement.isLoopbackAddress() && (inetAddressNextElement instanceof Inet4Address) && inetAddressNextElement.isSiteLocalAddress()) {
                            return inetAddressNextElement.getHostAddress();
                        }
                    }
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private void handleMeshJoin(JSONObject jSONObject) {
        String strOptString = jSONObject.optString("road", "");
        String strOptString2 = jSONObject.optString("host", "");
        String strOptString3 = jSONObject.optString("address", "");
        String strOptString4 = jSONObject.optString("channelId", "");
        String strOptString5 = jSONObject.optString("channelName", "");
        if (strOptString5.isEmpty()) {
            strOptString5 = strOptString4;
        }
        int iFindSlotForIdentity = findSlotForIdentity(strOptString4);
        if (iFindSlotForIdentity < 1) {
            Toast.makeText(this.act, "That mesh is on " + strOptString5 + ", a channel you don't have — ask for the channel invite first, then join by sound again.", 1).show();
            return;
        }
        if (strOptString3.isEmpty()) {
            Toast.makeText(this.act, "That mesh sound didn't carry an address to join — ask them to play it again.", 1).show();
            return;
        }
        String str = strOptString2.isEmpty() ? "The mesh" : strOptString2 + "'s mesh";
        retune(iFindSlotForIdentity);
        if ("lan".equals(strOptString)) {
            try {
                InetAddress byName = InetAddress.getByName(strOptString3);
                Toast.makeText(this.act, "Joining " + str + " on " + strOptString5 + " (same Wi-Fi)…", 1).show();
                this.mesh = newMeshSession("LAN");
                this.meshHost = false;
                this.mesh.connectToHost(byName);
                this.statusText.setText("Joining " + str + " on " + strOptString5 + " via LAN…");
                return;
            } catch (Exception e) {
                Toast.makeText(this.act, "That mesh sound carried an address this phone can't reach — ask them to play it again.", 1).show();
                return;
            }
        }
        if ("p2p".equals(strOptString)) {
            if (ensureP2p() && ensureNearbyPermissions() && !MeshHotspotGuard.connectWalkiePeer(this, jSONObject)) {
                Toast.makeText(this.act, "Joining " + str + " on " + strOptString5 + " (Wi-Fi Direct)… Accept the connection on the other phone if it asks.", 1).show();
                WifiP2pDevice wifiP2pDevice = new WifiP2pDevice();
                wifiP2pDevice.deviceAddress = strOptString3;
                if (strOptString2.isEmpty()) {
                    strOptString2 = "Mesh host";
                }
                wifiP2pDevice.deviceName = strOptString2;
                connectToPeer(wifiP2pDevice);
                return;
            }
            return;
        }
        Toast.makeText(this.act, "That mesh sound named a road this version doesn't know — it was ignored.", 1).show();
    }

    private int findSlotForIdentity(String str) {
        if (str == null || str.isEmpty()) {
            return -1;
        }
        for (int i = 1; i <= 50; i++) {
            if (str.equals(Profile.slotIdentity(Profile.slot(this.act, i)))) {
                return i;
            }
        }
        return -1;
    }

    private void step(int i) {
        int i2 = this.channelNumber + i;
        if (i2 < 1) {
            i2 = 50;
        }
        if (i2 > 50) {
            i2 = 1;
        }
        this.tuner.tuneTo(i2, true);
    }

    private void directTuneDialog() {
        final EditText editText = new EditText(this.act);
        editText.setInputType(2);
        editText.setHint("Channel 1–50");
        editText.setTextColor(Ui.TEXT);
        CustomIcons291.decorateWalkieDialog292(Ui.dialogBuilder(this.act).setTitle("Tune to channel").setView(editText).setPositiveButton("Tune", new DialogInterface.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda15
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                WalkiePage.this.lambda$directTuneDialog$37(editText, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$directTuneDialog$37(EditText editText, DialogInterface dialogInterface, int i) {
        try {
            int i2 = Integer.parseInt(editText.getText().toString().trim());
            if (i2 >= 1 && i2 <= 50) {
                this.tuner.tuneTo(i2, true);
            }
        } catch (Exception e) {
        }
    }

    private void startScan() {
        this.scanning = true;
        this.scanChannel = this.channelNumber;
        this.statusText.setText("Scanning…");
        this.ui.postDelayed(this.scanStep, 600L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopScan() {
        if (this.scanning) {
            this.scanning = false;
            this.suppressRetune = false;
            this.ui.removeCallbacks(this.scanStep);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean channelHasRecentActivity(int i) {
        List<JSONObject> listThread = WalkieStore.thread(this.act, Profile.slotIdentity(Profile.slot(this.act, i)));
        if (listThread.isEmpty()) {
            return false;
        }
        return System.currentTimeMillis() - listThread.get(listThread.size() - 1).optLong("ts") < WatchdogPolicy.PING_INTERVAL_MS;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reloadThread() {
        HistoryRule.split(WalkieStore.thread(this.act, this.identity), this.threadEntries, this.historyEntries);
        refreshLists();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String channelLabel() {
        if (PrivateWalkie271.isPublicOverrideFor(this.slot)) {
            return "Open";
        }
        return this.slot == null ? "" : this.slot.optString(AnnotatedPrivateKey.LABEL, "");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String notifyPreview(String str) {
        if (str == null) {
            return "";
        }
        String strTrim = str.replace('\n', ' ').trim();
        if (strTrim.length() <= 120) {
            return strTrim;
        }
        return strTrim.substring(0, Voicemail.MAX_SECONDS) + "…";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void appendEntry(JSONObject jSONObject) {
        WalkieStore.append(this.act, this.identity, jSONObject);
        this.threadEntries.add(jSONObject);
        refreshLists();
    }

    private void refreshLists() {
        this.threadAdapter.notifyDataSetChanged();
        if (this.historyAdapter != null) {
            this.historyAdapter.notifyDataSetChanged();
        }
        refreshHistoryButton();
        refreshThreadHint();
        refreshFaceIndicators();
    }

    private void refreshHistoryButton() {
        if (this.historyButton == null) {
            return;
        }
        int size = this.historyEntries.size();
        this.historyButton.setText(size > 0 ? "History (" + size + ")" : "History");
    }

    private void refreshThreadHint() {
        if (this.threadEmptyHint == null) {
            return;
        }
        this.threadEmptyHint.setVisibility(this.threadEntries.isEmpty() ? 0 : 8);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: markEntryPlayed, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$replayEntry$40(final JSONObject jSONObject) {
        if (HistoryRule.markPlayed(jSONObject)) {
            WalkieStore.saveNow(this.act);
            this.ui.post(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    WalkiePage.this.lambda$markEntryPlayed$38(jSONObject);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$markEntryPlayed$38(JSONObject jSONObject) {
        if (this.threadEntries.remove(jSONObject)) {
            insertHistorySorted(jSONObject);
            refreshLists();
        }
    }

    private void insertHistorySorted(JSONObject jSONObject) {
        long jOptLong = jSONObject.optLong("ts");
        int size = this.historyEntries.size();
        for (int i = 0; i < this.historyEntries.size(); i++) {
            if (this.historyEntries.get(i).optLong("ts") > jOptLong) {
                size = i;
                break;
            }
        }
        this.historyEntries.add(size, jSONObject);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void markLowData(JSONObject jSONObject) {
        try {
            jSONObject.put("lowData", true);
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void markWordNote(JSONObject jSONObject, String str) {
        if (str == null) {
            return;
        }
        try {
            jSONObject.put("wdNote", str);
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void stampReceivedWire(JSONObject jSONObject, String str, boolean z, String str2, String str3) {
        if (str == null) {
            return;
        }
        WalkieStore.stampWire(jSONObject, str, str2 != null ? -1 : str3.getBytes(StandardCharsets.UTF_8).length, z);
    }

    static boolean hasWordNote(JSONObject jSONObject) {
        return (jSONObject == null || jSONObject.optString("wdNote", "").isEmpty()) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void maybeSpeak(String str, String str2, String str3, final JSONObject jSONObject) {
        VoiceProfile voiceProfileVoiceForSenderName;
        if (hasWordNote(jSONObject)) {
            return;
        }
        if (str2 != null && !str2.isEmpty()) {
            voiceProfileVoiceForSenderName = Profile.voiceForSenderKey(this.act, str2);
        } else {
            voiceProfileVoiceForSenderName = Profile.voiceForSenderName(this.act, str);
        }
        this.speaker.speak(this.act, str3, voiceProfileVoiceForSenderName, false, new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                WalkiePage.this.lambda$replayEntry$40(jSONObject);
            }
        });
    }

    private void replayEntry(final JSONObject jSONObject) {
        VoiceProfile voiceProfileVoiceForSenderName;
        if (hasWordNote(jSONObject)) {
            Toast.makeText(this.act, jSONObject.optString("wdNote", ""), 1).show();
            return;
        }
        String strOptString = jSONObject.optString("sender", "");
        if (!strOptString.isEmpty()) {
            voiceProfileVoiceForSenderName = Profile.voiceForSenderKey(this.act, strOptString);
        } else {
            voiceProfileVoiceForSenderName = Profile.voiceForSenderName(this.act, jSONObject.optString("from", ""));
        }
        LowDataSpeaker.Outcome outcomeSpeak = this.speaker.speak(this.act, jSONObject.optString("text", ""), voiceProfileVoiceForSenderName, true, new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                WalkiePage.this.lambda$replayEntry$40(jSONObject);
            }
        });
        if (outcomeSpeak == LowDataSpeaker.Outcome.QUIET) {
            Toast.makeText(this.act, "Quiet is on, so nothing is read aloud.", 1).show();
        } else if (outcomeSpeak == LowDataSpeaker.Outcome.NO_ENGINE) {
            Toast.makeText(this.act, "This phone has no speech engine.", 1).show();
        }
    }

    private class ThreadAdapter extends BaseAdapter {
        private ThreadAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return WalkiePage.this.threadEntries.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return WalkiePage.this.threadEntries.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            return WalkiePage.this.entryRow((JSONObject) WalkiePage.this.threadEntries.get(i), false);
        }
    }

    private class HistoryAdapter extends BaseAdapter {
        private HistoryAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return WalkiePage.this.historyEntries.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return WalkiePage.this.historyEntries.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            return WalkiePage.this.entryRow((JSONObject) WalkiePage.this.historyEntries.get(i), true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public View entryRow(JSONObject jSONObject, boolean z) {
        String str;
        boolean zOptBoolean = jSONObject.optBoolean("mine");
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setPadding(Ui.dp(this.act, 10.0f), Ui.dp(this.act, 6.0f), Ui.dp(this.act, 10.0f), Ui.dp(this.act, 6.0f));
        linearLayoutColumn.setBackground(Ui.roundedStroke(this.act, zOptBoolean ? Ui.SURFACE2 : Ui.PANEL, 12.0f, Ui.LINE));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(0, Ui.dp(this.act, 3.0f), 0, Ui.dp(this.act, 3.0f));
        linearLayoutColumn.setLayoutParams(layoutParams);
        String str2 = jSONObject.optString("from") + "  ·  " + DateFormat.getTimeInstance(3).format(new Date(jSONObject.optLong("ts")));
        if ("queued".equals(jSONObject.optString("state"))) {
            str2 = str2 + "  ·  queued";
        }
        if (jSONObject.optBoolean("lowData", false)) {
            str2 = str2 + "  ·  low-data";
        }
        if (jSONObject.optBoolean("relayed", false) && !jSONObject.optString("via", "").isEmpty()) {
            str2 = str2 + "  ·  relayed by " + jSONObject.optString("via");
        }
        linearLayoutColumn.addView(Ui.text(this.act, str2, 11.0f, Ui.DIM));
        if (WalkieMode.STORE_VOICE.equals(jSONObject.optString("kind"))) {
            linearLayoutColumn.addView(Ui.text(this.act, "▶ Voice burst · " + Math.max(1, jSONObject.optInt("samples") / 16000) + "s (tap to play" + (z ? " again" : "") + ")", 15.0f, Ui.TEXT));
        } else {
            linearLayoutColumn.addView(Ui.text(this.act, jSONObject.optString("text"), 15.0f, Ui.TEXT));
            if (hasWordNote(jSONObject)) {
                linearLayoutColumn.addView(Ui.text(this.act, jSONObject.optString("wdNote", ""), 11.0f, Ui.SIGNAL));
            }
            if (!zOptBoolean && !hasWordNote(jSONObject)) {
                Activity activity = this.act;
                if (z) {
                    str = "Tap to hear it again in the sender's voice profile.";
                } else {
                    str = "Tap to hear it read aloud in the sender's voice profile.";
                }
                linearLayoutColumn.addView(Ui.text(activity, str, 11.0f, Ui.DIM));
            }
        }
        return linearLayoutColumn;
    }

    private void showHistoryDialog() {
        HistoryRule.split(WalkieStore.thread(this.act, this.identity), this.threadEntries, this.historyEntries);
        refreshLists();
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setPadding(Ui.dp(this.act, 12.0f), Ui.dp(this.act, 8.0f), Ui.dp(this.act, 12.0f), Ui.dp(this.act, 8.0f));
        if (this.historyEntries.isEmpty()) {
            linearLayoutColumn.addView(Ui.body(this.act, "No heard messages yet on channel " + this.channelNumber + ". Messages move here after you have heard them."));
        } else {
            ListView listView = new ListView(this.act);
            listView.setDivider(null);
            listView.setAdapter((ListAdapter) this.historyAdapter);
            listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda24
                @Override // android.widget.AdapterView.OnItemClickListener
                public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                    WalkiePage.this.lambda$showHistoryDialog$41(adapterView, view, i, j);
                }
            });
            listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda25
                @Override // android.widget.AdapterView.OnItemLongClickListener
                public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                    return WalkiePage.this.lambda$showHistoryDialog$42(adapterView, view, i, j);
                }
            });
            linearLayoutColumn.addView(listView, new LinearLayout.LayoutParams(-1, Ui.dp(this.act, 400.0f)));
        }
        CustomIcons291.decorateWalkieDialog292(Ui.dialogBuilder(this.act).setTitle("Channel " + this.channelNumber + " history").setView(linearLayoutColumn).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showHistoryDialog$41(AdapterView adapterView, View view, int i, long j) {
        JSONObject jSONObject = this.historyEntries.get(i);
        if (WalkieMode.STORE_VOICE.equals(jSONObject.optString("kind"))) {
            playEntry(jSONObject);
        } else {
            replayEntry(jSONObject);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showHistoryDialog$42(AdapterView adapterView, View view, int i, long j) {
        showEntryMenu(view, this.historyEntries.get(i));
        return true;
    }

    private void showEntryMenu(View view, final JSONObject jSONObject) {
        if (!"text".equals(jSONObject.optString("kind"))) {
            showEntryInfo(jSONObject);
            return;
        }
        PopupMenu popupMenu = new PopupMenu(this.act, view);
        popupMenu.getMenu().add("View encoded message");
        popupMenu.getMenu().add("Details");
        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda47
            @Override // android.widget.PopupMenu.OnMenuItemClickListener
            public final boolean onMenuItemClick(MenuItem menuItem) {
                return WalkiePage.this.lambda$showEntryMenu$43(jSONObject, menuItem);
            }
        });
        popupMenu.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showEntryMenu$43(JSONObject jSONObject, MenuItem menuItem) {
        if ("View encoded message".equals(menuItem.getTitle().toString())) {
            showEncodedForEntry(jSONObject);
            return true;
        }
        showEntryInfo(jSONObject);
        return true;
    }

    private void showEncodedForEntry(JSONObject jSONObject) {
        EncodedMessageDialog.show(this.act, jSONObject.has("wire") ? jSONObject.optString("wire") : null, jSONObject.optInt("plainBytes", -1), jSONObject.optBoolean("coded", false), jSONObject.has("wdNote") ? jSONObject.optString("wdNote") : null, jSONObject.optString("text", ""), jSONObject.optBoolean("relayed", false) ? jSONObject.optString("via", "") : null);
    }

    private void showEntryInfo(JSONObject jSONObject) {
        String str;
        String strOptString = jSONObject.optString("road", "");
        String str2 = DateFormat.getTimeInstance(3).format(new Date(jSONObject.optLong("ts")));
        if (!jSONObject.optBoolean("relayed", false) || jSONObject.optString("via", "").isEmpty()) {
            str = "";
        } else {
            str = " · relayed by " + jSONObject.optString("via");
        }
        Toast.makeText(this.act, jSONObject.optString("from") + " · " + str2 + (strOptString.isEmpty() ? "" : " · via " + strOptString) + str + " · " + jSONObject.optString("state", ""), 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String myName() {
        return Profile.displayName(this.act);
    }

    private boolean relayOnline() {
        return (this.relayChannelId == null || this.relayChannelId.isEmpty()) ? false : true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void saveWalkieState(String str) {
        Prefs.get(this.act).edit().putString(Prefs.KEY_WALKIE_STATE, str).apply();
        OwnLog.log(this.act, "Walkie-talkie", str + " on channel " + this.channelNumber);
    }

    /* JADX INFO: renamed from: app.control.launcher.WalkiePage$8, reason: invalid class name */
    class AnonymousClass8 implements MeshNet.Listener {
        AnonymousClass8() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onState$0(String str) {
            WalkiePage.this.statusText.setText(str);
        }

        @Override // app.control.launcher.MeshNet.Listener
        public void onState(final String str) {
            WalkiePage.this.ui.post(new Runnable() { // from class: app.control.launcher.WalkiePage$8$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass8.this.lambda$onState$0(str);
                }
            });
        }

        @Override // app.control.launcher.MeshNet.Listener
        public void onMembers(final List<String> list) {
            WalkiePage.this.meshLive = true;
            WalkiePage.this.saveWalkieState("live via " + WalkiePage.this.sessionRoad + " with " + list.size() + " nearby member(s)");
            WalkiePage.this.ui.post(new Runnable() { // from class: app.control.launcher.WalkiePage$8$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass8.this.lambda$onMembers$1(list);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onMembers$1(List list) {
            String str;
            WalkiePage.this.lastMemberCount = list.size();
            TextView textView = WalkiePage.this.membersText;
            if (list.isEmpty()) {
                str = "Session open — nobody else here yet.";
            } else {
                str = "On this channel nearby: " + String.join(", ", list);
            }
            textView.setText(str);
            WalkiePage.this.applyModeDecision();
            WalkiePage.this.tryFlushOutbox();
        }

        @Override // app.control.launcher.MeshNet.Listener
        public void onTalker(final String str, BridgeRule.Relayed relayed, final String str2) {
            if (str != null && !WalkiePage.this.recording && !str.equals(WalkiePage.this.myName())) {
                synchronized (WalkiePage.this.meshSpurtLock) {
                    WalkiePage.this.meshSpurtPcm.reset();
                    WalkiePage.this.meshSpurtTalker = str;
                    WalkiePage.this.meshSpurtMeta = relayed;
                    WalkiePage.this.meshSpurtMid = str2 == null ? "" : str2;
                    WalkiePage.this.meshSpurtOverflow = false;
                }
            }
            WalkiePage.this.ui.post(new Runnable() { // from class: app.control.launcher.WalkiePage$8$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass8.this.lambda$onTalker$2(str, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onTalker$2(String str, String str2) {
            if (str != null) {
                WalkiePage.this.markLocalPlayed(str2);
                WalkiePage.this.talkerText.setText(str + " is talking…");
                WalkiePage.this.startPlayTrack();
                if (!str.equals(WalkiePage.this.myName())) {
                    MessageNotifier.talkingStart(WalkiePage.this.act, WalkiePage.this.channelNumber, WalkiePage.this.channelLabel(), str, str2);
                    return;
                }
                return;
            }
            WalkiePage.this.talkerText.setText("");
            WalkiePage.this.stopPlayTrack();
        }

        @Override // app.control.launcher.MeshNet.Listener
        public void onText(final String str, final String str2, final boolean z, final BridgeRule.Relayed relayed, final String str3, final String str4, final String str5, final boolean z2) {
            WalkiePage.this.ui.post(new Runnable() { // from class: app.control.launcher.WalkiePage$8$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass8.this.lambda$onText$3(str3, relayed, str, str2, z, str4, str5, z2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onText$3(String str, BridgeRule.Relayed relayed, String str2, String str3, boolean z, String str4, String str5, boolean z2) {
            String strLocalArrivalBid = BridgeRule.localArrivalBid(str, relayed);
            if (BridgeRule.entryWithBid(WalkieStore.thread(WalkiePage.this.act, WalkiePage.this.identity), strLocalArrivalBid)) {
                return;
            }
            JSONObject jSONObjectEntry = WalkieStore.entry("text", str2, str3, "", 0, WalkiePage.this.sessionRoad, false, SentReplies.SENT);
            if (z) {
                WalkiePage.markLowData(jSONObjectEntry);
            }
            WalkiePage.markWordNote(jSONObjectEntry, str4);
            WalkiePage.stampReceivedWire(jSONObjectEntry, str5, z2, str4, str3);
            if (relayed != null) {
                BridgeRule.stampRelayedEntry(jSONObjectEntry, relayed);
            } else {
                BridgeRule.stampBid(jSONObjectEntry, strLocalArrivalBid);
            }
            BridgeRule.markBridgeSeen(jSONObjectEntry);
            WalkiePage.this.appendEntry(jSONObjectEntry);
            MessageNotifier.notifyWalkie(WalkiePage.this.act, WalkiePage.this.channelNumber, WalkiePage.this.channelLabel(), jSONObjectEntry.optString("from"), WalkiePage.notifyPreview(str3), strLocalArrivalBid, false);
            WalkiePage.this.maybeSpeak(jSONObjectEntry.optString("from"), jSONObjectEntry.optString("sender"), str3, jSONObjectEntry);
            WalkiePage.this.bridgeLocalText(BridgeRule.Transport.MESH, jSONObjectEntry, str3, z, relayed);
        }

        @Override // app.control.launcher.MeshNet.Listener
        public void onVoice(byte[] bArr) {
            WalkiePage.this.enqueueLivePcm(bArr);
            synchronized (WalkiePage.this.meshSpurtLock) {
                if (WalkiePage.this.meshSpurtOverflow) {
                    return;
                }
                if (WalkiePage.this.meshSpurtPcm.size() + bArr.length > WalkiePage.MAX_BRIDGE_SPURT_PCM) {
                    WalkiePage.this.meshSpurtOverflow = true;
                } else {
                    WalkiePage.this.meshSpurtPcm.write(bArr, 0, bArr.length);
                }
            }
        }

        @Override // app.control.launcher.MeshNet.Listener
        public void onSpurtEnd() {
            final byte[] byteArray;
            final String str;
            final BridgeRule.Relayed relayed;
            final String str2;
            final boolean z;
            synchronized (WalkiePage.this.meshSpurtLock) {
                byteArray = WalkiePage.this.meshSpurtPcm.toByteArray();
                str = WalkiePage.this.meshSpurtTalker;
                relayed = WalkiePage.this.meshSpurtMeta;
                str2 = WalkiePage.this.meshSpurtMid;
                z = WalkiePage.this.meshSpurtOverflow;
                WalkiePage.this.meshSpurtPcm.reset();
                WalkiePage.this.meshSpurtTalker = "";
                WalkiePage.this.meshSpurtMeta = null;
                WalkiePage.this.meshSpurtMid = "";
                WalkiePage.this.meshSpurtOverflow = false;
            }
            WalkiePage.this.ui.post(new Runnable() { // from class: app.control.launcher.WalkiePage$8$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass8.this.lambda$onSpurtEnd$4(str, str2, relayed, z, byteArray);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onSpurtEnd$4(String str, String str2, BridgeRule.Relayed relayed, boolean z, byte[] bArr) {
            WalkiePage.this.beep();
            WalkiePage.this.talkerText.setText("");
            WalkiePage.this.stopPlayTrack();
            MessageNotifier.talkingEnd(WalkiePage.this.act, WalkiePage.this.channelNumber, str, str2);
            if (!str.isEmpty()) {
                MessageNotifier.notifyWalkie(WalkiePage.this.act, WalkiePage.this.channelNumber, WalkiePage.this.channelLabel(), str, null, BridgeRule.localArrivalBid(str2, relayed), false);
            }
            if (!z && bArr.length > 0 && !str.isEmpty()) {
                WalkiePage.this.bridgeLocalVoice(BridgeRule.Transport.MESH, bArr, str, relayed, str2);
            }
        }

        @Override // app.control.launcher.MeshNet.Listener
        public void onChannel(String str, String str2) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public MeshNet newMeshSession(String str) {
        this.sessionRoad = str;
        return new MeshNet(myName(), Profile.slotPassphrase(this.slot), this.identity, Profile.slotDisplayName(this.slot), this.meshListener);
    }

    private void hostMesh() {
        if (ensureP2p() && ensureNearbyPermissions()) {
            MeshHotspotGuard.walkieGroupCreating();
            WifiP2pManager wifiP2pManager = this.p2p;
            WifiP2pManager.Channel channel = this.p2pChannel;
            AnonymousClass9 anonymousClass9 = new AnonymousClass9();
            WifiP2pConfig wifiP2pConfigWalkieGroupConfig = MeshHotspotGuard.walkieGroupConfig(this.act);
            if (wifiP2pConfigWalkieGroupConfig != null) {
                wifiP2pManager.createGroup(channel, wifiP2pConfigWalkieGroupConfig, anonymousClass9);
            } else {
                wifiP2pManager.createGroup(channel, anonymousClass9);
            }
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.WalkiePage$9, reason: invalid class name */
    class AnonymousClass9 implements WifiP2pManager.ActionListener {
        AnonymousClass9() {
        }

        @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
        public void onSuccess() {
            MeshHotspotGuard.walkieGroupCreated();
            WalkiePage.this.p2p.requestConnectionInfo(WalkiePage.this.p2pChannel, new WifiP2pManager.ConnectionInfoListener() { // from class: app.control.launcher.WalkiePage$9$$ExternalSyntheticLambda1
                @Override // android.net.wifi.p2p.WifiP2pManager.ConnectionInfoListener
                public final void onConnectionInfoAvailable(WifiP2pInfo wifiP2pInfo) {
                    AnonymousClass9.this.lambda$onSuccess$0(wifiP2pInfo);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onSuccess$0(WifiP2pInfo wifiP2pInfo) {
            if (wifiP2pInfo.groupFormed && wifiP2pInfo.isGroupOwner) {
                WalkiePage.this.startMeshHost("Nearby mesh");
            } else {
                WalkiePage.this.statusText.setText("Mesh group formed — waiting to host…");
            }
        }

        @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
        public void onFailure(final int i) {
            MeshHotspotGuard.walkieGroupCreateFailed();
            WalkiePage.this.p2p.requestConnectionInfo(WalkiePage.this.p2pChannel, new WifiP2pManager.ConnectionInfoListener() { // from class: app.control.launcher.WalkiePage$9$$ExternalSyntheticLambda0
                @Override // android.net.wifi.p2p.WifiP2pManager.ConnectionInfoListener
                public final void onConnectionInfoAvailable(WifiP2pInfo wifiP2pInfo) {
                    AnonymousClass9.this.lambda$onFailure$1(i, wifiP2pInfo);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onFailure$1(int i, WifiP2pInfo wifiP2pInfo) {
            if (wifiP2pInfo.groupFormed && wifiP2pInfo.isGroupOwner) {
                WalkiePage.this.startMeshHost("Nearby mesh");
            } else {
                WalkiePage.this.statusText.setText("Couldn't start a mesh group (reason " + i + "). Check Wi-Fi is on.");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startMeshHost(String str) {
        stopLocalSessions();
        this.mesh = newMeshSession(str);
        this.meshHost = true;
        this.mesh.startHost();
        this.meshLive = true;
        saveWalkieState("hosting live via " + str);
        this.statusText.setText(str + " session open on channel " + this.channelNumber + " — others can join.");
        tryFlushOutbox();
    }

    private void joinMesh() {
        if (ensureP2p() && ensureNearbyPermissions()) {
            this.p2p.discoverPeers(this.p2pChannel, new WifiP2pManager.ActionListener() { // from class: app.control.launcher.WalkiePage.10
                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onSuccess() {
                    WalkiePage.this.showPeerDialog();
                }

                @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
                public void onFailure(int i) {
                    WalkiePage.this.statusText.setText("Peer discovery failed (reason " + i + ").");
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showPeerDialog() {
        if (this.peers.isEmpty()) {
            Toast.makeText(this.act, "Searching… no nearby devices yet — try Join again in a few seconds.", 1).show();
            return;
        }
        String[] strArr = new String[this.peers.size()];
        for (int i = 0; i < this.peers.size(); i++) {
            strArr[i] = this.peers.get(i).deviceName + " (" + this.peers.get(i).status + ")";
        }
        CustomIcons291.decorateWalkieDialog292(Ui.dialogBuilder(this.act).setTitle("Join which device's group?").setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda59
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                WalkiePage.this.lambda$showPeerDialog$44(dialogInterface, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showPeerDialog$44(DialogInterface dialogInterface, int i) {
        connectToPeer(this.peers.get(i));
    }

    private void connectToPeer(final WifiP2pDevice wifiP2pDevice) {
        WifiP2pConfig wifiP2pConfig = new WifiP2pConfig();
        wifiP2pConfig.deviceAddress = wifiP2pDevice.deviceAddress;
        wifiP2pConfig.wps.setup = 0;
        this.p2p.connect(this.p2pChannel, wifiP2pConfig, new WifiP2pManager.ActionListener() { // from class: app.control.launcher.WalkiePage.11
            @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
            public void onSuccess() {
                MeshHotspotGuard.walkieJoinedGroup();
                WalkiePage.this.statusText.setText("Waiting for " + wifiP2pDevice.deviceName + " to accept the connection…");
            }

            @Override // android.net.wifi.p2p.WifiP2pManager.ActionListener
            public void onFailure(int i) {
                MeshHotspotGuard.walkieJoinFailed();
                WalkiePage.this.statusText.setText("Join failed — the owner may not have accepted (reason " + i + ").");
            }
        });
    }

    private void hostLan() {
        if (this.lanFoundAddr != null && System.currentTimeMillis() - this.lanFoundTs < 15000) {
            stopLocalSessions();
            this.mesh = newMeshSession("LAN");
            this.meshHost = false;
            this.mesh.connectToHost(this.lanFoundAddr);
            this.statusText.setText("Joining the LAN session hosted by " + this.lanFoundName + "…");
            return;
        }
        stopLocalSessions();
        this.mesh = newMeshSession("LAN");
        this.meshHost = true;
        this.mesh.startHost();
        this.meshLive = true;
        saveWalkieState("hosting live via LAN");
        if (this.lan == null) {
            this.lan = new LanDiscovery();
        }
        this.lan.startAnnouncing(myName());
        this.statusText.setText("LAN session open on channel " + this.channelNumber + " — phones on this Wi-Fi can join.");
        tryFlushOutbox();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopLocalSessions() {
        MeshHotspotGuard.walkieStop(this);
        if (this.mesh != null) {
            this.mesh.shutdown();
            this.mesh = null;
        }
        this.meshLive = false;
        this.meshHost = false;
        if (this.bt != null) {
            this.bt.shutdown();
            this.bt = null;
        }
        this.btLive = false;
        if (this.lan != null) {
            this.lan.stop();
        }
        synchronized (this.meshSpurtLock) {
            this.meshSpurtPcm.reset();
            this.meshSpurtTalker = "";
            this.meshSpurtMeta = null;
            this.meshSpurtOverflow = false;
        }
        synchronized (this.btSpurtLock) {
            this.btSpurtAdpcm.reset();
            this.btSpurtTalker = "";
            this.btSpurtMeta = null;
            this.btSpurtOverflow = false;
        }
        saveWalkieState("no live local session reported");
        stopPlayTrack();
        this.lastMemberCount = 0;
        this.lastBtPeer = "";
        refreshFaceIndicators();
        maybeProbe();
    }

    private boolean ensureP2p() {
        if (this.p2p != null) {
            return true;
        }
        this.p2p = (WifiP2pManager) this.act.getSystemService("wifip2p");
        if (this.p2p == null) {
            this.statusText.setText("This phone has no Wi-Fi Direct.");
            return false;
        }
        this.p2pChannel = this.p2p.initialize(this.act, this.act.getMainLooper(), null);
        return true;
    }

    private boolean ensureNearbyPermissions() {
        ArrayList arrayList = new ArrayList();
        if (Build.VERSION.SDK_INT >= 33) {
            if (this.act.checkSelfPermission("android.permission.NEARBY_WIFI_DEVICES") != 0) {
                arrayList.add("android.permission.NEARBY_WIFI_DEVICES");
            }
        } else if (this.act.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") != 0) {
            arrayList.add("android.permission.ACCESS_FINE_LOCATION");
        }
        if (this.act.checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
            arrayList.add("android.permission.RECORD_AUDIO");
        }
        if (arrayList.isEmpty()) {
            return true;
        }
        this.act.requestPermissions((String[]) arrayList.toArray(new String[0]), 7701);
        Toast.makeText(this.act, "Grant the permissions, then tap again.", 1).show();
        return false;
    }

    private void registerP2pReceiver() {
        if (!ensureP2p() || this.p2pReceiver != null) {
            return;
        }
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.net.wifi.p2p.PEERS_CHANGED");
        intentFilter.addAction("android.net.wifi.p2p.CONNECTION_STATE_CHANGE");
        this.p2pReceiver = new AnonymousClass12();
        this.act.registerReceiver(this.p2pReceiver, intentFilter);
        if (this.lan == null) {
            this.lan = new LanDiscovery();
            this.lan.startListening(new LanDiscovery.FoundListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda23
                @Override // app.control.launcher.LanDiscovery.FoundListener
                public final void onFound(String str, InetAddress inetAddress) {
                    WalkiePage.this.lambda$registerP2pReceiver$45(str, inetAddress);
                }
            });
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.WalkiePage$12, reason: invalid class name */
    class AnonymousClass12 extends BroadcastReceiver {
        AnonymousClass12() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("android.net.wifi.p2p.PEERS_CHANGED".equals(action)) {
                WalkiePage.this.p2p.requestPeers(WalkiePage.this.p2pChannel, new WifiP2pManager.PeerListListener() { // from class: app.control.launcher.WalkiePage$12$$ExternalSyntheticLambda0
                    @Override // android.net.wifi.p2p.WifiP2pManager.PeerListListener
                    public final void onPeersAvailable(WifiP2pDeviceList wifiP2pDeviceList) {
                        AnonymousClass12.this.lambda$onReceive$0(wifiP2pDeviceList);
                    }
                });
            } else if ("android.net.wifi.p2p.CONNECTION_STATE_CHANGE".equals(action)) {
                WalkiePage.this.p2p.requestConnectionInfo(WalkiePage.this.p2pChannel, new WifiP2pManager.ConnectionInfoListener() { // from class: app.control.launcher.WalkiePage$12$$ExternalSyntheticLambda1
                    @Override // android.net.wifi.p2p.WifiP2pManager.ConnectionInfoListener
                    public final void onConnectionInfoAvailable(WifiP2pInfo wifiP2pInfo) {
                        AnonymousClass12.this.lambda$onReceive$1(wifiP2pInfo);
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$0(WifiP2pDeviceList wifiP2pDeviceList) {
            WalkiePage.this.peers.clear();
            WalkiePage.this.peers.addAll(wifiP2pDeviceList.getDeviceList());
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onReceive$1(WifiP2pInfo wifiP2pInfo) {
            if (wifiP2pInfo.groupFormed && !wifiP2pInfo.isGroupOwner && WalkiePage.this.mesh == null) {
                WalkiePage.this.stopLocalSessions();
                WalkiePage.this.mesh = WalkiePage.this.newMeshSession("Nearby mesh");
                WalkiePage.this.meshHost = false;
                WalkiePage.this.mesh.connectToHost(wifiP2pInfo.groupOwnerAddress);
                WalkiePage.this.statusText.setText("Joined the mesh group on channel " + WalkiePage.this.channelNumber + ".");
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerP2pReceiver$45(String str, InetAddress inetAddress) {
        this.lanFoundName = str;
        this.lanFoundAddr = inetAddress;
        this.lanFoundTs = System.currentTimeMillis();
    }

    /* JADX INFO: renamed from: app.control.launcher.WalkiePage$13, reason: invalid class name */
    class AnonymousClass13 implements BtWalkie.Listener {
        AnonymousClass13() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onState$0(String str) {
            WalkiePage.this.statusText.setText("Bluetooth: " + str);
        }

        @Override // app.control.launcher.BtWalkie.Listener
        public void onState(final String str) {
            WalkiePage.this.ui.post(new Runnable() { // from class: app.control.launcher.WalkiePage$13$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass13.this.lambda$onState$0(str);
                }
            });
        }

        @Override // app.control.launcher.BtWalkie.Listener
        public void onPeer(final String str) {
            WalkiePage.this.btLive = true;
            WalkiePage.this.saveWalkieState("live via Bluetooth with " + str);
            WalkiePage.this.ui.post(new Runnable() { // from class: app.control.launcher.WalkiePage$13$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass13.this.lambda$onPeer$1(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onPeer$1(String str) {
            WalkiePage.this.lastBtPeer = str != null ? str : "";
            WalkiePage.this.membersText.setText("Bluetooth: paired with " + str + ".");
            WalkiePage.this.applyModeDecision();
            WalkiePage.this.tryFlushOutbox();
        }

        @Override // app.control.launcher.BtWalkie.Listener
        public void onSpurtStart(final String str, BridgeRule.Relayed relayed, final String str2) {
            WalkiePage.this.btDecoder = new Adpcm();
            synchronized (WalkiePage.this.btSpurtLock) {
                WalkiePage.this.btSpurtAdpcm.reset();
                WalkiePage.this.btSpurtTalker = str;
                WalkiePage.this.btSpurtMeta = relayed;
                WalkiePage.this.btSpurtMid = str2 == null ? "" : str2;
                WalkiePage.this.btSpurtOverflow = false;
            }
            WalkiePage.this.ui.post(new Runnable() { // from class: app.control.launcher.WalkiePage$13$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass13.this.lambda$onSpurtStart$2(str2, str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onSpurtStart$2(String str, String str2) {
            WalkiePage.this.markLocalPlayed(str);
            WalkiePage.this.talkerText.setText(str2 + " is talking (Bluetooth burst)…");
            WalkiePage.this.startPlayTrack();
            MessageNotifier.talkingStart(WalkiePage.this.act, WalkiePage.this.channelNumber, WalkiePage.this.channelLabel(), str2, str);
        }

        @Override // app.control.launcher.BtWalkie.Listener
        public void onFrame(byte[] bArr) {
            if (WalkiePage.this.btDecoder == null) {
                return;
            }
            short[] sArrDecode = WalkiePage.this.btDecoder.decode(bArr, bArr.length * 2);
            byte[] bArr2 = new byte[sArrDecode.length * 2];
            for (int i = 0; i < sArrDecode.length; i++) {
                int i2 = i * 2;
                bArr2[i2] = (byte) (sArrDecode[i] & 255);
                bArr2[i2 + 1] = (byte) ((sArrDecode[i] >> 8) & 255);
            }
            WalkiePage.this.enqueueLivePcm(bArr2);
            synchronized (WalkiePage.this.btSpurtLock) {
                if (WalkiePage.this.btSpurtOverflow) {
                    return;
                }
                if (WalkiePage.this.btSpurtAdpcm.size() + bArr.length <= WalkiePage.MAX_BRIDGE_SPURT_ADPCM) {
                    WalkiePage.this.btSpurtAdpcm.write(bArr, 0, bArr.length);
                } else {
                    WalkiePage.this.btSpurtOverflow = true;
                }
            }
        }

        @Override // app.control.launcher.BtWalkie.Listener
        public void onSpurtEnd() {
            final byte[] byteArray;
            final String str;
            final BridgeRule.Relayed relayed;
            final String str2;
            final boolean z;
            synchronized (WalkiePage.this.btSpurtLock) {
                byteArray = WalkiePage.this.btSpurtAdpcm.toByteArray();
                str = WalkiePage.this.btSpurtTalker;
                relayed = WalkiePage.this.btSpurtMeta;
                str2 = WalkiePage.this.btSpurtMid;
                z = WalkiePage.this.btSpurtOverflow;
                WalkiePage.this.btSpurtAdpcm.reset();
                WalkiePage.this.btSpurtTalker = "";
                WalkiePage.this.btSpurtMeta = null;
                WalkiePage.this.btSpurtMid = "";
                WalkiePage.this.btSpurtOverflow = false;
            }
            WalkiePage.this.ui.post(new Runnable() { // from class: app.control.launcher.WalkiePage$13$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass13.this.lambda$onSpurtEnd$3(str, str2, relayed, z, byteArray);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onSpurtEnd$3(String str, String str2, BridgeRule.Relayed relayed, boolean z, byte[] bArr) {
            WalkiePage.this.beep();
            WalkiePage.this.talkerText.setText("");
            WalkiePage.this.stopPlayTrack();
            MessageNotifier.talkingEnd(WalkiePage.this.act, WalkiePage.this.channelNumber, str, str2);
            if (!str.isEmpty()) {
                MessageNotifier.notifyWalkie(WalkiePage.this.act, WalkiePage.this.channelNumber, WalkiePage.this.channelLabel(), str, null, BridgeRule.localArrivalBid(str2, relayed), false);
            }
            if (!z && bArr.length > 0 && !str.isEmpty()) {
                WalkiePage.this.bridgeBtVoice(bArr, str, relayed, str2);
            }
        }

        @Override // app.control.launcher.BtWalkie.Listener
        public void onText(final String str, final String str2, final boolean z, final BridgeRule.Relayed relayed, final String str3, final String str4, final String str5, final boolean z2) {
            WalkiePage.this.ui.post(new Runnable() { // from class: app.control.launcher.WalkiePage$13$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass13.this.lambda$onText$4(str3, relayed, str, str2, z, str4, str5, z2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onText$4(String str, BridgeRule.Relayed relayed, String str2, String str3, boolean z, String str4, String str5, boolean z2) {
            String strLocalArrivalBid = BridgeRule.localArrivalBid(str, relayed);
            if (BridgeRule.entryWithBid(WalkieStore.thread(WalkiePage.this.act, WalkiePage.this.identity), strLocalArrivalBid)) {
                return;
            }
            JSONObject jSONObjectEntry = WalkieStore.entry("text", str2, str3, "", 0, "Bluetooth", false, SentReplies.SENT);
            if (z) {
                WalkiePage.markLowData(jSONObjectEntry);
            }
            WalkiePage.markWordNote(jSONObjectEntry, str4);
            WalkiePage.stampReceivedWire(jSONObjectEntry, str5, z2, str4, str3);
            if (relayed != null) {
                BridgeRule.stampRelayedEntry(jSONObjectEntry, relayed);
            } else {
                BridgeRule.stampBid(jSONObjectEntry, strLocalArrivalBid);
            }
            BridgeRule.markBridgeSeen(jSONObjectEntry);
            WalkiePage.this.appendEntry(jSONObjectEntry);
            MessageNotifier.notifyWalkie(WalkiePage.this.act, WalkiePage.this.channelNumber, WalkiePage.this.channelLabel(), jSONObjectEntry.optString("from"), WalkiePage.notifyPreview(str3), strLocalArrivalBid, false);
            WalkiePage.this.maybeSpeak(jSONObjectEntry.optString("from"), jSONObjectEntry.optString("sender"), str3, jSONObjectEntry);
            WalkiePage.this.bridgeLocalText(BridgeRule.Transport.BLUETOOTH, jSONObjectEntry, str3, z, relayed);
        }
    }

    private BluetoothAdapter btAdapter() {
        BluetoothManager bluetoothManager = (BluetoothManager) this.act.getSystemService("bluetooth");
        if (bluetoothManager != null) {
            return bluetoothManager.getAdapter();
        }
        return null;
    }

    private boolean ensureBtPermissions() {
        if (Build.VERSION.SDK_INT >= 31) {
            ArrayList arrayList = new ArrayList();
            if (this.act.checkSelfPermission("android.permission.BLUETOOTH_CONNECT") != 0) {
                arrayList.add("android.permission.BLUETOOTH_CONNECT");
            }
            if (this.act.checkSelfPermission("android.permission.BLUETOOTH_SCAN") != 0) {
                arrayList.add("android.permission.BLUETOOTH_SCAN");
            }
            if (!arrayList.isEmpty()) {
                this.act.requestPermissions((String[]) arrayList.toArray(new String[0]), 7702);
                Toast.makeText(this.act, "Grant Bluetooth permission, then tap again.", 1).show();
                return false;
            }
        }
        return true;
    }

    private void btListen() {
        BluetoothAdapter bluetoothAdapterBtAdapter = btAdapter();
        if (bluetoothAdapterBtAdapter == null || !bluetoothAdapterBtAdapter.isEnabled()) {
            Toast.makeText(this.act, "Bluetooth is off.", 1).show();
            return;
        }
        if (ensureBtPermissions()) {
            stopLocalSessions();
            this.bt = new BtWalkie(myName(), this.identity, this.btListener);
            this.bt.listen(bluetoothAdapterBtAdapter);
            this.statusText.setText("Bluetooth: listening for a phone on channel " + this.channelNumber + "…");
        }
    }

    private void btConnectDialog() {
        final BluetoothAdapter bluetoothAdapterBtAdapter = btAdapter();
        if (bluetoothAdapterBtAdapter == null || !bluetoothAdapterBtAdapter.isEnabled()) {
            Toast.makeText(this.act, "Bluetooth is off.", 1).show();
            return;
        }
        if (ensureBtPermissions()) {
            try {
                Set<BluetoothDevice> bondedDevices = bluetoothAdapterBtAdapter.getBondedDevices();
                if (bondedDevices == null || bondedDevices.isEmpty()) {
                    Toast.makeText(this.act, "No paired phones — pair in system Settings first.", 1).show();
                    return;
                }
                final ArrayList arrayList = new ArrayList(bondedDevices);
                String[] strArr = new String[arrayList.size()];
                for (int i = 0; i < arrayList.size(); i++) {
                    String name = ((BluetoothDevice) arrayList.get(i)).getName();
                    if (name == null) {
                        name = ((BluetoothDevice) arrayList.get(i)).getAddress();
                    }
                    strArr[i] = name;
                }
                CustomIcons291.decorateWalkieDialog292(Ui.dialogBuilder(this.act).setTitle("Connect to which paired phone?").setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda12
                    @Override // android.content.DialogInterface.OnClickListener
                    public final void onClick(DialogInterface dialogInterface, int i2) {
                        WalkiePage.this.lambda$btConnectDialog$46(bluetoothAdapterBtAdapter, arrayList, dialogInterface, i2);
                    }
                }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show());
            } catch (SecurityException e) {
                Toast.makeText(this.act, "Bluetooth permission needed.", 1).show();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$btConnectDialog$46(BluetoothAdapter bluetoothAdapter, List list, DialogInterface dialogInterface, int i) {
        stopLocalSessions();
        this.bt = new BtWalkie(myName(), this.identity, this.btListener);
        this.bt.connect(bluetoothAdapter, (BluetoothDevice) list.get(i));
    }

    private GradientDrawable pttDrawable(boolean z) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(1);
        if (z) {
            gradientDrawable.setColor(Ui.ACCENT);
            gradientDrawable.setStroke(Ui.dp(this.act, 3.0f), Ui.ACCENT);
        } else {
            gradientDrawable.setColor(Ui.PTT_BG);
            gradientDrawable.setStroke(Ui.dp(this.act, 3.0f), Ui.PTT_LINE);
        }
        return gradientDrawable;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void markLocalPlayed(String str) {
        if (str == null || str.isEmpty()) {
            return;
        }
        this.localPlayedSpurtMids.add(str);
        while (this.localPlayedSpurtMids.size() > 32) {
            Iterator<String> it = this.localPlayedSpurtMids.iterator();
            it.next();
            it.remove();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startPlayTrack() {
        // 3.379: shared jitter player (prebuffer + concealment
        // + drain) replaces the starve-prone direct track.
        this.livePlaying = true;
        LiveAudio379.begin(this.act);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:19:0x0034  */
    /* JADX WARN: Code duplicated, block: B:30:? A[RETURN, SYNTHETIC] */
    public /* synthetic */ void lambda$startPlayTrack$47(AudioTrack audioTrack) {
        while (true) {
            if (!this.livePlaying && this.liveQueue.isEmpty()) {
                break;
            }
            try {
                byte[] bArrPoll = this.liveQueue.poll(50L, TimeUnit.MILLISECONDS);
                if (bArrPoll != null) {
                    try {
                        audioTrack.write(bArrPoll, 0, bArrPoll.length);
                    } catch (Exception e) {
                        try {
                            audioTrack.stop();
                            audioTrack.release();
                        } catch (Exception e2) {
                        }
                        if (this.playTrack == audioTrack) {
                            this.playTrack = null;
                        }
                    }
                }
            } catch (InterruptedException e3) {
            }
        }
        audioTrack.stop();
        audioTrack.release();
        if (this.playTrack == audioTrack) {
            this.playTrack = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void enqueueLivePcm(byte[] bArr) {
        // 3.379: no drop-oldest at 8 chunks; the jitter
        // player caps at ~4s of queued audio.
        LiveAudio379.enqueue(this.act, bArr,
                this.channelNumber);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stopPlayTrack() {
        this.livePlaying = false;
        // 3.379: drain queued + in-track audio before
        // pausing; live hold released by the player after
        // its idle window.
        LiveAudio379.endOfSpurt();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void beep() {
        if (this.tones != null) {
            this.tones.startTone(24, 110);
        }
    }

    private void startSpurt() {
        startSpurtInternal(false);
    }

    private void startLowDataSpurt() {
        if (this.recording) {
            return;
        }
        if (this.transcribing) {
            Toast.makeText(this.act, "Still transcribing the last one — a moment.", 0).show();
        } else if (!SpeechTranscriber.isModelReady(this.act)) {
            Toast.makeText(this.act, "Download the speech model first — it's in the radio menu.", 1).show();
            refreshModeSection();
        } else {
            startSpurtInternal(true);
        }
    }

    private void startSpurtInternal(boolean z) {
        if (this.recording) {
            return;
        }
        stopScan();
        if (this.act.checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
            this.act.requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 7703);
            Toast.makeText(this.act, "Microphone permission needed for push-to-talk.", 1).show();
            return;
        }
        this.recording = true;
        this.lowDataRecording = z;
        this.spurtPcm.reset();
        this.spurtMid = UUID.randomUUID().toString();
        this.pttButton.setText(z ? "LISTENING" : "TALKING");
        this.pttButton.setTextColor(Ui.ACCENT_INK);
        this.pttButton.setBackground(pttDrawable(true));
        this.btEncoder = new Adpcm();
        this.btPending.reset();
        this.relayLiveActive = !z && relayOnline();
        SfuWalkie.setTransmitting(!z);
        if (this.relayLiveActive) {
            this.relayLiveEncoder = new Adpcm();
            // 3.380: Opus 12kbps if the codec starts;
            // null = ADPCM fallback for this spurt.
            // 3.383: bitrate from measured link
            // speed (auto/fixed/low setting).
            this.relayOpusEncoder380 =
                    OpusLive380.Encoder.create(
                            WalkieAdaptive383
                                    .bitrate(this.act));
            OwnLog.log(this.act, "walkie-opus-385",
                    OpusLive380.lastEncoderAudit385);
            this.relayLivePcm.reset();
            this.relayLiveSeq = 0;
            this.relayLiveSpurtMid = this.spurtMid;
            this.relayLiveChannel = this.relayChannelId;
            this.relayLiveKey = this.relayKeyBytes;
        }
        if (!z) {
            if (this.meshLive && this.mesh != null) {
                this.mesh.beginSpurt(this.spurtMid);
            }
            if (this.btLive && this.bt != null) {
                this.bt.sendSpurtStart(this.spurtMid);
            }
        } else {
            this.statusText.setText("Listening — release to transcribe on this phone.");
        }
        this.recorder = new AudioRecord(1, 16000, 16, 2, Math.max(AudioRecord.getMinBufferSize(16000, 16, 2), 16000));
        this.recorder.startRecording();
        this.recordThread = new Thread(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda58
            @Override // java.lang.Runnable
            public final void run() {
                WalkiePage.this.lambda$startSpurtInternal$48();
            }
        }, "ptt-record");
        this.recordThread.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startSpurtInternal$48() {
        short[] sArr = new short[MLDSAEngine.DilithiumPolyT1PackedBytes];
        while (this.recording) {
            int i = this.recorder.read(sArr, 0, MLDSAEngine.DilithiumPolyT1PackedBytes);
            if (i > 0) {
                int i2 = i * 2;
                byte[] bArr = new byte[i2];
                for (int i3 = 0; i3 < i; i3++) {
                    int i4 = i3 * 2;
                    bArr[i4] = (byte) (sArr[i3] & 255);
                    bArr[i4 + 1] = (byte) ((sArr[i3] >> 8) & 255);
                }
                synchronized (this.spurtPcm) {
                    this.spurtPcm.write(bArr, 0, i2);
                }
                if (this.lowDataRecording) {
                    continue;
                } else {
                    if (this.meshLive && this.mesh != null) {
                        this.mesh.sendVoice(bArr);
                    }
                    if (this.btLive && this.bt != null) {
                        this.btPending.write(bArr, 0, i2);
                        while (this.btPending.size() >= 640) {
                            byte[] byteArray = this.btPending.toByteArray();
                            this.btPending.reset();
                            if (byteArray.length > 640) {
                                this.btPending.write(byteArray, 640, byteArray.length - 640);
                            }
                            short[] sArr2 = new short[MLDSAEngine.DilithiumPolyT1PackedBytes];
                            for (int i5 = 0; i5 < 320; i5++) {
                                int i6 = i5 * 2;
                                sArr2[i5] = (short) ((byteArray[i6 + 1] << 8) | (byteArray[i6] & 255));
                            }
                            this.bt.sendFrame(this.btEncoder.encode(sArr2));
                        }
                    }
                    if (this.relayLiveActive) {
                        synchronized (this.relayLivePcm) {
                            this.relayLivePcm.write(bArr, 0, i2);
                        }
                        postReadyRelayLiveChunks(false, null, false);
                    } else {
                        continue;
                    }
                }
            }
        }
    }

    private void stopSpurt() {
        byte[] byteArray;
        boolean z;
        if (this.recording) {
            boolean z2 = this.lowDataRecording;
            boolean z3 = false;
            this.recording = false;
            SfuWalkie.setTransmitting(false);
            this.lowDataRecording = false;
            this.pttButton.setText("HOLD TO\nTALK");
            this.pttButton.setTextColor(Ui.ACCENT);
            this.pttButton.setBackground(pttDrawable(false));
            if (this.recorder != null) {
                try {
                    this.recorder.stop();
                    this.recorder.release();
                } catch (Exception e) {
                }
                this.recorder = null;
            }
            if (this.recordThread != null) {
                try {
                    this.recordThread.join(400L);
                } catch (Exception e2) {
                }
                this.recordThread = null;
            }
            if (!z2) {
                if (this.btLive && this.bt != null && this.btEncoder != null && this.btPending.size() > 0) {
                    byte[] byteArray2 = this.btPending.toByteArray();
                    this.btPending.reset();
                    int length = byteArray2.length / 2;
                    short[] sArr = new short[length];
                    for (int i = 0; i < length; i++) {
                        int i2 = i * 2;
                        sArr[i] = (short) ((byteArray2[i2 + 1] << 8) | (byteArray2[i2] & 255));
                    }
                    this.bt.sendFrame(this.btEncoder.encode(sArr));
                }
                if (this.meshLive && this.mesh != null) {
                    this.mesh.endSpurt();
                }
                if (this.btLive && this.bt != null) {
                    this.bt.sendSpurtEnd();
                }
            }
            synchronized (this.spurtPcm) {
                byteArray = this.spurtPcm.toByteArray();
            }
            int length2 = byteArray.length / 2;
            if (length2 < 3200) {
                this.relayLiveActive = false;
                this.relayLivePcm.reset();
                Toast.makeText(this.act, "Too short — hold a moment longer.", 0).show();
                return;
            }
            if (z2) {
                this.relayLiveActive = false;
                transcribeSpurt(byteArray);
                return;
            }
            short[] sArr2 = new short[length2];
            for (int i3 = 0; i3 < length2; i3++) {
                int i4 = i3 * 2;
                sArr2[i3] = (short) ((byteArray[i4 + 1] << 8) | (byteArray[i4] & 255));
            }
            byte[] bArrEncodeBurst = Adpcm.encodeBurst(sArr2);
            ArrayList arrayList = new ArrayList();
            if (this.meshLive) {
                arrayList.add(this.sessionRoad);
            }
            if (this.btLive) {
                arrayList.add("Bluetooth");
            }
            if (relayOnline()) {
                arrayList.add("Internet");
            }
            JSONObject jSONObjectEntry = WalkieStore.entry(WalkieMode.STORE_VOICE, myName(), "", "", length2, String.join(" · ", arrayList), true, arrayList.isEmpty() ? "on this phone only" : SentReplies.SENT);
            this.voiceCache.put(Long.valueOf(jSONObjectEntry.optLong("ts")), bArrEncodeBurst);
            appendEntry(jSONObjectEntry);
            beep();
            if (relayOnline() && this.relayLiveActive && this.spurtMid.equals(this.relayLiveSpurtMid)) {
                if (arrayList.size() <= 1) {
                    z = false;
                } else {
                    z = true;
                }
                postReadyRelayLiveChunks(true, jSONObjectEntry, z);
                this.relayLiveActive = false;
            } else if (relayOnline()) {
                if (arrayList.size() > 1) {
                    z3 = true;
                }
                postBurstToRelay(jSONObjectEntry, bArrEncodeBurst, z3, this.spurtMid);
            }
            this.spurtMid = "";
        }
    }

    private void transcribeSpurt(byte[] bArr) {
        this.transcribing = true;
        this.statusText.setText("Transcribing on this phone…");
        this.transcriber.transcribe(this.act, bArr, new SpeechTranscriber.TranscribeCb() { // from class: app.control.launcher.WalkiePage.14
            @Override // app.control.launcher.SpeechTranscriber.TranscribeCb
            public void onResult(VoskResult voskResult) {
                WalkiePage.this.transcribing = false;
                switch (AnonymousClass20.$SwitchMap$app$control$launcher$VoskResult$Status[voskResult.status.ordinal()]) {
                    case 1:
                        WalkiePage.this.showLowDataSendDialog(voskResult);
                        break;
                    case 2:
                        WalkiePage.this.statusText.setText(WalkiePage.this.channelStatusLine());
                        Toast.makeText(WalkiePage.this.act, "No speech heard — try again, closer to the mic.", 1).show();
                        break;
                    case 3:
                        WalkiePage.this.statusText.setText(WalkiePage.this.channelStatusLine());
                        Toast.makeText(WalkiePage.this.act, "Transcription failed — the result couldn't be read. Try again.", 1).show();
                        break;
                }
            }

            @Override // app.control.launcher.SpeechTranscriber.TranscribeCb
            public void onError(String str) {
                WalkiePage.this.transcribing = false;
                WalkiePage.this.statusText.setText(WalkiePage.this.channelStatusLine());
                Toast.makeText(WalkiePage.this.act, "Transcription failed: " + str, 1).show();
            }
        });
    }

    /* JADX INFO: renamed from: app.control.launcher.WalkiePage$20, reason: invalid class name */
    static /* synthetic */ class AnonymousClass20 {
        static /* synthetic */ int[] $SwitchMap$app$control$launcher$AutoRoads$LocalRoad;
        static /* synthetic */ int[] $SwitchMap$app$control$launcher$SubscriptionPolicy$ChannelState;
        static final /* synthetic */ int[] $SwitchMap$app$control$launcher$VoskResult$Status = new int[VoskResult.Status.values().length];

        static {
            try {
                $SwitchMap$app$control$launcher$VoskResult$Status[VoskResult.Status.OK.ordinal()] = 1;
            } catch (NoSuchFieldError e) {
            }
            try {
                $SwitchMap$app$control$launcher$VoskResult$Status[VoskResult.Status.EMPTY.ordinal()] = 2;
            } catch (NoSuchFieldError e2) {
            }
            try {
                $SwitchMap$app$control$launcher$VoskResult$Status[VoskResult.Status.FAILED.ordinal()] = 3;
            } catch (NoSuchFieldError e3) {
            }
            $SwitchMap$app$control$launcher$AutoRoads$LocalRoad = new int[AutoRoads.LocalRoad.values().length];
            try {
                $SwitchMap$app$control$launcher$AutoRoads$LocalRoad[AutoRoads.LocalRoad.LAN.ordinal()] = 1;
            } catch (NoSuchFieldError e4) {
            }
            try {
                $SwitchMap$app$control$launcher$AutoRoads$LocalRoad[AutoRoads.LocalRoad.BLUETOOTH.ordinal()] = 2;
            } catch (NoSuchFieldError e5) {
            }
            $SwitchMap$app$control$launcher$SubscriptionPolicy$ChannelState = new int[SubscriptionPolicy.ChannelState.values().length];
            try {
                $SwitchMap$app$control$launcher$SubscriptionPolicy$ChannelState[SubscriptionPolicy.ChannelState.BLOCKED_NOT_MEMBER.ordinal()] = 1;
            } catch (NoSuchFieldError e6) {
            }
            try {
                $SwitchMap$app$control$launcher$SubscriptionPolicy$ChannelState[SubscriptionPolicy.ChannelState.BLOCKED_NOT_FOUND.ordinal()] = 2;
            } catch (NoSuchFieldError e7) {
            }
            try {
                $SwitchMap$app$control$launcher$SubscriptionPolicy$ChannelState[SubscriptionPolicy.ChannelState.RATE_LIMITED.ordinal()] = 3;
            } catch (NoSuchFieldError e8) {
            }
            try {
                $SwitchMap$app$control$launcher$SubscriptionPolicy$ChannelState[SubscriptionPolicy.ChannelState.OFFLINE.ordinal()] = 4;
            } catch (NoSuchFieldError e9) {
            }
            try {
                $SwitchMap$app$control$launcher$SubscriptionPolicy$ChannelState[SubscriptionPolicy.ChannelState.OK.ordinal()] = 5;
            } catch (NoSuchFieldError e10) {
            }
            try {
                $SwitchMap$app$control$launcher$SubscriptionPolicy$ChannelState[SubscriptionPolicy.ChannelState.UNKNOWN.ordinal()] = 6;
            } catch (NoSuchFieldError e11) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showLowDataSendDialog(VoskResult voskResult) {
        String str;
        this.statusText.setText(channelStatusLine());
        final EditText editTextInput = Ui.input(this.act, "What you said");
        editTextInput.setSingleLine(false);
        editTextInput.setMinLines(2);
        editTextInput.setText(voskResult.text);
        editTextInput.setSelection(voskResult.text.length());
        if (voskResult.hasWords && voskResult.meanConf < 0.5f) {
            str = "The transcription is uncertain — check the words before sending.\n\n";
        } else {
            str = "";
        }
        CustomIcons291.decorateWalkieDialog292(Ui.dialogBuilder(this.act).setTitle("Send as a low-data message?").setMessage(str + "Only the text is sent. The other phone reads it aloud in a synthetic voice profile — not your real voice.").setView(editTextInput).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Send", new DialogInterface.OnClickListener() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda48
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                WalkiePage.this.lambda$showLowDataSendDialog$49(editTextInput, dialogInterface, i);
            }
        }).show());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showLowDataSendDialog$49(EditText editText, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (!strTrim.isEmpty()) {
            sendChannelText(strTrim, true);
        }
    }

    private synchronized void postReadyRelayLiveChunks(boolean z, JSONObject jSONObject, boolean z2) {
        int size;
        if (this.relayLiveActive) {
            while (true) {
                synchronized (this.relayLivePcm) {
                    size = this.relayLivePcm.size() / 2;
                }
                int chunkSamples380 =
                        this.relayOpusEncoder380 != null
                                ? WalkieAdaptive383
                                        .chunkSamples(
                                                this.act)
                                : 2560;
                if (size <= chunkSamples380) {
                    break;
                } else {
                    postOneRelayLiveChunk(chunkSamples380, false, null, false);
                }
            }
            if (!z || size <= 0) {
                if (z && this.relayOpusEncoder380 != null) {
                    this.relayOpusEncoder380.release();
                    this.relayOpusEncoder380 = null;
                }
                return;
            }
            postOneRelayLiveChunk(size, true, jSONObject, z2);
            if (this.relayOpusEncoder380 != null) {
                this.relayOpusEncoder380.release();
                this.relayOpusEncoder380 = null;
            }
        }
    }

    private void postOneRelayLiveChunk(int i, boolean z, JSONObject jSONObject, boolean z2) {
        byte[] bArr;
        int i2;
        String strB64Std;
        synchronized (this.relayLivePcm) {
            byte[] byteArray = this.relayLivePcm.toByteArray();
            int i3 = i * 2;
            bArr = new byte[i3];
            System.arraycopy(byteArray, 0, bArr, 0, i3);
            this.relayLivePcm.reset();
            if (byteArray.length > i3) {
                this.relayLivePcm.write(byteArray, i3, byteArray.length - i3);
            }
        }
        short[] sArr = new short[i];
        for (i2 = 0; i2 < i; i2++) {
            int i4 = i2 * 2;
            sArr[i2] = (short) ((bArr[i4 + 1] << 8) | (bArr[i4] & 255));
        }
        // 3.380: Opus 12kbps 80ms chunks when the
        // codec is live (~120B/chunk); else 3.379
        // 8kHz ADPCM 160ms fallback.
        byte[] bArrBuildPayload = null;
        if (this.relayOpusEncoder380 != null) {
            byte[] framed = this.relayOpusEncoder380
                    .encodeChunk(sArr, i);
            if (framed != null) {
                bArrBuildPayload = LiveRelay
                        .buildPayloadOpus(
                                this.relayLiveSpurtMid,
                                this.relayLiveSeq, z, i,
                                framed,
                                this.relayOpusEncoder380
                                        .sampleRate);
            } else {
                this.relayOpusEncoder380.release();
                this.relayOpusEncoder380 = null;
            }
        }
        if (bArrBuildPayload == null) {
            short[] sArr8 = LiveRelay.downsample16to8(sArr);
            bArrBuildPayload = LiveRelay.buildPayload(this.relayLiveSpurtMid, this.relayLiveSeq, z, sArr8.length, this.relayLiveEncoder.encode(sArr8), LiveRelay.LIVE_RATE);
        }
        if (bArrBuildPayload == null) {
            return;
        }
        String strChunkCmid = LiveRelay.chunkCmid(this.relayLiveSpurtMid, this.relayLiveSeq, z);
        this.relayLiveSeq++;
        try {
            if (this.relayLiveKey != null) {
                strB64Std = RelayCrypto.seal(this.relayLiveKey, bArrBuildPayload);
            } else {
                strB64Std = RelayKeys.b64Std(bArrBuildPayload);
            }
            this.relayLivePostQueue.add(new PendingLivePost(this.relayLiveChannel, this.relayLiveSpurtMid, strChunkCmid, strB64Std, z, jSONObject, z2));
            drainRelayLivePosts();
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public synchronized void drainRelayLivePosts() {
        // 3.379: up to 4 chunk posts in flight. One-at-a-
        // time meant any HTTP round trip over the 250ms
        // chunk duration backed the queue up and delivered
        // audio in late bursts; the receiver assembler
        // already reorders by seq.
        while (this.relayLivePostInFlight379 < 6) {
        final PendingLivePost pendingLivePostPoll = this.relayLivePostQueue.poll();
        if (pendingLivePostPoll == null) {
            return;
        }
        this.relayLivePostInFlight379++;
        this.relayLivePostBusy = true;
        pendingLivePostPoll.startedAt383 =
                System.currentTimeMillis();
        RelayClient.post(this.act, pendingLivePostPoll.channel, pendingLivePostPoll.cmid, pendingLivePostPoll.blob, new RelayClient.Cb<RelayCore.PostResult>() { // from class: app.control.launcher.WalkiePage.15
            @Override // app.control.launcher.RelayClient.Cb
            public void ok(RelayCore.PostResult postResult) {
                WalkieAdaptive383.notePost(
                        WalkiePage.this.act,
                        System.currentTimeMillis()
                                - pendingLivePostPoll
                                        .startedAt383);
                WalkiePage.this.seenCmids.add(pendingLivePostPoll.cmid);
                if (pendingLivePostPoll.finalChunk && pendingLivePostPoll.entry != null) {
                    String strFinalCmid = LiveRelay.finalCmid(pendingLivePostPoll.spurtMid);
                    try {
                        pendingLivePostPoll.entry.put("cmid", strFinalCmid);
                        pendingLivePostPoll.entry.put("bid", BridgeRule.relayArrivalBid(strFinalCmid, null));
                    } catch (Exception e) {
                    }
                    WalkiePage.this.seenCmids.add(strFinalCmid);
                    WalkieStore.saveNow(WalkiePage.this.act);
                }
                synchronized (WalkiePage.this) {
                    WalkiePage.this.relayLivePostInFlight379--;
                    WalkiePage.this.relayLivePostBusy =
                            WalkiePage.this.relayLivePostInFlight379 > 0;
                }
                WalkiePage.this.drainRelayLivePosts();
            }

            @Override // app.control.launcher.RelayClient.Cb
            public void err(String str, String str2) {
                WalkieAdaptive383.notePost(
                        WalkiePage.this.act, -1L);
                if (pendingLivePostPoll.finalChunk && pendingLivePostPoll.entry != null && !pendingLivePostPoll.otherRoadsCarried) {
                    try {
                        pendingLivePostPoll.entry.put("state", "on this phone only");
                        pendingLivePostPoll.entry.put("road", "");
                    } catch (Exception e) {
                    }
                    WalkieStore.saveNow(WalkiePage.this.act);
                }
                synchronized (WalkiePage.this) {
                    WalkiePage.this.relayLivePostInFlight379--;
                    WalkiePage.this.relayLivePostBusy =
                            WalkiePage.this.relayLivePostInFlight379 > 0;
                }
                WalkiePage.this.drainRelayLivePosts();
            }
        });
        }
    }

    private void postBurstToRelay(final JSONObject jSONObject, byte[] bArr, final boolean z, String str) {
        String strB64Std;
        String str2 = this.relayChannelId;
        final String string = (str == null || str.isEmpty()) ? UUID.randomUUID().toString() : "m:" + str;
        try {
            if (this.relayKeyBytes != null) {
                strB64Std = RelayCrypto.seal(this.relayKeyBytes, bArr);
            } else {
                strB64Std = RelayKeys.b64Std(bArr);
            }
            RelayClient.post(this.act, str2, string, strB64Std, new RelayClient.Cb<RelayCore.PostResult>() { // from class: app.control.launcher.WalkiePage.16
                @Override // app.control.launcher.RelayClient.Cb
                public void ok(RelayCore.PostResult postResult) {
                    try {
                        jSONObject.put("cmid", string);
                        jSONObject.put("bid", BridgeRule.relayArrivalBid(string, null));
                    } catch (Exception e) {
                    }
                    WalkiePage.this.seenCmids.add(string);
                    WalkieStore.saveNow(WalkiePage.this.act);
                }

                @Override // app.control.launcher.RelayClient.Cb
                public void err(String str3, String str4) {
                    if (!z) {
                        try {
                            jSONObject.put("state", "on this phone only");
                            jSONObject.put("road", "");
                        } catch (Exception e) {
                        }
                        WalkieStore.saveNow(WalkiePage.this.act);
                        WalkiePage.this.threadAdapter.notifyDataSetChanged();
                    }
                }
            });
        } catch (Exception e) {
        }
    }

    private void playEntry(final JSONObject jSONObject) {
        Runnable runnable = jSONObject.optBoolean("mine") ? null : new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda35
            @Override // java.lang.Runnable
            public final void run() {
                WalkiePage.this.lambda$replayEntry$40(jSONObject);
            }
        };
        long jOptLong = jSONObject.optLong("ts");
        byte[] bArr = this.voiceCache.get(Long.valueOf(jOptLong));
        if (bArr != null) {
            playAdpcm(bArr, jSONObject.optInt("samples"), runnable);
            return;
        }
        String strOptString = jSONObject.optString("blob", "");
        if (!strOptString.isEmpty()) {
            try {
                byte[] bArrB64StdDecode = RelayKeys.b64StdDecode(strOptString);
                this.voiceCache.put(Long.valueOf(jOptLong), bArrB64StdDecode);
                playAdpcm(bArrB64StdDecode, jSONObject.optInt("samples"), runnable);
                return;
            } catch (Exception e) {
                Toast.makeText(this.act, "That burst's stored copy is unreadable.", 1).show();
                return;
            }
        }
        if (!jSONObject.optString("mxc", "").isEmpty()) {
            Toast.makeText(this.act, "That burst rode the old Matrix internet path — it can't be fetched now that Control runs on its own relay.", 1).show();
        } else {
            Toast.makeText(this.act, "That burst isn't stored on this phone.", 1).show();
        }
    }

    private void playAdpcm(byte[] bArr, int i, Runnable runnable) {
        VoicePlayer.playAdpcmMax(this.act, bArr, i, runnable);
    }

    private void sendChannelText(String str) {
        sendChannelText(str, false);
    }

    private void sendChannelText(String str, boolean z) {
        if (this.meshLive && this.mesh != null) {
            SentText sentTextSendText = this.mesh.sendText(str, z);
            JSONObject jSONObjectEntry = WalkieStore.entry("text", myName(), str, "", 0, this.sessionRoad, true, SentReplies.SENT);
            if (z) {
                markLowData(jSONObjectEntry);
            }
            WalkieStore.stampWire(jSONObjectEntry, sentTextSendText.wire, sentTextSendText.plainBytes, true);
            BridgeRule.stampBid(jSONObjectEntry, BridgeRule.localArrivalBid(sentTextSendText.mid, null));
            appendEntry(jSONObjectEntry);
            return;
        }
        if (this.btLive && this.bt != null) {
            SentText sentTextSendText2 = this.bt.sendText(str, z);
            JSONObject jSONObjectEntry2 = WalkieStore.entry("text", myName(), str, "", 0, "Bluetooth", true, SentReplies.SENT);
            if (z) {
                markLowData(jSONObjectEntry2);
            }
            WalkieStore.stampWire(jSONObjectEntry2, sentTextSendText2.wire, sentTextSendText2.plainBytes, true);
            BridgeRule.stampBid(jSONObjectEntry2, BridgeRule.localArrivalBid(sentTextSendText2.mid, null));
            appendEntry(jSONObjectEntry2);
            return;
        }
        JSONObject jSONObjectEntry3 = WalkieStore.entry("text", myName(), str, "", 0, "", true, "queued");
        if (z) {
            markLowData(jSONObjectEntry3);
        }
        appendEntry(jSONObjectEntry3);
        WalkieStore.queueText(this.act, this.identity, jSONObjectEntry3.optLong("ts"), str, z);
        if (relayOnline()) {
            sendTextViaRelay(jSONObjectEntry3, str, z);
        }
    }

    private void sendTextViaRelay(final JSONObject jSONObject, String str, boolean z) {
        String strB64Std;
        String str2 = this.relayChannelId;
        final String string = UUID.randomUUID().toString();
        try {
            LowDataEnvelope.Built builtBuildDetailed = LowDataEnvelope.buildDetailed(str, z, str2);
            byte[] bytes = builtBuildDetailed.envelope.getBytes(StandardCharsets.UTF_8);
            WalkieStore.stampWire(jSONObject, builtBuildDetailed.wire, str.getBytes(StandardCharsets.UTF_8).length, true);
            if (this.relayKeyBytes != null) {
                strB64Std = RelayCrypto.seal(this.relayKeyBytes, bytes);
            } else {
                strB64Std = RelayKeys.b64Std(bytes);
            }
            RelayClient.post(this.act, str2, string, strB64Std, new RelayClient.Cb<RelayCore.PostResult>() { // from class: app.control.launcher.WalkiePage.17
                @Override // app.control.launcher.RelayClient.Cb
                public void ok(RelayCore.PostResult postResult) {
                    try {
                        jSONObject.put("state", SentReplies.SENT);
                        jSONObject.put("road", "Internet");
                        jSONObject.put("cmid", string);
                        BridgeRule.stampBid(jSONObject, BridgeRule.relayArrivalBid(string, null));
                    } catch (Exception e) {
                    }
                    WalkiePage.this.seenCmids.add(string);
                    WalkieStore.removeQueued(WalkiePage.this.act, WalkiePage.this.identity, jSONObject.optLong("ts"));
                    WalkieStore.saveNow(WalkiePage.this.act);
                    WalkiePage.this.threadAdapter.notifyDataSetChanged();
                }

                @Override // app.control.launcher.RelayClient.Cb
                public void err(String str3, String str4) {
                }
            });
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void tryFlushOutbox() {
        List<JSONObject> listOutbox = WalkieStore.outbox(this.act, this.identity);
        if (listOutbox.isEmpty()) {
            return;
        }
        for (JSONObject jSONObject : listOutbox) {
            String strOptString = jSONObject.optString("text", "");
            long jOptLong = jSONObject.optLong("ts");
            boolean zOptBoolean = jSONObject.optBoolean("ld", false);
            if (this.meshLive && this.mesh != null) {
                SentText sentTextSendText = this.mesh.sendText(strOptString, zOptBoolean);
                markQueuedSent(jOptLong, this.sessionRoad, BridgeRule.localArrivalBid(sentTextSendText.mid, null), sentTextSendText);
                WalkieStore.removeQueued(this.act, this.identity, jOptLong);
            } else if (this.btLive && this.bt != null) {
                SentText sentTextSendText2 = this.bt.sendText(strOptString, zOptBoolean);
                markQueuedSent(jOptLong, "Bluetooth", BridgeRule.localArrivalBid(sentTextSendText2.mid, null), sentTextSendText2);
                WalkieStore.removeQueued(this.act, this.identity, jOptLong);
            } else if (relayOnline()) {
                for (JSONObject jSONObject2 : this.threadEntries) {
                    if (jSONObject2.optLong("ts") == jOptLong && "text".equals(jSONObject2.optString("kind"))) {
                        sendTextViaRelay(jSONObject2, strOptString, zOptBoolean);
                        break;
                    }
                }
            }
        }
    }

    private void markQueuedSent(long j, String str, String str2, SentText sentText) {
        for (JSONObject jSONObject : this.threadEntries) {
            if (jSONObject.optLong("ts") == j && "queued".equals(jSONObject.optString("state"))) {
                try {
                    jSONObject.put("state", SentReplies.SENT);
                    jSONObject.put("road", str);
                    if (sentText != null) {
                        WalkieStore.stampWire(jSONObject, sentText.wire, sentText.plainBytes, true);
                    }
                    if (str2 != null && !str2.isEmpty()) {
                        BridgeRule.stampBid(jSONObject, str2);
                    }
                } catch (Exception e) {
                }
            }
        }
        WalkieStore.saveNow(this.act);
        this.threadAdapter.notifyDataSetChanged();
    }

    private boolean holdsChannelKey() {
        return (Profile.isPrivate(this.slot) && this.relayKeyBytes == null) ? false : true;
    }

    private EnumSet<BridgeRule.Transport> connectedRoads() {
        EnumSet<BridgeRule.Transport> enumSetNoneOf = EnumSet.noneOf(BridgeRule.Transport.class);
        if (this.meshLive && this.mesh != null) {
            enumSetNoneOf.add(BridgeRule.Transport.MESH);
        }
        if (this.btLive && this.bt != null) {
            enumSetNoneOf.add(BridgeRule.Transport.BLUETOOTH);
        }
        if (relayOnline()) {
            enumSetNoneOf.add(BridgeRule.Transport.RELAY);
        }
        return enumSetNoneOf;
    }

    private EnumSet<BridgeRule.Transport> bridgeTargets(BridgeRule.Transport transport, BridgeRule.Relayed relayed, String str) {
        return BridgeRule.targets(transport, connectedRoads(), bridgingOn(), Profile.isPrivate(this.slot), holdsChannelKey(), (str == null || str.isEmpty() || !WalkieStore.hasForwardedBid(this.act, str)) ? false : true, this.recording || this.transcribing, relayed != null ? relayed.traversed : EnumSet.noneOf(BridgeRule.Transport.class));
    }

    private BridgeRule.Relayed forwardStamp(BridgeRule.Relayed relayed, String str, String str2, String str3, long j, BridgeRule.Transport transport) {
        if (relayed == null) {
            relayed = BridgeRule.Relayed.of(str, str2, str3, j, "", EnumSet.noneOf(BridgeRule.Transport.class));
        }
        return relayed.forwarded(myName(), transport);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bridgeLocalText(BridgeRule.Transport transport, JSONObject jSONObject, String str, boolean z, BridgeRule.Relayed relayed) {
        if (hasWordNote(jSONObject)) {
            return;
        }
        String strOptString = jSONObject.optString("bid", "");
        EnumSet<BridgeRule.Transport> enumSetBridgeTargets = bridgeTargets(transport, relayed, strOptString);
        if (enumSetBridgeTargets.isEmpty()) {
            return;
        }
        BridgeRule.Relayed relayedForwardStamp = forwardStamp(relayed, strOptString, jSONObject.optString("from"), jSONObject.optString("sender"), jSONObject.optLong("ts"), transport);
        try {
            jSONObject.put("trav", BridgeRule.travString(relayedForwardStamp.traversed));
        } catch (Exception e) {
        }
        WalkieStore.noteForwardedBid(this.act, relayedForwardStamp.bid);
        WalkieStore.saveNow(this.act);
        String strOptString2 = jSONObject.optString("from");
        if (enumSetBridgeTargets.contains(BridgeRule.Transport.RELAY)) {
            postBridgeToRelay(true, str, z, null, relayedForwardStamp);
        }
        if (enumSetBridgeTargets.contains(BridgeRule.Transport.MESH)) {
            forwardTextToMesh(str, z, relayedForwardStamp, strOptString2);
        }
        if (enumSetBridgeTargets.contains(BridgeRule.Transport.BLUETOOTH)) {
            forwardTextToBt(str, z, relayedForwardStamp, strOptString2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bridgeLocalVoice(BridgeRule.Transport transport, byte[] bArr, String str, BridgeRule.Relayed relayed, String str2) {
        int length = bArr.length / 2;
        if (length <= 0) {
            return;
        }
        short[] sArr = new short[length];
        for (int i = 0; i < length; i++) {
            int i2 = i * 2;
            sArr[i] = (short) ((bArr[i2 + 1] << 8) | (bArr[i2] & 255));
        }
        bridgeVoiceCommon(transport, Adpcm.encodeBurst(sArr), length, str, relayed, str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bridgeBtVoice(byte[] bArr, String str, BridgeRule.Relayed relayed, String str2) {
        bridgeVoiceCommon(BridgeRule.Transport.BLUETOOTH, bArr, bArr.length * 2, str, relayed, str2);
    }

    private void bridgeVoiceCommon(BridgeRule.Transport transport, byte[] bArr, int i, String str, BridgeRule.Relayed relayed, String str2) {
        String strLocalArrivalBid = BridgeRule.localArrivalBid(str2, relayed);
        EnumSet<BridgeRule.Transport> enumSetBridgeTargets = bridgeTargets(transport, relayed, strLocalArrivalBid);
        if (enumSetBridgeTargets.isEmpty()) {
            return;
        }
        String str3 = relayed != null ? relayed.origName : str;
        BridgeRule.Relayed relayedForwardStamp = forwardStamp(relayed, strLocalArrivalBid, str3, relayed != null ? relayed.origPub : "", (relayed == null || relayed.origTs <= 0) ? System.currentTimeMillis() : relayed.origTs, transport);
        String str4 = str3;
        JSONObject jSONObjectEntry = WalkieStore.entry(WalkieMode.STORE_VOICE, str3, "", "", i, transport == BridgeRule.Transport.MESH ? this.sessionRoad : "Bluetooth", false, SentReplies.SENT);
        if (relayed != null) {
            BridgeRule.stampRelayedEntry(jSONObjectEntry, relayed);
        }
        try {
            jSONObjectEntry.put("bid", relayedForwardStamp.bid);
            jSONObjectEntry.put("trav", BridgeRule.travString(relayedForwardStamp.traversed));
            jSONObjectEntry.put("blob", RelayKeys.b64Std(bArr));
        } catch (Exception e) {
        }
        BridgeRule.markBridgeSeen(jSONObjectEntry);
        this.voiceCache.put(Long.valueOf(jSONObjectEntry.optLong("ts")), bArr);
        appendEntry(jSONObjectEntry);
        MessageNotifier.notifyWalkie(this.act, this.channelNumber, channelLabel(), str4, null, strLocalArrivalBid, false);
        WalkieStore.noteForwardedBid(this.act, relayedForwardStamp.bid);
        WalkieStore.saveNow(this.act);
        if (enumSetBridgeTargets.contains(BridgeRule.Transport.RELAY)) {
            postBridgeToRelay(false, "", false, bArr, relayedForwardStamp);
        }
        if (enumSetBridgeTargets.contains(BridgeRule.Transport.MESH)) {
            forwardVoiceToMesh(bArr, relayedForwardStamp, str4);
        }
        if (enumSetBridgeTargets.contains(BridgeRule.Transport.BLUETOOTH)) {
            forwardVoiceToBt(bArr, relayedForwardStamp, str4);
        }
    }

    private void bridgeRelayEntry(JSONObject jSONObject, boolean z, String str, boolean z2, byte[] bArr, BridgeRule.Relayed relayed) {
        if (HistoryRule.isMine(jSONObject)) {
            return;
        }
        BridgeRule.markBridgeSeen(jSONObject);
        if (z && hasWordNote(jSONObject)) {
            WalkieStore.saveNow(this.act);
            return;
        }
        String strOptString = jSONObject.optString("bid", "");
        if (!strOptString.isEmpty()) {
            EnumSet<BridgeRule.Transport> enumSetBridgeTargets = bridgeTargets(BridgeRule.Transport.RELAY, relayed, strOptString);
            if (enumSetBridgeTargets.isEmpty()) {
                WalkieStore.saveNow(this.act);
                return;
            }
            BridgeRule.Relayed relayedForwardStamp = forwardStamp(relayed, strOptString, jSONObject.optString("from"), jSONObject.optString("sender"), jSONObject.optLong("ts"), BridgeRule.Transport.RELAY);
            try {
                jSONObject.put("trav", BridgeRule.travString(relayedForwardStamp.traversed));
            } catch (Exception e) {
            }
            WalkieStore.noteForwardedBid(this.act, relayedForwardStamp.bid);
            WalkieStore.saveNow(this.act);
            String strOptString2 = jSONObject.optString("from");
            if (enumSetBridgeTargets.contains(BridgeRule.Transport.MESH)) {
                if (z) {
                    forwardTextToMesh(str, z2, relayedForwardStamp, strOptString2);
                } else if (bArr != null) {
                    forwardVoiceToMesh(bArr, relayedForwardStamp, strOptString2);
                }
            }
            if (enumSetBridgeTargets.contains(BridgeRule.Transport.BLUETOOTH)) {
                if (z) {
                    forwardTextToBt(str, z2, relayedForwardStamp, strOptString2);
                    return;
                } else {
                    if (bArr != null) {
                        forwardVoiceToBt(bArr, relayedForwardStamp, strOptString2);
                        return;
                    }
                    return;
                }
            }
            return;
        }
        WalkieStore.saveNow(this.act);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void bridgePendingRelayEntries() {
        if (this.pageDead) {
            return;
        }
        for (JSONObject jSONObject : WalkieStore.thread(this.act, this.identity)) {
            if (!HistoryRule.isMine(jSONObject) && !BridgeRule.isBridgeSeen(jSONObject) && "Internet".equals(jSONObject.optString("road", "")) && !jSONObject.optString("cmid", "").isEmpty()) {
                if (jSONObject.optString("bid", "").isEmpty()) {
                    BridgeRule.markBridgeSeen(jSONObject);
                    WalkieStore.saveNow(this.act);
                } else {
                    boolean zEquals = "text".equals(jSONObject.optString("kind"));
                    byte[] bArrB64StdDecode = null;
                    if (!zEquals) {
                        String strOptString = jSONObject.optString("blob", "");
                        if (!strOptString.isEmpty()) {
                            try {
                                bArrB64StdDecode = RelayKeys.b64StdDecode(strOptString);
                            } catch (Exception e) {
                            }
                        }
                        if (bArrB64StdDecode == null) {
                            BridgeRule.markBridgeSeen(jSONObject);
                            WalkieStore.saveNow(this.act);
                        }
                    }
                    bridgeRelayEntry(jSONObject, zEquals, jSONObject.optString("text", ""), jSONObject.optBoolean("lowData", false), bArrB64StdDecode, BridgeRule.relayedFromEntry(jSONObject));
                }
            }
        }
    }

    private void postBridgeToRelay(boolean z, String str, boolean z2, byte[] bArr, BridgeRule.Relayed relayed) {
        byte[] bArrBuildRelayedBurstPayload;
        String strB64Std;
        if (this.relayBridgeBusy.compareAndSet(false, true)) {
            String str2 = this.relayChannelId;
            final String string = UUID.randomUUID().toString();
            try {
                if (z) {
                    bArrBuildRelayedBurstPayload = BridgeRule.buildRelayedText(str, z2, relayed, str2).getBytes(StandardCharsets.UTF_8);
                } else {
                    bArrBuildRelayedBurstPayload = BridgeRule.buildRelayedBurstPayload(relayed, bArr);
                }
                if (this.relayKeyBytes != null) {
                    strB64Std = RelayCrypto.seal(this.relayKeyBytes, bArrBuildRelayedBurstPayload);
                } else {
                    strB64Std = RelayKeys.b64Std(bArrBuildRelayedBurstPayload);
                }
                RelayClient.post(this.act, str2, string, strB64Std, new RelayClient.Cb<RelayCore.PostResult>() { // from class: app.control.launcher.WalkiePage.18
                    @Override // app.control.launcher.RelayClient.Cb
                    public void ok(RelayCore.PostResult postResult) {
                        WalkiePage.this.seenCmids.add(string);
                        WalkiePage.this.relayBridgeBusy.set(false);
                    }

                    @Override // app.control.launcher.RelayClient.Cb
                    public void err(String str3, String str4) {
                        WalkiePage.this.relayBridgeBusy.set(false);
                    }
                });
            } catch (Exception e) {
                this.relayBridgeBusy.set(false);
            }
        }
    }

    private void forwardTextToMesh(final String str, final boolean z, final BridgeRule.Relayed relayed, final String str2) {
        if (this.meshBridgeBusy.compareAndSet(false, true)) {
            final MeshNet meshNet = this.mesh;
            BRIDGE_POOL.execute(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    WalkiePage.this.lambda$forwardTextToMesh$51(meshNet, str2, str, z, relayed);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$forwardTextToMesh$51(MeshNet meshNet, String str, String str2, boolean z, BridgeRule.Relayed relayed) {
        try {
            if (this.meshLive && meshNet != null) {
                meshNet.sendTextAs(str, str2, z, relayed);
            }
        } catch (Exception e) {
        } finally {
            this.meshBridgeBusy.set(false);
        }
    }

    private void forwardTextToBt(final String str, final boolean z, final BridgeRule.Relayed relayed, final String str2) {
        if (this.btBridgeBusy.compareAndSet(false, true)) {
            final BtWalkie btWalkie = this.bt;
            BRIDGE_POOL.execute(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda16
                @Override // java.lang.Runnable
                public final void run() {
                    WalkiePage.this.lambda$forwardTextToBt$52(btWalkie, str2, str, z, relayed);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$forwardTextToBt$52(BtWalkie btWalkie, String str, String str2, boolean z, BridgeRule.Relayed relayed) {
        try {
            if (this.btLive && btWalkie != null) {
                btWalkie.sendTextAs(str, str2, z, relayed);
            }
        } catch (Exception e) {
        } finally {
            this.btBridgeBusy.set(false);
        }
    }

    private void forwardVoiceToMesh(final byte[] bArr, final BridgeRule.Relayed relayed, final String str) {
        if (this.meshBridgeBusy.compareAndSet(false, true)) {
            final MeshNet meshNet = this.mesh;
            BRIDGE_POOL.execute(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda11
                @Override // java.lang.Runnable
                public final void run() {
                    WalkiePage.this.lambda$forwardVoiceToMesh$53(meshNet, bArr, str, relayed);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$forwardVoiceToMesh$53(MeshNet meshNet, byte[] bArr, String str, BridgeRule.Relayed relayed) {
        try {
            if (this.meshLive && meshNet != null) {
                short[] sArrDecodeBurst = Adpcm.decodeBurst(bArr, bArr.length * 2);
                int length = sArrDecodeBurst.length * 2;
                byte[] bArr2 = new byte[length];
                for (int i = 0; i < sArrDecodeBurst.length; i++) {
                    int i2 = i * 2;
                    bArr2[i2] = (byte) (sArrDecodeBurst[i] & 255);
                    bArr2[i2 + 1] = (byte) ((sArrDecodeBurst[i] >> 8) & 255);
                }
                meshNet.beginSpurtAs(str, relayed);
                for (int i3 = 0; i3 < length; i3 += 1280) {
                    int iMin = Math.min(1280, length - i3);
                    byte[] bArr3 = new byte[iMin];
                    System.arraycopy(bArr2, i3, bArr3, 0, iMin);
                    meshNet.sendVoice(bArr3);
                }
                meshNet.endSpurt();
            }
        } catch (Exception e) {
        } finally {
            this.meshBridgeBusy.set(false);
        }
    }

    private void forwardVoiceToBt(final byte[] bArr, final BridgeRule.Relayed relayed, final String str) {
        if (this.btBridgeBusy.compareAndSet(false, true)) {
            final BtWalkie btWalkie = this.bt;
            BRIDGE_POOL.execute(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda14
                @Override // java.lang.Runnable
                public final void run() {
                    WalkiePage.this.lambda$forwardVoiceToBt$54(btWalkie, str, relayed, bArr);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$forwardVoiceToBt$54(BtWalkie btWalkie, String str, BridgeRule.Relayed relayed, byte[] bArr) {
        try {
            if (this.btLive && btWalkie != null) {
                btWalkie.sendSpurtStartAs(str, relayed);
                for (int i = 0; i < bArr.length; i += 800) {
                    int iMin = Math.min(800, bArr.length - i);
                    byte[] bArr2 = new byte[iMin];
                    System.arraycopy(bArr, i, bArr2, 0, iMin);
                    btWalkie.sendFrame(bArr2);
                }
                btWalkie.sendSpurtEnd();
            }
        } catch (Exception e) {
        } finally {
            this.btBridgeBusy.set(false);
        }
    }

    private void startRelayLoop() {
        if (this.relayRunning) {
            return;
        }
        this.relayRunning = true;
        final int i = this.relayGen + 1;
        this.relayGen = i;
        this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda41
            @Override // java.lang.Runnable
            public final void run() {
                WalkiePage.this.lambda$startRelayLoop$55(i);
            }
        }, WalkieMode.TEXT_MIN_RTT_MS);
    }

    private void restartRelayLoop() {
        if (!this.relayRunning) {
            startRelayLoop();
            return;
        }
        final int i = this.relayGen + 1;
        this.relayGen = i;
        this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda40
            @Override // java.lang.Runnable
            public final void run() {
                WalkiePage.this.lambda$startRelayLoop$55(i);
            }
        }, 100L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public long relayPollMs() {
        // 3.379: chunks carry 250ms of audio; polling
        // 250ms AFTER each pull completed guaranteed a
        // gap per chunk. Poll on a fixed cadence, fast
        // while a live spurt is arriving.
        if (!this.liveDecoders.isEmpty() || LiveAudio379.active()) {
            return 40L;
        }
        if (this.pageVisible || this.ringActive) {
            return 150L;
        }
        return CamProxy.ANNOUNCE_INTERVAL_MS;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: relayTick, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] and merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$startRelayLoop$55(final int i) {
        if (!this.relayRunning || i != this.relayGen) {
            return;
        }
        MessageNotifier.talkingTick(this.act);
        RelayClient.ensureRegistered(this.act);
        String str = this.relayChannelId;
        if (str == null || str.isEmpty()) {
            this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    WalkiePage.this.lambda$startRelayLoop$55(i);
                }
            }, relayPollMs());
            return;
        }
        boolean zIsSubscribed = ChannelSubscriptions.isSubscribed(this.act, this.channelNumber);
        if (zIsSubscribed && SubscriptionService.serviceAlive && !this.pageVisible && !this.ringActive) {
            tryFlushOutbox();
            this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    WalkiePage.this.lambda$startRelayLoop$55(i);
                }
            }, relayPollMs());
        } else {
            if (zIsSubscribed) {
                SubscriptionService.reconcile(this.act);
            }
            // 3.379: fixed-cadence next tick + up to 2
            // overlapping pulls (callbacks serialize on
            // the main thread; cursor is monotonic), so
            // HTTP latency no longer stretches the period
            // past the 250ms chunk duration.
            this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.WalkiePage$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    WalkiePage.this.lambda$startRelayLoop$55(i);
                }
            }, relayPollMs());
            if (this.relayPullInFlight379 >= 2
                    || System.currentTimeMillis() < this.relayErrUntil379) {
                return;
            }
            this.relayPullInFlight379++;
            RelayClient.pull(this.act, str, RelayClient.cursor(this.act, str), 200, new AnonymousClass19(str, i));
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.WalkiePage$19, reason: invalid class name */
    class AnonymousClass19 implements RelayClient.Cb<RelayCore.PullResult> {
        final /* synthetic */ String val$channel;
        final /* synthetic */ int val$gen;

        AnonymousClass19(String str, int i) {
            this.val$channel = str;
            this.val$gen = i;
        }

        @Override // app.control.launcher.RelayClient.Cb
        public void ok(RelayCore.PullResult pullResult) {
            WalkiePage.this.relayPullInFlight379--;
            RelayClient.setCursor(WalkiePage.this.act, this.val$channel, pullResult.nextAfter);
            if (this.val$channel.equals(WalkiePage.this.relayChannelId)) {
                WalkiePage.this.ingestRelay(pullResult);
                WalkiePage.this.tryFlushOutbox();
            }
            // 3.379: next tick already scheduled by the
            // fixed-cadence loop.
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$ok$0(int i) {
            WalkiePage.this.lambda$startRelayLoop$55(i);
        }

        @Override // app.control.launcher.RelayClient.Cb
        public void err(String str, String str2) {
            if ("unregistered_device".equals(str)) {
                RelayClient.register(WalkiePage.this.act, new RelayClient.Cb<Boolean>() { // from class: app.control.launcher.WalkiePage.19.1
                    @Override // app.control.launcher.RelayClient.Cb
                    public void ok(Boolean bool) {
                    }

                    @Override // app.control.launcher.RelayClient.Cb
                    public void err(String str3, String str4) {
                    }
                });
            }
            // 3.379: cadence loop continues; back off
            // pulls briefly instead of scheduling a
            // second loop.
            WalkiePage.this.relayPullInFlight379--;
            WalkiePage.this.relayErrUntil379 =
                    System.currentTimeMillis()
                            + (WalkiePage.this.pageVisible ? 1500L : 6000L);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$err$1(int i) {
            WalkiePage.this.lambda$startRelayLoop$55(i);
        }
    }

    private void ingestLiveChunk(RelayCore.Msg msg, RelayIngest.Decoded decoded, String str) {
        if (str.equals(msg.sender)) {
            return;
        }
        LiveRelay.Result resultAdd = LiveRelay.shared().add(this.relayChannelId, msg.sender, decoded.live);
        String strSenderName = ContactCard.senderName(this.act, msg.sender);
        if (resultAdd.accepted && !resultAdd.duplicate) {
            MessageNotifier.talkingChunk(this.act, this.channelNumber, channelLabel(), strSenderName, decoded.live.spurtId);
        }
        if (resultAdd.complete) {
            MessageNotifier.talkingEnd(this.act, this.channelNumber, strSenderName, decoded.live.spurtId);
        }
        String str2 = msg.sender + "|" + decoded.live.spurtId;
        boolean z = this.localPlayedSpurtMids.contains(decoded.live.spurtId) || SfuWalkie.isPulling(msg.sender);
        if ((this.pageVisible || this.ringActive) && !z && !resultAdd.playable.isEmpty()) {
            Adpcm adpcm = this.liveDecoders.get(str2);
            if (adpcm == null) {
                adpcm = new Adpcm();
                this.liveDecoders.put(str2, adpcm);
            }
            this.talkerText.setText(strSenderName + " is talking…");
            startPlayTrack();
            for (LiveRelay.Chunk chunk : resultAdd.playable) {
                short[] sArrDecode;
                if (chunk.isOpus()) {
                    OpusLive380.Decoder od =
                            this.liveOpusDecoders380.get(str2);
                    if (od == null) {
                        od = OpusLive380.Decoder.create();
                        if (od != null) {
                            this.liveOpusDecoders380.put(str2, od);
                        }
                    }
                    sArrDecode = od == null ? null
                            : od.decodeChunk(chunk.adpcm);
                    if (sArrDecode == null) {
                        continue;
                    }
                    if (sArrDecode.length > chunk.samples) {
                        short[] cut380 =
                                new short[chunk.samples];
                        System.arraycopy(sArrDecode, 0,
                                cut380, 0, chunk.samples);
                        sArrDecode = cut380;
                    }
                } else {
                    sArrDecode = adpcm.decode(chunk.adpcm, chunk.samples);
                    if (chunk.rate == 8000) {
                        sArrDecode = LiveRelay.upsample8to16(sArrDecode);
                    }
                }
                byte[] bArr = new byte[sArrDecode.length * 2];
                for (int i = 0; i < sArrDecode.length; i++) {
                    int i2 = i * 2;
                    bArr[i2] = (byte) (sArrDecode[i] & 255);
                    bArr[i2 + 1] = (byte) ((sArrDecode[i] >> 8) & 255);
                }
                enqueueLivePcm(bArr);
            }
        }
        if (!resultAdd.complete || resultAdd.duplicate || resultAdd.assembled == null) {
            return;
        }
        this.liveDecoders.remove(str2);
        OpusLive380.Decoder odDone380 =
                this.liveOpusDecoders380.remove(str2);
        if (odDone380 != null) {
            odDone380.release();
        }
        this.talkerText.setText("");
        stopPlayTrack();
        String strFinalCmid = LiveRelay.finalCmid(decoded.live.spurtId);
        if (WalkieStore.hasCmid(this.act, this.identity, strFinalCmid)) {
            return;
        }
        String strRelayArrivalBid = BridgeRule.relayArrivalBid(strFinalCmid, null);
        if (BridgeRule.entryWithBid(WalkieStore.thread(this.act, this.identity), strRelayArrivalBid)) {
            return;
        }
        // 3.379: stored replay assumes 16k; convert an
        // 8k assembled blob back before stamping.
        byte[] assembled379 = resultAdd.assembled;
        int totalSamples379 = resultAdd.totalSamples;
        LiveRelay.Converted conv380 =
                LiveRelay.assembledToStored(resultAdd);
        if (conv380 != null) {
            assembled379 = conv380.adpcm16k;
            totalSamples379 = conv380.samples16k;
        } else if (decoded.live.rate == 8000) {
            byte[] conv = LiveRelay.assembledTo16k(assembled379, totalSamples379);
            if (conv != null) {
                assembled379 = conv;
                totalSamples379 = totalSamples379 * 2;
            }
        }
        JSONObject jSONObjectEntry = WalkieStore.entry(WalkieMode.STORE_VOICE, strSenderName, "", "", totalSamples379, "Internet", false, SentReplies.SENT);
        RelayIngest.stampLiveFinal(jSONObjectEntry, msg, assembled379, decoded.live.spurtId);
        BridgeRule.stampBid(jSONObjectEntry, strRelayArrivalBid);
        this.voiceCache.put(Long.valueOf(jSONObjectEntry.optLong("ts")), assembled379);
        appendEntry(jSONObjectEntry);
        MessageNotifier.notifyWalkie(this.act, this.channelNumber, channelLabel(), strSenderName, null, strFinalCmid, false);
        bridgeRelayEntry(jSONObjectEntry, false, "", false, assembled379, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void ingestRelay(RelayCore.PullResult pullResult) {
        RelayIngest.Decoded decodedDecode;
        String strMyPub = RelayClient.myPub(this.act);
        for (RelayCore.Msg msg : pullResult.messages) {
            if (msg.clientMsgId.isEmpty() || this.seenCmids.add(msg.clientMsgId)) {
                if (!WalkieStore.hasCmid(this.act, this.identity, msg.clientMsgId) && (decodedDecode = RelayIngest.decode(this.relayKeyBytes, msg.ciphertext)) != null) {
                    if (decodedDecode.live != null) {
                        ingestLiveChunk(msg, decodedDecode, strMyPub);
                    } else {
                        String strRelayArrivalBid = BridgeRule.relayArrivalBid(msg.clientMsgId, decodedDecode.relayed);
                        if (!BridgeRule.entryWithBid(WalkieStore.thread(this.act, this.identity), strRelayArrivalBid)) {
                            boolean zEquals = strMyPub.equals(msg.sender);
                            String strMyName = zEquals ? myName() : ContactCard.senderName(this.act, msg.sender);
                            String str = msg.sender;
                            if (decodedDecode.isText) {
                                DictStore.noteReceived(this.relayChannelId, new WordDict.Result(decodedDecode.text, decodedDecode.wordNote, decodedDecode.adopted));
                                JSONObject jSONObjectEntry = WalkieStore.entry("text", strMyName, decodedDecode.text, "", 0, "Internet", zEquals, SentReplies.SENT);
                                RelayIngest.stampEntry(jSONObjectEntry, msg, decodedDecode);
                                if (decodedDecode.relayed != null) {
                                    BridgeRule.stampRelayedEntry(jSONObjectEntry, decodedDecode.relayed);
                                    try {
                                        jSONObjectEntry.put("viaPub", msg.sender);
                                    } catch (Exception e) {
                                    }
                                    strMyName = decodedDecode.relayed.origName;
                                    str = decodedDecode.relayed.origPub;
                                } else {
                                    BridgeRule.stampBid(jSONObjectEntry, strRelayArrivalBid);
                                }
                                appendEntry(jSONObjectEntry);
                                if (!zEquals) {
                                    Activity activity = this.act;
                                    int i = this.channelNumber;
                                    String strChannelLabel = channelLabel();
                                    String strNotifyPreview = notifyPreview(decodedDecode.text);
                                    if (!msg.clientMsgId.isEmpty()) {
                                        strRelayArrivalBid = msg.clientMsgId;
                                    }
                                    MessageNotifier.notifyWalkie(activity, i, strChannelLabel, strMyName, strNotifyPreview, strRelayArrivalBid, false);
                                    maybeSpeak(strMyName, str, decodedDecode.text, jSONObjectEntry);
                                    bridgeRelayEntry(jSONObjectEntry, true, decodedDecode.text, decodedDecode.lowData, null, decodedDecode.relayed);
                                }
                            } else {
                                JSONObject jSONObjectEntry2 = WalkieStore.entry(WalkieMode.STORE_VOICE, strMyName, "", "", decodedDecode.samples, "Internet", zEquals, SentReplies.SENT);
                                RelayIngest.stampEntry(jSONObjectEntry2, msg, decodedDecode);
                                if (decodedDecode.relayed != null) {
                                    BridgeRule.stampRelayedEntry(jSONObjectEntry2, decodedDecode.relayed);
                                    try {
                                        jSONObjectEntry2.put("viaPub", msg.sender);
                                    } catch (Exception e2) {
                                    }
                                } else {
                                    BridgeRule.stampBid(jSONObjectEntry2, strRelayArrivalBid);
                                }
                                this.voiceCache.put(Long.valueOf(jSONObjectEntry2.optLong("ts")), decodedDecode.plain);
                                appendEntry(jSONObjectEntry2);
                                if (!zEquals) {
                                    Activity activity2 = this.act;
                                    int i2 = this.channelNumber;
                                    String strChannelLabel2 = channelLabel();
                                    if (!msg.clientMsgId.isEmpty()) {
                                        strRelayArrivalBid = msg.clientMsgId;
                                    }
                                    MessageNotifier.notifyWalkie(activity2, i2, strChannelLabel2, strMyName, null, strRelayArrivalBid, false);
                                    if (VoiceAutoplay.shouldAutoplay(true, false, false, false, true)) {
                                        playEntry(jSONObjectEntry2);
                                    }
                                    bridgeRelayEntry(jSONObjectEntry2, false, "", false, decodedDecode.plain, decodedDecode.relayed);
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
