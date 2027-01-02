/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.VpnService;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiNetworkSuggestion;
import android.nfc.NfcAdapter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.telephony.ServiceState;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

public class ConnectionsPanel extends LinearLayout {
    private static final int REQ_MESH_VPN = 7301;
    private static final int REQ_MIC = 7303;
    private static final int REQ_PERMS = 7300;
    private static final int REQ_TONE_FILE = 7302;
    private TextView airplaneRowStatus;
    private TextView airplaneStatus;
    private Switch airplaneSwitch;
    private TextView bridgeDetail;
    private volatile boolean bridgeOn;
    private TextView bridgeRowStatus;
    private LinearLayout btBox;
    private TextView btRowStatus;
    private TextView btStatus;
    private Switch btSwitch;
    private TextView callsRowStatus;
    private TextView callsStatus;
    private Button cellGrantBtn;
    private TextView cellRowStatus;
    private TextView cellStatus;
    private Switch dataSwitch;
    private TextView demoCallStatus;
    private Voicemail.Recording demoVmRecording;
    private LinearLayout expansionBox;
    private TextView filterRowStatus;
    private TextView filterStatus;
    private final List<BluetoothDevice> foundDevices;
    private Voicemail.Recording greetingRecording;
    private final ThemedActivity host;
    private TextView hotspotRowStatus;
    private TextView hotspotStatus;
    private TextView locRowStatus;
    private TextView locStatus;
    private Button meshConsentBtn;
    private TextView meshDiag;
    private TextView meshRowStatus;
    private TextView meshStatus;
    private Switch meshUseSwitch;
    private TextView mmscRowStatus;
    private TextView mmscStatus;
    private ConnectivityManager.NetworkCallback netCallback;
    private TextView nfcRowStatus;
    private TextView nfcStatus;
    private Switch nfcSwitch;
    private String openItem;
    private boolean peerDialogWanted;
    private int pendingRecordTarget;
    private boolean pendingRegisterAfterPerm;
    private TextView pendingToneStatus;
    private final BroadcastReceiver receiver;
    private boolean receiversOn;
    private final Map<String, View> sectionCards;
    private boolean syncingSwitches;
    private TextView textingRowStatus;
    private final Handler ui;
    private TextView unifiedRowStatus;
    private Button unifiedSmsBtn;
    private TextView unifiedStatus;
    private LinearLayout voicemailList;
    private TextView voicemailStatus;
    private Button wifiGrantBtn;
    private TextView wifiRowStatus;
    private LinearLayout wifiScanBox;
    private TextView wifiStatus;
    private Switch wifiSwitch;

    /* JADX INFO: Access modifiers changed from: private */
    interface RadioCall {
        ShellBridgeClient.Response run(Context context, String str, boolean z);
    }

    public ConnectionsPanel(ThemedActivity themedActivity) {
        super(themedActivity);
        this.ui = new Handler(Looper.getMainLooper());
        this.sectionCards = new LinkedHashMap();
        this.pendingRecordTarget = -1;
        this.foundDevices = new ArrayList();
        this.receiver = new BroadcastReceiver() { // from class: app.control.launcher.ConnectionsPanel.2
            /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
            /* JADX WARN: Code duplicated, block: B:41:0x0083  */
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (action == null) {
                }
                switch (action) {
                    case "android.net.wifi.WIFI_STATE_CHANGED":
                    case "android.net.wifi.STATE_CHANGE":
                        ConnectionsPanel.this.refreshWifi();
                        break;
                    case "android.net.wifi.SCAN_RESULTS":
                        ConnectionsPanel.this.refreshWifiScanResults();
                        ConnectionsPanel.this.refreshWifi();
                        break;
                    case "android.bluetooth.adapter.action.STATE_CHANGED":
                        ConnectionsPanel.this.refreshBluetooth();
                        break;
                    case "android.bluetooth.device.action.FOUND":
                        BluetoothDevice bluetoothDevice = (BluetoothDevice) intent.getParcelableExtra("android.bluetooth.device.extra.DEVICE");
                        if (bluetoothDevice != null) {
                            ConnectionsPanel.this.onBtFound(bluetoothDevice);
                            break;
                        }
                        break;
                    case "android.bluetooth.adapter.action.DISCOVERY_FINISHED":
                        ConnectionsPanel.this.refreshBluetooth();
                        break;
                    case "android.intent.action.AIRPLANE_MODE":
                        ConnectionsPanel.this.refreshAirplane();
                        ConnectionsPanel.this.refreshWifi();
                        ConnectionsPanel.this.refreshBluetooth();
                        ConnectionsPanel.this.refreshCellular();
                        break;
                    case "android.nfc.action.ADAPTER_STATE_CHANGED":
                        ConnectionsPanel.this.refreshNfc();
                        break;
                    case "android.location.PROVIDERS_CHANGED":
                        ConnectionsPanel.this.refreshLocation();
                        ConnectionsPanel.this.refreshWifi();
                        break;
                    case "app.control.launcher.MESH_STATE_CHANGED":
                        ConnectionsPanel.this.refreshMesh();
                        ConnectionsPanel.this.refreshFilter();
                        break;
                    case "app.control.launcher.MESH_PEERS":
                        if (ConnectionsPanel.this.peerDialogWanted) {
                            ConnectionsPanel.this.peerDialogWanted = false;
                            ConnectionsPanel.this.showPeerDialog(intent.getStringArrayExtra(MeshInternet.EXTRA_PEERS));
                            break;
                        }
                        break;
                }
            }
        };
        this.host = themedActivity;
        setOrientation(1);
        this.wifiRowStatus = itemRow(this, "Wi-Fi");
        this.hotspotRowStatus = itemRow(this, "Hotspot");
        this.callsRowStatus = itemRow(this, "Calls");
        this.textingRowStatus = itemRow(this, "Texting number");
        this.mmscRowStatus = itemRow(this, "MMSC & IMS");
        this.unifiedRowStatus = itemRow(this, "Unified messaging");
        this.btRowStatus = itemRow(this, "Bluetooth");
        this.cellRowStatus = itemRow(this, "Cellular");
        this.airplaneRowStatus = itemRow(this, "Airplane mode");
        this.nfcRowStatus = itemRow(this, "NFC");
        this.locRowStatus = itemRow(this, "Location");
        this.filterRowStatus = itemRow(this, "VPN & filter");
        this.meshRowStatus = itemRow(this, "Mesh internet");
        this.bridgeRowStatus = itemRow(this, "Deep view");
        this.bridgeRowStatus.setText("Checking…");
    }

    private TextView itemRow(LinearLayout linearLayout, final String str) {
        final LinearLayout linearLayoutColumn = Ui.column(this.host);
        linearLayoutColumn.setBackground(Ui.roundedStroke(this.host, Ui.SURFACE, 14.0f, Ui.LINE));
        int iDp = Ui.dp(this.host, 14.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this.host, 12.0f), iDp, Ui.dp(this.host, 12.0f));
        TextView textViewText = Ui.text(this.host, str, 16.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.create("sans-serif", 1));
        linearLayoutColumn.addView(textViewText);
        TextView textViewText2 = Ui.text(this.host, "", 13.0f, Ui.DIM);
        textViewText2.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(textViewText2, Ui.wrap(0, 2, 0, 0, this.host));
        linearLayoutColumn.setClickable(true);
        linearLayoutColumn.setFocusable(true);
        linearLayoutColumn.setOnTouchListener(new View.OnTouchListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda34
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return ConnectionsPanel.this.lambda$itemRow$0(linearLayoutColumn, view, motionEvent);
            }
        });
        linearLayoutColumn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda35
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$itemRow$1(str, view);
            }
        });
        linearLayoutColumn.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda36
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return ConnectionsPanel.this.lambda$itemRow$2(linearLayoutColumn, str, view);
            }
        });
        linearLayout.addView(linearLayoutColumn, Ui.wrap(0, 8, 0, 0, this.host));
        this.sectionCards.put(str, linearLayoutColumn);
        return textViewText2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$itemRow$0(LinearLayout linearLayout, View view, MotionEvent motionEvent) {
        if (motionEvent.getAction() == 0) {
            linearLayout.setBackground(Ui.roundedStroke(this.host, Ui.SURFACE2, 14.0f, Ui.LINE));
            return false;
        }
        if (motionEvent.getAction() == 1 || motionEvent.getAction() == 3) {
            linearLayout.setBackground(Ui.roundedStroke(this.host, Ui.SURFACE, 14.0f, Ui.LINE));
            return false;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$itemRow$1(String str, View view) {
        toggleItem(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$itemRow$2(LinearLayout linearLayout, String str, View view) {
        showItemMenu(linearLayout, str);
        return true;
    }

    private void highlightRow(final View view) {
        view.setBackground(Ui.roundedStroke(this.host, Ui.SURFACE2, 14.0f, Ui.ACCENT));
        this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda106
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.lambda$highlightRow$3(view);
            }
        }, WalkieMode.TEXT_MIN_RTT_MS);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$highlightRow$3(View view) {
        view.setBackground(Ui.roundedStroke(this.host, Ui.SURFACE, 14.0f, Ui.LINE));
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:11:0x0063  */
    private void toggleItem(final String str) {
        try {
            if (str.equals(this.openItem)) {
                collapseItem();
                return;
            }
            collapseItem();
            View view = this.sectionCards.get(str);
            if (view instanceof LinearLayout) {
                LinearLayout linearLayoutColumn = Ui.column(this.host);
                byte b = 0;
                linearLayoutColumn.setPadding(0, Ui.dp(this.host, 8.0f), 0, 0);
                LinearLayout linearLayoutRow = Ui.row(this.host);
                linearLayoutRow.addView(new View(this.host), new LinearLayout.LayoutParams(0, 1, 1.0f));
                Button buttonSmallButton = Ui.smallButton(this.host, "?");
                buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda1
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view2) {
                        ConnectionsPanel.this.lambda$toggleItem$4(str, view2);
                    }
                });
                linearLayoutRow.addView(buttonSmallButton);
                linearLayoutColumn.addView(linearLayoutRow);
                switch (str.hashCode()) {
                    case -1851843596:
                        b = !str.equals("Mesh internet") ? (byte) -1 : ConstantPoolEntry.CP_NameAndType;
                        break;
                    case -1530710353:
                        if (str.equals("Hotspot")) {
                            b = 1;
                        }
                        break;
                    case -940306986:
                        if (str.equals("Unified messaging")) {
                            b = 5;
                        }
                        break;
                    case -851952246:
                        if (str.equals("Cellular")) {
                            b = 7;
                        }
                        break;
                    case -800022914:
                        if (str.equals("VPN & filter")) {
                            b = ConstantPoolEntry.CP_InterfaceMethodref;
                        }
                        break;
                    case -776884091:
                        if (str.equals("MMSC & IMS")) {
                            b = 4;
                        }
                        break;
                    case -322116978:
                        if (str.equals("Bluetooth")) {
                            b = 6;
                        }
                        break;
                    case -34438855:
                        if (str.equals("Deep view")) {
                            b = 13;
                        }
                        break;
                    case 77195:
                        if (str.equals("NFC")) {
                            b = 9;
                        }
                        break;
                    case 64872885:
                        if (str.equals("Calls")) {
                            b = 2;
                        }
                        break;
                    case 83519902:
                        if (!str.equals("Wi-Fi")) {
                        }
                        break;
                    case 931691921:
                        if (str.equals("Airplane mode")) {
                            b = 8;
                        }
                        break;
                    case 1537123924:
                        if (str.equals("Texting number")) {
                            b = 3;
                        }
                        break;
                    case 1965687765:
                        if (str.equals("Location")) {
                            b = 10;
                        }
                        break;
                    default:
                        break;
                }
                switch (b) {
                    case 0:
                        buildWifiModal(linearLayoutColumn);
                        break;
                    case 1:
                        buildHotspotModal(linearLayoutColumn);
                        break;
                    case 2:
                        buildCallsModal(linearLayoutColumn);
                        break;
                    case 3:
                        buildTextingModal(linearLayoutColumn);
                        break;
                    case 4:
                        buildMmscModal(linearLayoutColumn);
                        break;
                    case 5:
                        buildUnifiedModal(linearLayoutColumn);
                        break;
                    case 6:
                        buildBluetoothModal(linearLayoutColumn);
                        break;
                    case 7:
                        buildCellularModal(linearLayoutColumn);
                        break;
                    case 8:
                        buildAirplaneModal(linearLayoutColumn);
                        break;
                    case 9:
                        buildNfcModal(linearLayoutColumn);
                        break;
                    case 10:
                        buildLocationModal(linearLayoutColumn);
                        break;
                    case 11:
                        buildFilterModal(linearLayoutColumn);
                        break;
                    case 12:
                        buildMeshModal(linearLayoutColumn);
                        break;
                    case 13:
                        buildBridgeModal(linearLayoutColumn);
                        break;
                    default:
                        return;
                }
                this.expansionBox = linearLayoutColumn;
                ((LinearLayout) view).addView(linearLayoutColumn);
                this.openItem = str;
                refreshAll();
            }
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$toggleItem$4(String str, View view) {
        showItemInfo(str);
    }

    private void collapseItem() {
        try {
            if (this.expansionBox != null && (this.expansionBox.getParent() instanceof ViewGroup)) {
                ((ViewGroup) this.expansionBox.getParent()).removeView(this.expansionBox);
            }
        } catch (Throwable th) {
        }
        this.expansionBox = null;
        clearModalBindings();
    }

    public View sectionView(String str) {
        return this.sectionCards.get(str);
    }

    public void highlightSection(String str) {
        View view = this.sectionCards.get(str);
        if (view != null) {
            highlightRow(view);
        }
    }

    private void clearModalBindings() {
        this.bridgeDetail = null;
        this.wifiStatus = null;
        this.hotspotStatus = null;
        this.callsStatus = null;
        this.unifiedStatus = null;
        this.unifiedSmsBtn = null;
        this.mmscStatus = null;
        this.demoCallStatus = null;
        this.wifiScanBox = null;
        this.wifiSwitch = null;
        this.wifiGrantBtn = null;
        this.btStatus = null;
        this.btBox = null;
        this.btSwitch = null;
        this.cellStatus = null;
        this.dataSwitch = null;
        this.cellGrantBtn = null;
        this.airplaneStatus = null;
        this.airplaneSwitch = null;
        this.nfcStatus = null;
        this.nfcSwitch = null;
        this.locStatus = null;
        this.filterStatus = null;
        this.meshStatus = null;
        this.meshDiag = null;
        this.meshUseSwitch = null;
        this.meshConsentBtn = null;
        this.openItem = null;
    }

    private void showItemInfo(String str) {
        Ui.dialogBuilder(this.host).setTitle(str).setMessage(itemInfo(str)).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:44:0x0093  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    private String itemInfo(String str) {
        byte b;
        switch (str.hashCode()) {
            case -1851843596:
                if (!str.equals("Mesh internet")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_InterfaceMethodref;
                }
                break;
            case -1530710353:
                if (!str.equals("Hotspot")) {
                    b = -1;
                } else {
                    b = 1;
                }
                break;
            case -851952246:
                if (!str.equals("Cellular")) {
                    b = -1;
                } else {
                    b = 6;
                }
                break;
            case -800022914:
                if (!str.equals("VPN & filter")) {
                    b = -1;
                } else {
                    b = 10;
                }
                break;
            case -776884091:
                if (!str.equals("MMSC & IMS")) {
                    b = -1;
                } else {
                    b = 2;
                }
                break;
            case -322116978:
                if (!str.equals("Bluetooth")) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case -34438855:
                if (!str.equals("Deep view")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_NameAndType;
                }
                break;
            case 77195:
                if (!str.equals("NFC")) {
                    b = -1;
                } else {
                    b = 8;
                }
                break;
            case 64872885:
                if (!str.equals("Calls")) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            case 83519902:
                if (!str.equals("Wi-Fi")) {
                    b = -1;
                } else {
                    b = 0;
                }
                break;
            case 931691921:
                if (!str.equals("Airplane mode")) {
                    b = -1;
                } else {
                    b = 7;
                }
                break;
            case 1537123924:
                if (!str.equals("Texting number")) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            case 1965687765:
                if (!str.equals("Location")) {
                    b = -1;
                } else {
                    b = 9;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
                return "Android keeps the Wi-Fi switch for itself — a normal app can't flip it. This screen shows live status, scans, and opens the system's own panel. With Deep view ON, the bridge switch is real. Tapping a scanned network suggests it to Android with the password you type — Android makes the final call on connecting. Scans need the location permission (Android's rule, not ours), and Android throttles scans to a few per minute.";
            case 1:
                return "Hosts a WPA2 hotspot and shares Psiphon by proxy. Android hotspot traffic bypasses VPN apps, so clients must set the proxy shown here; only proxied apps exit through Psiphon. Transparent VPN-over-hotspot needs root.";
            case 2:
                return "Relay MMSC (store-and-forward MMS with SMIL, media parts, delivery/read reports), IMS-style SIP registrar/presence/MESSAGE/INVITE at sip:<your 5-digit>@relay.eyeknow.app, and SMS-shaped messages to Control numbers. Carrier SMS/MMS from real phones cannot reach 5-digit Control numbers: that needs carrier short-code provisioning and interconnect agreements no app can obtain. This MMSC/IMS service works between Control numbers on the relay; a provider texting number remains the bridge to real carrier messaging.";
            case 3:
                return "Rent a real number on your own Telnyx or Twilio account and text from Control without a carrier plan. Your provider key stays encrypted on this phone; incoming texts wake Control through the relay and land in Messages.";
            case 4:
                return "Control registers a managed calling account with Android telecom. Enable it once in system Calling accounts (turn Control ON) and relay calls ring in the stock phone app's in-call UI — answer/reject, earpiece/speaker/Bluetooth routing, and the system call log, like a real phone call. Until it's enabled, the row says System phone app: OFF and calls ring on Control's own screen (fallback). Demo call tests the whole road and plays a spoken message. Media still rides the relay/WebRTC either way.";
            case 5:
                return "Android keeps the Bluetooth switch for itself. This screen shows live status and the paired list, asks the system to turn Bluetooth on, scans, and pairs on tap. With Deep view ON, the bridge switch is real. Listing devices needs the Bluetooth permission on Android 12+.";
            case 6:
                return "Read-only: carrier, network type, signal, roaming, and data state. Network type, signal, and roaming need the phone-state permission. With Deep view ON, the bridge switch flips mobile data for real.";
            case 7:
                return "Turning airplane mode ON drops EVERY radio — Wi-Fi, Bluetooth, cellular and NFC — including every walkie-talkie path. The bridge itself is local and keeps running, so you can turn it back off here. Turning it on needs the strong press-and-hold confirmation. Without Deep view, the system screen is the switch.";
            case 8:
                return "State plus the system settings screen — or \"no NFC radio\" on phones without one. With Deep view ON, the bridge switch is real.";
            case 9:
                return "No bridge switch for location — Control doesn't offer one; the system screen is the switch.";
            case 10:
                return "The filter's own controls live in Settings — this only reports; it doesn't duplicate them. Private DNS mode is read from the system setting. The ad filter and mesh internet share Android's single VPN slot: starting mesh internet parks the filter (ad blocking still applies inside it), and stopping it restores the filter.";
            case 11:
                return "Limits, plainly: with sharing on, nearby Control phones connect automatically. Android still requires one-time nearby-device and VPN permissions. Calls and games may suffer over the mesh. IPv4 only. One hop: a phone using the mesh can't re-share it. Both phones need Control running.";
            case 12:
                return "With Deep view ON, Control's bridge flips the radios for real, from the bridge switches inside each item. The bridge is the phone's own shell, reached over wireless debugging: it starts from Deep view, needs wireless debugging on, and stops when the phone reboots.";
            default:
                return "";
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:35:0x007b  */
    private void showItemMenu(View view, String str) {
        PopupMenu popupMenu = new PopupMenu(this.host, view);
        final ArrayList arrayList = new ArrayList();
        switch (str) {
            case "Wi-Fi":
                addMenu(popupMenu, arrayList, "Wi-Fi panel", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.openWifiPanel();
                    }
                });
                addMenu(popupMenu, arrayList, "Scan", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda13
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.scanWifi();
                    }
                });
                if (!hasFineLocation()) {
                    addMenu(popupMenu, arrayList, "Grant location permission", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda19
                        @Override // java.lang.Runnable
                        public final void run() {
                            ConnectionsPanel.this.lambda$showItemMenu$5();
                        }
                    });
                }
                if (this.bridgeOn) {
                    addMenu(popupMenu, arrayList, lambda$flipWifi$74() ? "Turn Wi-Fi off (bridge)" : "Turn Wi-Fi on (bridge)", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda20
                        @Override // java.lang.Runnable
                        public final void run() {
                            ConnectionsPanel.this.lambda$showItemMenu$6();
                        }
                    });
                    break;
                }
                break;
            case "Hotspot":
                addMenu(popupMenu, arrayList, PsiphonShare.running ? "Stop hotspot share" : "Start hotspot share", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda21
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.toggleHotspot();
                    }
                });
                addMenu(popupMenu, arrayList, "Open Psiphon hotspot screen", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda22
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.lambda$showItemMenu$7();
                    }
                });
                break;
            case "Bluetooth":
                addMenu(popupMenu, arrayList, "Bluetooth settings", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda23
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.openBluetoothSettings();
                    }
                });
                addMenu(popupMenu, arrayList, "Turn on Bluetooth", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda24
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.requestBtEnable();
                    }
                });
                addMenu(popupMenu, arrayList, "Scan for devices", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda25
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.scanBluetooth();
                    }
                });
                if (this.bridgeOn) {
                    addMenu(popupMenu, arrayList, lambda$flipBluetooth$83() ? "Turn Bluetooth off (bridge)" : "Turn Bluetooth on (bridge)", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda26
                        @Override // java.lang.Runnable
                        public final void run() {
                            ConnectionsPanel.this.lambda$showItemMenu$8();
                        }
                    });
                    break;
                }
                break;
            case "Cellular":
                addMenu(popupMenu, arrayList, "Internet panel", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda3
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.openInternetPanel();
                    }
                });
                addMenu(popupMenu, arrayList, "Mobile data settings", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.openMobileSettings();
                    }
                });
                if (!hasPhoneState()) {
                    addMenu(popupMenu, arrayList, "Grant phone-state permission", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda5
                        @Override // java.lang.Runnable
                        public final void run() {
                            ConnectionsPanel.this.lambda$showItemMenu$9();
                        }
                    });
                }
                if (this.bridgeOn) {
                    addMenu(popupMenu, arrayList, lambda$flipMobileData$90() ? "Turn mobile data off (bridge)" : "Turn mobile data on (bridge)", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda6
                        @Override // java.lang.Runnable
                        public final void run() {
                            ConnectionsPanel.this.lambda$showItemMenu$10();
                        }
                    });
                    break;
                }
                break;
            case "Airplane mode":
                addMenu(popupMenu, arrayList, "Airplane mode settings", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda7
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.openAirplaneSettings();
                    }
                });
                if (this.bridgeOn) {
                    addMenu(popupMenu, arrayList, lambda$flipAirplane$94() ? "Turn airplane mode off (bridge)" : "Turn airplane mode on (bridge)", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda8
                        @Override // java.lang.Runnable
                        public final void run() {
                            ConnectionsPanel.this.lambda$showItemMenu$11();
                        }
                    });
                    break;
                }
                break;
            case "NFC":
                addMenu(popupMenu, arrayList, "NFC settings", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda9
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.openNfcSettings();
                    }
                });
                if (this.bridgeOn) {
                    addMenu(popupMenu, arrayList, lambda$flipNfc$98() ? "Turn NFC off (bridge)" : "Turn NFC on (bridge)", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda10
                        @Override // java.lang.Runnable
                        public final void run() {
                            ConnectionsPanel.this.lambda$showItemMenu$12();
                        }
                    });
                    break;
                }
                break;
            case "Location":
                addMenu(popupMenu, arrayList, "Location settings", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda11
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.openLocationSettings();
                    }
                });
                break;
            case "VPN & filter":
                addMenu(popupMenu, arrayList, "Open filter settings", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda12
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.openFilterSettings();
                    }
                });
                break;
            case "Mesh internet":
                addMenu(popupMenu, arrayList, "Find nearby phones", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda14
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.findNearbyPhones();
                    }
                });
                addMenu(popupMenu, arrayList, MeshInternet.useOn(this.host) ? "Stop using mesh internet" : "Use mesh internet when offline", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda15
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.lambda$showItemMenu$13();
                    }
                });
                break;
            case "Deep view":
                addMenu(popupMenu, arrayList, "Open Deep view", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda16
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.openDeepView();
                    }
                });
                addMenu(popupMenu, arrayList, "Re-check bridge", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda17
                    @Override // java.lang.Runnable
                    public final void run() {
                        ConnectionsPanel.this.pingBridge();
                    }
                });
                break;
            default:
                return;
        }
        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda18
            @Override // android.widget.PopupMenu.OnMenuItemClickListener
            public final boolean onMenuItemClick(MenuItem menuItem) {
                return ConnectionsPanel.lambda$showItemMenu$14(arrayList, menuItem);
            }
        });
        popupMenu.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showItemMenu$5() {
        requestPerms(new String[]{"android.permission.ACCESS_FINE_LOCATION"});
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showItemMenu$6() {
        flipWifi(!lambda$flipWifi$74(), null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showItemMenu$7() {
        this.host.startActivity(new Intent(this.host, (Class<?>) PsiphonShareActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showItemMenu$8() {
        flipBluetooth(!lambda$flipBluetooth$83(), null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showItemMenu$9() {
        requestPerms(new String[]{"android.permission.READ_PHONE_STATE"});
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showItemMenu$10() {
        flipMobileData(!lambda$flipMobileData$90(), null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showItemMenu$11() {
        flipAirplane(!lambda$flipAirplane$94(), null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showItemMenu$12() {
        flipNfc(!lambda$flipNfc$98(), null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showItemMenu$13() {
        setMeshUse(!MeshInternet.useOn(this.host));
    }

    static /* synthetic */ boolean lambda$showItemMenu$14(List list, MenuItem menuItem) {
        ((Runnable) list.get(menuItem.getItemId())).run();
        return true;
    }

    private void addMenu(PopupMenu popupMenu, List<Runnable> list, String str, Runnable runnable) {
        popupMenu.getMenu().add(0, list.size(), list.size(), str);
        list.add(runnable);
    }

    private Switch bridgeSwitch(LinearLayout linearLayout, String str, final CompoundButton.OnCheckedChangeListener onCheckedChangeListener) {
        Switch r0 = new Switch(this.host);
        r0.setText(str);
        r0.setTextColor(Ui.TEXT);
        r0.setTextSize(15.0f);
        r0.setVisibility(8);
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda41
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ConnectionsPanel.this.lambda$bridgeSwitch$15(onCheckedChangeListener, compoundButton, z);
            }
        });
        linearLayout.addView(r0, Ui.wrap(0, 8, 0, 0, this.host));
        return r0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bridgeSwitch$15(CompoundButton.OnCheckedChangeListener onCheckedChangeListener, CompoundButton compoundButton, boolean z) {
        if (this.syncingSwitches) {
            return;
        }
        onCheckedChangeListener.onCheckedChanged(compoundButton, z);
    }

    private void syncSwitch(Switch r2, boolean z) {
        if (r2 == null) {
            return;
        }
        this.syncingSwitches = true;
        r2.setChecked(z);
        this.syncingSwitches = false;
        r2.setVisibility(this.bridgeOn ? 0 : 8);
    }

    private void buildCallsModal(LinearLayout linearLayout) {
        String str;
        String str2;
        String str3;
        String str4;
        this.callsStatus = Ui.body(this.host, "");
        this.callsStatus.setTextIsSelectable(true);
        linearLayout.addView(this.callsStatus);
        if (!TelecomCalls.hasPhoneNumbersPermission(this.host)) {
            Button button = Ui.button(this.host, "Grant READ_PHONE_NUMBERS permission", true);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda82
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ConnectionsPanel.this.lambda$buildCallsModal$16(view);
                }
            });
            linearLayout.addView(button, Ui.wrap(0, 10, 0, 0, this.host));
        }
        ThemedActivity themedActivity = this.host;
        if (TelecomCalls.isEnabled(this.host)) {
            str = "Open Calling accounts";
        } else {
            str = "Enable in Calling accounts — turn Control ON";
        }
        Button button2 = Ui.button(themedActivity, str, true);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda83
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildCallsModal$17(view);
            }
        });
        linearLayout.addView(button2, Ui.wrap(0, 10, 0, 0, this.host));
        Button button3 = Ui.button(this.host, "Register calling account", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda84
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildCallsModal$18(view);
            }
        });
        linearLayout.addView(button3, Ui.wrap(0, 8, 0, 0, this.host));
        String strMyNumber = CallManager.myNumber(this.host);
        String strAliasNumber = CallManager.aliasNumber(this.host);
        ThemedActivity themedActivity2 = this.host;
        str2 = "Your Control number: " + NumberMigration389.displayLine(this.host) + ".";
        final TextView textViewBody = Ui.body(themedActivity2, str2 + "\n5-digit is the default everywhere: new accounts claim a 5-digit number automatically, and an older 7-digit (or other) number migrates automatically too — the old number keeps working as an alias on the same account, with your contacts, threads and history untouched.\n" + NumberMigration389.statusLine(this.host));
        textViewBody.setTextIsSelectable(true);
        linearLayout.addView(textViewBody, Ui.wrap(0, 14, 0, 0, this.host));
        ThemedActivity themedActivity3 = this.host;
        if (strMyNumber.length() == 5) {
            str3 = "Re-read my 5-digit number";
        } else {
            str3 = "Claim / migrate to my 5-digit number now";
        }
        final Button button4 = Ui.button(themedActivity3, str3, true);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda85
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildCallsModal$19(button4, textViewBody, view);
            }
        });
        linearLayout.addView(button4, Ui.wrap(0, 8, 0, 0, this.host));
        String strDemoNumber = DemoCall.demoNumber(this.host);
        ThemedActivity themedActivity4 = this.host;
        if (strDemoNumber.isEmpty()) {
            str4 = " The demo number is claimed on first use and shown here.";
        } else {
            str4 = " Demo number: " + strDemoNumber + " — dial it from the stock phone app (choose the Control account) or Control and it answers with the same message.";
        }
        this.demoCallStatus = Ui.body(themedActivity4, "Demo call rings this phone from a second Control identity and plays a spoken message when you answer." + str4 + StringUtils.LF + DemoCall.lastAttemptLine(this.host));
        this.demoCallStatus.setTextIsSelectable(true);
        linearLayout.addView(this.demoCallStatus, Ui.wrap(0, 14, 0, 0, this.host));
        final Button button5 = Ui.button(this.host, "Demo call", true);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda86
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildCallsModal$22(button5, view);
            }
        });
        linearLayout.addView(button5, Ui.wrap(0, 8, 0, 0, this.host));
        final Button button6 = Ui.button(this.host, "Call demo number", false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda87
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildCallsModal$25(button6, view);
            }
        });
        linearLayout.addView(button6, Ui.wrap(0, 8, 0, 0, this.host));
        buildTonesSection(linearLayout);
        buildVoicemailSection(linearLayout);
        refreshCalls();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCallsModal$16(View view) {
        this.pendingRegisterAfterPerm = true;
        Toast.makeText(this.host, TelecomCalls.PHONE_NUMBERS_WHY, 1).show();
        requestPerms(new String[]{"android.permission.READ_PHONE_NUMBERS"});
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCallsModal$17(View view) {
        if (!TelecomCalls.hasPhoneNumbersPermission(this.host)) {
            this.pendingRegisterAfterPerm = true;
            Toast.makeText(this.host, TelecomCalls.PHONE_NUMBERS_WHY, 1).show();
            requestPerms(new String[]{"android.permission.READ_PHONE_NUMBERS"});
            return;
        }
        String strOpenCallingAccounts = TelecomCalls.openCallingAccounts(this.host);
        Toast.makeText(this.host, strOpenCallingAccounts, 1).show();
        if (this.callsStatus != null) {
            this.callsStatus.setText(strOpenCallingAccounts + "\n\n" + TelecomCalls.stateLine(this.host));
        }
        refreshCalls();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCallsModal$18(View view) {
        if (!TelecomCalls.hasPhoneNumbersPermission(this.host)) {
            this.pendingRegisterAfterPerm = true;
            Toast.makeText(this.host, TelecomCalls.PHONE_NUMBERS_WHY, 1).show();
            requestPerms(new String[]{"android.permission.READ_PHONE_NUMBERS"});
            return;
        }
        String strRegisterWithOutcome = TelecomCalls.registerWithOutcome(this.host);
        Toast.makeText(this.host, strRegisterWithOutcome, 1).show();
        refreshCalls();
        if (this.callsStatus != null) {
            this.callsStatus.setText(strRegisterWithOutcome + "\n\n" + TelecomCalls.stateLine(this.host));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCallsModal$19(final Button button, final TextView textView, View view) {
        button.setEnabled(false);
        CallManager.claimNumber(this.host, 5, new CallManager.Cb<String>() { // from class: app.control.launcher.ConnectionsPanel.1
            @Override // app.control.launcher.CallManager.Cb
            public void ok(String str) {
                button.setEnabled(true);
                String strAliasNumber = CallManager.aliasNumber(ConnectionsPanel.this.host);
                textView.setText("Your Control number: " + NumberMigration389.displayLine(ConnectionsPanel.this.host) + ".\n" + NumberMigration389.statusLine(ConnectionsPanel.this.host));
                Toast.makeText(ConnectionsPanel.this.host, "Your number is now " + str + (strAliasNumber.isEmpty() ? "." : "; " + strAliasNumber + " still works."), 1).show();
                ConnectionsPanel.this.refreshCalls();
            }

            @Override // app.control.launcher.CallManager.Cb
            public void err(String str) {
                button.setEnabled(true);
                Toast.makeText(ConnectionsPanel.this.host, str, 1).show();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCallsModal$22(final Button button, View view) {
        button.setEnabled(false);
        DemoCall.start(this.host, new DemoCall.StatusCb() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda130
            @Override // app.control.launcher.DemoCall.StatusCb
            public final void onStatus(String str) {
                ConnectionsPanel.this.lambda$buildCallsModal$20(button, str);
            }
        });
        this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda131
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.lambda$buildCallsModal$21(button);
            }
        }, 90000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCallsModal$20(Button button, String str) {
        if (this.demoCallStatus != null) {
            this.demoCallStatus.setText(str);
        }
        if (!DemoCall.isActive()) {
            button.setEnabled(true);
        }
        refreshCalls();
    }

    static /* synthetic */ void lambda$buildCallsModal$21(Button button) {
        if (!DemoCall.isActive()) {
            button.setEnabled(true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCallsModal$25(final Button button, View view) {
        button.setEnabled(false);
        DemoCall.callDemoNumber(this.host, new DemoCall.StatusCb() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda128
            @Override // app.control.launcher.DemoCall.StatusCb
            public final void onStatus(String str) {
                ConnectionsPanel.this.lambda$buildCallsModal$23(button, str);
            }
        });
        this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda129
            @Override // java.lang.Runnable
            public final void run() {
                button.setEnabled(true);
            }
        }, 30000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCallsModal$23(Button button, String str) {
        if (this.demoCallStatus != null) {
            this.demoCallStatus.setText(str);
        }
        button.setEnabled(true);
        refreshCalls();
    }

    private void buildTonesSection(LinearLayout linearLayout) {
        String str;
        linearLayout.addView(Ui.body(this.host, "Ringing tones. Ringback is what you hear while your call connects. Ringtone plays on Control's own incoming screen — when the stock phone app rings, Android uses the system ringtone and no app can override it."), Ui.wrap(0, 16, 0, 0, this.host));
        final TextView textViewBody = Ui.body(this.host, toneStatusLine());
        linearLayout.addView(textViewBody, Ui.wrap(0, 6, 0, 0, this.host));
        LinearLayout linearLayoutRow = Ui.row(this.host);
        Button buttonSmallButton = Ui.smallButton(this.host, "Ringback tone");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda68
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildTonesSection$26(textViewBody, view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this.host, "Ringtone");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda69
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildTonesSection$27(textViewBody, view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this.host));
        ThemedActivity themedActivity = this.host;
        if (CallTones.hasCustomFile(this.host)) {
            str = "Replace my audio file";
        } else {
            str = "Pick my audio file";
        }
        Button buttonSmallButton3 = Ui.smallButton(themedActivity, str);
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda70
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildTonesSection$28(view);
            }
        });
        linearLayout.addView(buttonSmallButton3, Ui.wrap(0, 8, 0, 0, this.host));
        LinearLayout linearLayoutRow2 = Ui.row(this.host);
        Button buttonSmallButton4 = Ui.smallButton(this.host, CallTones.hasRecorded(this.host, true) ? "Re-record ringback" : "Record ringback");
        buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda71
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildTonesSection$29(textViewBody, view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton4);
        Button buttonSmallButton5 = Ui.smallButton(this.host, CallTones.hasRecorded(this.host, false) ? "Re-record ringtone" : "Record ringtone");
        buttonSmallButton5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda72
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildTonesSection$30(textViewBody, view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton5);
        linearLayout.addView(linearLayoutRow2, Ui.wrap(0, 8, 0, 0, this.host));
        linearLayout.addView(Ui.body(this.host, "Record up to 30 seconds with the microphone; silence is trimmed and the recording loops while the call connects. Stored only on this phone."), Ui.wrap(0, 6, 0, 0, this.host));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTonesSection$26(TextView textView, View view) {
        pickTone(true, textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTonesSection$27(TextView textView, View view) {
        pickTone(false, textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTonesSection$28(View view) {
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
        intent.setType("audio/*");
        intent.addCategory("android.intent.category.OPENABLE");
        try {
            this.host.startActivityForResult(intent, REQ_TONE_FILE);
        } catch (Throwable th) {
            Toast.makeText(this.host, "No file picker available.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTonesSection$29(TextView textView, View view) {
        openRecorder(0, textView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTonesSection$30(TextView textView, View view) {
        openRecorder(1, textView);
    }

    private String toneStatusLine() {
        return "Ringback: " + CallTones.labelFor(CallTones.ringbackId(this.host)) + " · Ringtone: " + CallTones.labelFor(CallTones.ringtoneId(this.host)) + (CallTones.hasCustomFile(this.host) ? " · audio file saved" : "") + (CallTones.hasRecorded(this.host, true) ? " · ringback recording saved" : "") + (CallTones.hasRecorded(this.host, false) ? " · ringtone recording saved" : "");
    }

    private void pickTone(final boolean z, final TextView textView) {
        Ui.dialogBuilder(this.host).setTitle(z ? "Ringback tone" : "Ringtone").setItems(CallTones.LABELS, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda60
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ConnectionsPanel.this.lambda$pickTone$31(z, textView, dialogInterface, i);
            }
        }).setNegativeButton("Stop preview", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda61
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                CallTones.stopPreview();
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pickTone$31(boolean z, TextView textView, DialogInterface dialogInterface, int i) {
        String str = CallTones.IDS[i];
        if ("custom".equals(str) && !CallTones.hasCustomFile(this.host)) {
            Toast.makeText(this.host, "Pick an audio file first.", 1).show();
            return;
        }
        if ("recorded".equals(str) && !CallTones.hasRecorded(this.host, z)) {
            Toast.makeText(this.host, "Record one first.", 1).show();
            openRecorder(!z ? 1 : 0, textView);
            return;
        }
        if (z) {
            CallTones.setRingbackId(this.host, str);
        } else {
            CallTones.setRingtoneId(this.host, str);
        }
        textView.setText(toneStatusLine());
        CallTones.preview(this.host, str, z);
    }

    private void openRecorder(final int i, final TextView textView) {
        String str;
        File file;
        if (this.host.checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
            this.pendingRecordTarget = i;
            this.pendingToneStatus = textView;
            Toast.makeText(this.host, "Recording needs microphone permission — Android will ask next.", 1).show();
            try {
                this.host.requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, REQ_MIC);
                return;
            } catch (Throwable th) {
                this.pendingRecordTarget = -1;
                return;
            }
        }
        if (i == 0) {
            str = "Record ringback";
        } else {
            str = i == 1 ? "Record ringtone" : "Record greeting";
        }
        if (i == 0) {
            file = new File(this.host.getFilesDir(), "calltone-ringback.m4a");
        } else if (i == 1) {
            file = new File(this.host.getFilesDir(), "calltone-ringtone.m4a");
        } else {
            file = new File(Voicemail.greetingFile(this.host).getParentFile(), "greeting.m4a");
        }
        LinearLayout linearLayout = new LinearLayout(this.host);
        linearLayout.setOrientation(1);
        int i2 = (int) (this.host.getResources().getDisplayMetrics().density * 16.0f);
        linearLayout.setPadding(i2, i2, i2, 0);
        final TextView textViewBody = Ui.body(this.host, "Tap Record, make your sound (up to 30 seconds), tap Stop. Silence at both ends is trimmed automatically.");
        linearLayout.addView(textViewBody);
        final ProgressBar progressBar = new ProgressBar(this.host, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        linearLayout.addView(progressBar, Ui.wrap(0, 10, 0, 0, this.host));
        final TextView textViewBody2 = Ui.body(this.host, "");
        linearLayout.addView(textViewBody2, Ui.wrap(0, 6, 0, 0, this.host));
        LinearLayout linearLayoutRow = Ui.row(this.host);
        final Button buttonSmallButton = Ui.smallButton(this.host, "Record");
        final Button buttonSmallButton2 = Ui.smallButton(this.host, "Play back");
        buttonSmallButton2.setEnabled(false);
        linearLayoutRow.addView(buttonSmallButton);
        linearLayoutRow.addView(buttonSmallButton2);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 10, 0, 0, this.host));
        final ToneRecorder.Session[] sessionArr = new ToneRecorder.Session[1];
        final short[][] sArr = new short[1][];
        final File[] fileArr = new File[1];
        final boolean[] zArr = {false};
        final AlertDialog alertDialogCreate = Ui.dialogBuilder(this.host).setTitle(str).setView(linearLayout).setPositiveButton("Save", (DialogInterface.OnClickListener) null).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).create();
        final Runnable[] runnableArr = new Runnable[1];
        runnableArr[0] = new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda28
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.lambda$openRecorder$33(sessionArr, zArr, progressBar, textViewBody2, buttonSmallButton, runnableArr);
            }
        };
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda29
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$openRecorder$34(sessionArr, zArr, progressBar, buttonSmallButton, sArr, buttonSmallButton2, textViewBody2, textViewBody, fileArr, runnableArr, view);
            }
        });
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda30
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$openRecorder$36(fileArr, textViewBody, view);
            }
        });
        final File file2 = file;
        alertDialogCreate.setOnShowListener(new DialogInterface.OnShowListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda31
            @Override // android.content.DialogInterface.OnShowListener
            public final void onShow(DialogInterface dialogInterface) {
                ConnectionsPanel.this.lambda$openRecorder$40(alertDialogCreate, sessionArr, sArr, file2, textViewBody, i, textView, dialogInterface);
            }
        });
        alertDialogCreate.setOnDismissListener(new DialogInterface.OnDismissListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda32
            @Override // android.content.DialogInterface.OnDismissListener
            public final void onDismiss(DialogInterface dialogInterface) {
                ConnectionsPanel.lambda$openRecorder$41(zArr, sessionArr, dialogInterface);
            }
        });
        alertDialogCreate.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openRecorder$33(ToneRecorder.Session[] sessionArr, boolean[] zArr, ProgressBar progressBar, TextView textView, Button button, Runnable[] runnableArr) {
        ToneRecorder.Session session = sessionArr[0];
        if (session == null || !zArr[0]) {
            return;
        }
        progressBar.setProgress(Math.min(100, (int) (session.level() * 140.0f)));
        textView.setText("Recording… " + session.elapsedSeconds() + "s / 30s");
        if (session.isRecording() && session.elapsedSeconds() < 30) {
            this.ui.postDelayed(runnableArr[0], 100L);
        } else {
            button.performClick();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openRecorder$34(ToneRecorder.Session[] sessionArr, boolean[] zArr, ProgressBar progressBar, Button button, short[][] sArr, Button button2, TextView textView, TextView textView2, File[] fileArr, Runnable[] runnableArr, View view) {
        if (sessionArr[0] != null) {
            zArr[0] = false;
            short[] sArrStopCapture = sessionArr[0].stopCapture();
            sessionArr[0] = null;
            progressBar.setProgress(0);
            button.setText("Re-record");
            if (sArrStopCapture == null) {
                sArr[0] = null;
                button2.setEnabled(false);
                textView.setText("");
                textView2.setText("That take was silent or too short — tap Re-record and make some sound close to the microphone.");
                return;
            }
            sArr[0] = sArrStopCapture;
            fileArr[0] = ToneRecorder.save(this.host, sArrStopCapture, new File(this.host.getCacheDir(), "tone-preview.m4a"));
            button2.setEnabled(fileArr[0] != null);
            textView.setText(String.format(Locale.US, "Take: %.1f seconds after trimming.", Double.valueOf(ToneRecorder.secondsOf(sArrStopCapture))));
            textView2.setText("Play it back, re-record, or Save.");
            return;
        }
        Voicemail.stopPlayback();
        CallTones.stopPreview();
        ToneRecorder.Session sessionStart = ToneRecorder.start(this.host);
        if (sessionStart == null) {
            textView2.setText("Couldn't open the microphone — it may be busy in a call, or permission is off in Android Settings → Apps → Control → Permissions.");
            return;
        }
        sessionArr[0] = sessionStart;
        sArr[0] = null;
        button2.setEnabled(false);
        button.setText("Stop");
        textView2.setText("Recording…");
        zArr[0] = true;
        this.ui.post(runnableArr[0]);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openRecorder$36(File[] fileArr, final TextView textView, View view) {
        if (fileArr[0] != null) {
            textView.setText("Playing back…");
            Voicemail.playFile(this.host, fileArr[0], new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda138
                @Override // java.lang.Runnable
                public final void run() {
                    textView.setText("Play it back, re-record, or Save.");
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openRecorder$40(final AlertDialog alertDialog, final ToneRecorder.Session[] sessionArr, final short[][] sArr, final File file, final TextView textView, final int i, final TextView textView2, DialogInterface dialogInterface) {
        alertDialog.getButton(-1).setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda135
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$openRecorder$38(sessionArr, sArr, file, textView, alertDialog, i, textView2, view);
            }
        });
        alertDialog.getButton(-2).setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda136
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                alertDialog.dismiss();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openRecorder$38(ToneRecorder.Session[] sessionArr, short[][] sArr, File file, TextView textView, AlertDialog alertDialog, int i, TextView textView2, View view) {
        if (sessionArr[0] != null) {
            Toast.makeText(this.host, "Tap Stop first, then Save.", 0).show();
            return;
        }
        if (sArr[0] == null) {
            Toast.makeText(this.host, "Record something first.", 0).show();
            return;
        }
        File fileSave = ToneRecorder.save(this.host, sArr[0], file);
        if (fileSave == null) {
            textView.setText("Couldn't save the recording — storage may be full.");
            return;
        }
        File file2 = new File(file.getParentFile(), file.getName().replace(".m4a", "") + (fileSave.getName().endsWith(".wav") ? ".m4a" : ".wav"));
        if (!file2.equals(fileSave)) {
            file2.delete();
        }
        Voicemail.stopPlayback();
        alertDialog.dismiss();
        if (i == 0) {
            CallTones.setRingbackId(this.host, "recorded");
            Toast.makeText(this.host, "Recording saved as your ringback.", 1).show();
            CallTones.preview(this.host, "recorded", true);
        } else if (i == 1) {
            CallTones.setRingtoneId(this.host, "recorded");
            Toast.makeText(this.host, "Recording saved as your ringtone.", 1).show();
            CallTones.preview(this.host, "recorded", false);
        } else {
            if (this.voicemailStatus != null) {
                this.voicemailStatus.setText("Publishing greeting…");
            }
            Voicemail.publishGreeting(this.host, new Voicemail.Cb() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda112
                @Override // app.control.launcher.Voicemail.Cb
                public final void done(String str) {
                    ConnectionsPanel.this.lambda$openRecorder$37(str);
                }
            });
        }
        if (textView2 != null) {
            textView2.setText(toneStatusLine());
        }
        refreshAll();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openRecorder$37(String str) {
        if (this.voicemailStatus != null) {
            this.voicemailStatus.setText(str);
        }
    }

    static /* synthetic */ void lambda$openRecorder$41(boolean[] zArr, ToneRecorder.Session[] sessionArr, DialogInterface dialogInterface) {
        zArr[0] = false;
        if (sessionArr[0] != null) {
            sessionArr[0].cancel();
            sessionArr[0] = null;
        }
        Voicemail.stopPlayback();
    }

    private void buildVoicemailSection(LinearLayout linearLayout) {
        linearLayout.addView(Ui.body(this.host, "Voicemail. Unanswered, declined, or busy Control calls offer the caller your greeting, a beep, and up to 2 minutes to record. Messages keep on the relay 30 days (max 50). Answered calls are never recorded."), Ui.wrap(0, 16, 0, 0, this.host));
        Switch r0 = new Switch(this.host);
        r0.setText("Voicemail on");
        r0.setChecked(Voicemail.enabled(this.host));
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda107
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ConnectionsPanel.this.lambda$buildVoicemailSection$42(compoundButton, z);
            }
        });
        linearLayout.addView(r0, Ui.wrap(0, 8, 0, 0, this.host));
        final EditText editTextInput = Ui.input(this.host, "Greeting text (blank = default)");
        editTextInput.setText(Voicemail.greetingText(this.host));
        linearLayout.addView(editTextInput, Ui.wrap(0, 8, 0, 0, this.host));
        this.voicemailStatus = Ui.body(this.host, "");
        linearLayout.addView(this.voicemailStatus, Ui.wrap(0, 6, 0, 0, this.host));
        LinearLayout linearLayoutRow = Ui.row(this.host);
        Button buttonSmallButton = Ui.smallButton(this.host, "Save greeting");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda108
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildVoicemailSection$44(editTextInput, view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this.host, Voicemail.greetingFile(this.host).isFile() ? "Re-record greeting" : "Record greeting");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda109
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildVoicemailSection$45(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        Button buttonSmallButton3 = Ui.smallButton(this.host, "Play greeting");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda110
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildVoicemailSection$46(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton3);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this.host));
        final Button buttonSmallButton4 = Ui.smallButton(this.host, "Demo voicemail");
        buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda111
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildVoicemailSection$47(buttonSmallButton4, view);
            }
        });
        linearLayout.addView(buttonSmallButton4, Ui.wrap(0, 8, 0, 0, this.host));
        this.voicemailList = new LinearLayout(this.host);
        this.voicemailList.setOrientation(1);
        linearLayout.addView(this.voicemailList, Ui.wrap(0, 10, 0, 0, this.host));
        Voicemail.syncQuiet(this.host);
        this.ui.postDelayed(new ConnectionsPanel$$ExternalSyntheticLambda54(this), 2500L);
        refreshVoicemailList();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildVoicemailSection$42(CompoundButton compoundButton, boolean z) {
        String str;
        Voicemail.setEnabled(this.host, z);
        ThemedActivity themedActivity = this.host;
        if (z) {
            str = "Voicemail on — callers can leave messages.";
        } else {
            str = "Voicemail off — unanswered calls just end.";
        }
        Toast.makeText(themedActivity, str, 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildVoicemailSection$44(EditText editText, View view) {
        Voicemail.setGreetingText(this.host, editText.getText().toString());
        this.voicemailStatus.setText("Publishing greeting…");
        Voicemail.publishGreeting(this.host, new Voicemail.Cb() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda105
            @Override // app.control.launcher.Voicemail.Cb
            public final void done(String str) {
                ConnectionsPanel.this.lambda$buildVoicemailSection$43(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildVoicemailSection$43(String str) {
        this.voicemailStatus.setText(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildVoicemailSection$45(View view) {
        openRecorder(2, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildVoicemailSection$46(View view) {
        File fileGreetingFile = Voicemail.greetingFile(this.host);
        if (fileGreetingFile.isFile()) {
            Voicemail.playFile(this.host, fileGreetingFile, null);
            return;
        }
        String strGreetingText = Voicemail.greetingText(this.host);
        ThemedActivity themedActivity = this.host;
        if (strGreetingText.isEmpty()) {
            strGreetingText = Voicemail.defaultGreeting("you");
        }
        Voicemail.speak(themedActivity, strGreetingText, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildVoicemailSection$47(Button button, View view) {
        demoVoicemail(button);
    }

    private void demoVoicemail(final Button button) {
        if (this.demoVmRecording != null) {
            Voicemail.Recording recording = this.demoVmRecording;
            this.demoVmRecording = null;
            button.setText("Demo voicemail");
            int iMax = Math.max(1, recording.seconds());
            File fileStop = recording.stop();
            if (fileStop == null || iMax < 2) {
                this.voicemailStatus.setText("Demo message too short, dropped.");
                return;
            }
            this.voicemailStatus.setText("Sending demo voicemail…");
            Voicemail.deposit(this.host, RelayClient.myPub(this.host), "demo-vm-" + System.currentTimeMillis(), "demo", fileStop, iMax, new Voicemail.Cb() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda50
                @Override // app.control.launcher.Voicemail.Cb
                public final void done(String str) {
                    ConnectionsPanel.this.lambda$demoVoicemail$48(str);
                }
            });
            return;
        }
        button.setEnabled(false);
        this.voicemailStatus.setText("Demo voicemail: playing greeting…");
        Voicemail.Greeting greeting = new Voicemail.Greeting();
        greeting.text = Voicemail.greetingText(this.host);
        if (Voicemail.greetingFile(this.host).isFile()) {
            greeting.audioFile = Voicemail.greetingFile(this.host);
        }
        Voicemail.playGreeting(this.host, greeting, "you", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda51
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.lambda$demoVoicemail$50(button);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$demoVoicemail$48(String str) {
        this.voicemailStatus.setText(str);
        Voicemail.syncQuiet(this.host);
        this.ui.postDelayed(new ConnectionsPanel$$ExternalSyntheticLambda54(this), CamProxy.ANNOUNCE_INTERVAL_MS);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$demoVoicemail$50(final Button button) {
        this.voicemailStatus.setText("Demo voicemail: beep…");
        Voicemail.beepThen(this.host, new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda126
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.lambda$demoVoicemail$49(button);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$demoVoicemail$49(Button button) {
        this.demoVmRecording = Voicemail.startRecording(this.host, new File(this.host.getCacheDir(), "vm-demo.m4a"), Voicemail.MAX_SECONDS);
        button.setEnabled(true);
        if (this.demoVmRecording == null) {
            this.voicemailStatus.setText("Couldn't start recording (microphone).");
        } else {
            button.setText("Stop + send demo");
            this.voicemailStatus.setText("Recording demo message… tap Stop + send.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshVoicemailList() {
        if (this.voicemailList == null) {
            return;
        }
        this.voicemailList.removeAllViews();
        int iQueuedCount = Voicemail.queuedCount(this.host);
        if (iQueuedCount > 0) {
            this.voicemailList.addView(Ui.body(this.host, iQueuedCount + " voicemail(s) queued — retrying automatically."), Ui.wrap(0, 10, 0, 0, this.host));
        }
        List<Voicemail.Message> listLocalMessages = Voicemail.localMessages(this.host);
        if (listLocalMessages.isEmpty()) {
            this.voicemailList.addView(Ui.body(this.host, "No voicemail yet."));
            return;
        }
        for (final Voicemail.Message message : listLocalMessages) {
            String str = "";
            String strReplace = message.createdAt == null ? "" : message.createdAt.replace("T", StringUtils.SPACE).replace("Z", "");
            ThemedActivity themedActivity = this.host;
            String str2 = message.heard ? "" : "● NEW · ";
            String strTitle = message.title(this.host);
            int i = message.durationSec;
            String str3 = message.reason;
            String str4 = strReplace.isEmpty() ? "" : StringUtils.LF + strReplace;
            if (message.transcript != null && !message.transcript.isEmpty()) {
                str = "\n\"" + message.transcript + "\"";
            }
            TextView textViewBody = Ui.body(themedActivity, str2 + strTitle + " · " + i + "s · " + str3 + str4 + str);
            textViewBody.setTextIsSelectable(true);
            this.voicemailList.addView(textViewBody, Ui.wrap(0, 10, 0, 0, this.host));
            LinearLayout linearLayoutRow = Ui.row(this.host);
            Button buttonSmallButton = Ui.smallButton(this.host, "Play");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda118
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ConnectionsPanel.this.lambda$refreshVoicemailList$51(message, view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton);
            final Button buttonSmallButton2 = Ui.smallButton(this.host, "Transcribe");
            buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda119
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ConnectionsPanel.this.lambda$refreshVoicemailList$53(buttonSmallButton2, message, view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton2);
            Button buttonSmallButton3 = Ui.smallButton(this.host, "Delete");
            buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda120
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ConnectionsPanel.this.lambda$refreshVoicemailList$55(message, view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton3);
            this.voicemailList.addView(linearLayoutRow, Ui.wrap(0, 4, 0, 0, this.host));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshVoicemailList$51(Voicemail.Message message, View view) {
        Voicemail.markHeard(this.host, message);
        Voicemail.playFile(this.host, message.file, new ConnectionsPanel$$ExternalSyntheticLambda54(this));
        this.ui.postDelayed(new ConnectionsPanel$$ExternalSyntheticLambda54(this), 500L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshVoicemailList$53(final Button button, Voicemail.Message message, View view) {
        button.setEnabled(false);
        this.voicemailStatus.setText("Transcribing on-device…");
        Voicemail.transcribe(this.host, message, new Voicemail.Cb() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda76
            @Override // app.control.launcher.Voicemail.Cb
            public final void done(String str) {
                ConnectionsPanel.this.lambda$refreshVoicemailList$52(button, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshVoicemailList$52(Button button, String str) {
        button.setEnabled(true);
        this.voicemailStatus.setText(str);
        refreshVoicemailList();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshVoicemailList$55(Voicemail.Message message, View view) {
        Voicemail.delete(this.host, message, new Voicemail.Cb() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda134
            @Override // app.control.launcher.Voicemail.Cb
            public final void done(String str) {
                ConnectionsPanel.this.lambda$refreshVoicemailList$54(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshVoicemailList$54(String str) {
        this.voicemailStatus.setText(str);
        refreshVoicemailList();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshCalls() {
        try {
            String strSystemPhoneAppLine = TelecomCalls.systemPhoneAppLine(this.host);
            if (this.callsRowStatus != null) {
                this.callsRowStatus.setText(strSystemPhoneAppLine);
            }
            if (this.callsStatus != null) {
                this.callsStatus.setText(TelecomCalls.stateLine(this.host));
            }
        } catch (Throwable th) {
        }
    }

    private void buildUnifiedModal(LinearLayout linearLayout) {
        this.unifiedStatus = Ui.body(this.host, SmsRole.checklist(this.host));
        linearLayout.addView(this.unifiedStatus);
        this.unifiedSmsBtn = Ui.smallButton(this.host, "Make Control my SMS app");
        this.unifiedSmsBtn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda64
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildUnifiedModal$56(view);
            }
        });
        linearLayout.addView(this.unifiedSmsBtn);
        refreshUnified();
        Button buttonSmallButton = Ui.smallButton(this.host, "Notification access settings");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda65
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildUnifiedModal$57(view);
            }
        });
        linearLayout.addView(buttonSmallButton);
        linearLayout.addView(Ui.body(this.host, "In Messages, Filter cycles All / Starred / Texts / Control / Apps / Email / Spam-codes; search covers every source; star/archive rules apply uniformly. Carrier MMS (incl. group) downloads through your carrier where it allows; blocked/spam handling is the Spam/codes filter plus archive."));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildUnifiedModal$56(View view) {
        Toast.makeText(this.host, SmsRole.request(this.host), 1).show();
        refreshUnified();
        this.ui.postDelayed(new ConnectionsPanel$$ExternalSyntheticLambda27(this), 1500L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildUnifiedModal$57(View view) {
        try {
            this.host.startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        } catch (Exception e) {
            Toast.makeText(this.host, "Could not open settings: " + e.getMessage(), 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshUnified() {
        String str;
        try {
            boolean zIsDefault = SmsRole.isDefault(this.host);
            String str2 = "Control is your SMS app ✓";
            if (this.unifiedRowStatus != null) {
                TextView textView = this.unifiedRowStatus;
                if (zIsDefault) {
                    str = "Control is your SMS app ✓";
                } else {
                    str = "SMS app: " + SmsRole.defaultPackage(this.host);
                }
                textView.setText(str);
            }
            if (this.unifiedStatus != null) {
                this.unifiedStatus.setText(SmsRole.checklist(this.host));
            }
            if (this.unifiedSmsBtn != null) {
                Button button = this.unifiedSmsBtn;
                if (!zIsDefault) {
                    str2 = "Make Control my SMS app";
                }
                button.setText(str2);
                this.unifiedSmsBtn.setVisibility(zIsDefault ? 8 : 0);
                this.unifiedSmsBtn.setEnabled(!zIsDefault);
                if (zIsDefault) {
                    this.unifiedSmsBtn.setBackground(Ui.rounded(this.host, -13730510, 9.0f));
                    this.unifiedSmsBtn.setTextColor(-1);
                }
            }
        } catch (Throwable th) {
        }
    }

    private void buildMmscModal(LinearLayout linearLayout) {
        String strMyNumber = CallManager.myNumber(this.host);
        linearLayout.addView(Ui.body(this.host, "Relay MMSC + IMS for Control numbers: MMS with SMIL and media parts (delivery/read reports), SIP registrar, presence, MESSAGE and INVITE at " + (strMyNumber.isEmpty() ? "sip:<your number>@relay.eyeknow.app" : "sip:" + strMyNumber + "@relay.eyeknow.app") + ", and SMS-shaped messages (160-char segments, delivery receipts) to 5-digit Control numbers.\n\nCarrier SMS/MMS from real phones cannot reach 5-digit Control numbers: that needs carrier short-code provisioning and interconnect agreements no app can obtain. This MMSC/IMS service works between Control numbers on the relay; a provider texting number remains the bridge to real carrier messaging.\n\nRetention: relay keeps messages 30 days, max 100 per recipient, ~1 MB MMS media cap. Authenticated to your Control identity."), Ui.wrap(0, 8, 0, 0, this.host));
        this.mmscStatus = Ui.body(this.host, MmscIms.lastStatus(this.host).isEmpty() ? "Not checked yet." : MmscIms.lastStatus(this.host));
        this.mmscStatus.setTextIsSelectable(true);
        linearLayout.addView(this.mmscStatus, Ui.wrap(0, 10, 0, 0, this.host));
        String strInboxSummary = MmscIms.inboxSummary(this.host);
        if (!strInboxSummary.isEmpty()) {
            linearLayout.addView(Ui.body(this.host, strInboxSummary), Ui.wrap(0, 6, 0, 0, this.host));
        }
        final Button button = Ui.button(this.host, "Register SIP + check status", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda78
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildMmscModal$60(button, view);
            }
        });
        linearLayout.addView(button, Ui.wrap(0, 8, 0, 0, this.host));
        final Button button2 = Ui.button(this.host, "Test MMS + SIP + SMS to my number", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda79
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildMmscModal$63(button2, view);
            }
        });
        linearLayout.addView(button2, Ui.wrap(0, 8, 0, 0, this.host));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMmscModal$60(final Button button, View view) {
        button.setEnabled(false);
        if (this.mmscStatus != null) {
            this.mmscStatus.setText("Registering…");
        }
        MmscIms.refresh(this.host, new MmscIms.Cb() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda125
            @Override // app.control.launcher.MmscIms.Cb
            public final void done(String str) {
                ConnectionsPanel.this.lambda$buildMmscModal$59(button, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMmscModal$59(final Button button, final String str) {
        this.ui.post(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda52
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.lambda$buildMmscModal$58(button, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMmscModal$58(Button button, String str) {
        button.setEnabled(true);
        if (this.mmscStatus != null) {
            this.mmscStatus.setText(str);
        }
        refreshAll();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMmscModal$63(final Button button, View view) {
        button.setEnabled(false);
        if (this.mmscStatus != null) {
            this.mmscStatus.setText("Sending test messages to " + CallManager.myNumber(this.host) + "…");
        }
        MmscIms.testSendOwn(this.host, new MmscIms.Cb() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda103
            @Override // app.control.launcher.MmscIms.Cb
            public final void done(String str) {
                ConnectionsPanel.this.lambda$buildMmscModal$62(button, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMmscModal$62(final Button button, final String str) {
        this.ui.post(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda122
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.lambda$buildMmscModal$61(button, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMmscModal$61(Button button, String str) {
        button.setEnabled(true);
        if (this.mmscStatus != null) {
            this.mmscStatus.setText(str);
        }
        refreshAll();
    }

    private void buildTextingModal(LinearLayout linearLayout) {
        linearLayout.addView(Ui.body(this.host, ByoSms.statusLine(this.host) + "\nBuy your own number on Telnyx or Twilio and text from Control — no carrier plan needed."));
        Button button = Ui.button(this.host, "Set up texting number", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda47
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildTextingModal$64(view);
            }
        });
        linearLayout.addView(button, Ui.wrap(0, 8, 0, 0, this.host));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildTextingModal$64(View view) {
        this.host.startActivity(new Intent(this.host, (Class<?>) TextingNumberActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toggleHotspot() {
        if (PsiphonShare.running) {
            PsiphonShare.stop(this.host);
        } else {
            if (!PsiphonShare.hasPermission(this.host)) {
                requestPerms(new String[]{"android.permission.NEARBY_WIFI_DEVICES", "android.permission.ACCESS_FINE_LOCATION"});
            }
            PsiphonShare.start(this.host);
        }
        this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda121
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.refreshHotspot();
            }
        }, 800L);
        this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda121
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.refreshHotspot();
            }
        }, 2500L);
    }

    private void buildHotspotModal(LinearLayout linearLayout) {
        String str;
        this.hotspotStatus = Ui.body(this.host, "");
        this.hotspotStatus.setTextIsSelectable(true);
        linearLayout.addView(this.hotspotStatus);
        LinearLayout linearLayoutRow = Ui.row(this.host);
        final Button buttonSmallButton = Ui.smallButton(this.host, PsiphonShare.running ? "Stop hotspot" : "Start hotspot");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda44
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildHotspotModal$65(buttonSmallButton, view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this.host, "Psiphon share screen");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda45
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildHotspotModal$66(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        linearLayout.addView(linearLayoutRow);
        ThemedActivity themedActivity = this.host;
        if (PsiphonShare.autoOffMinutes == 0) {
            str = "never";
        } else {
            str = PsiphonShare.autoOffMinutes + " min";
        }
        final Button buttonSmallButton3 = Ui.smallButton(themedActivity, "Auto-off: " + str);
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda46
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildHotspotModal$67(buttonSmallButton3, view);
            }
        });
        linearLayout.addView(buttonSmallButton3);
        refreshHotspot();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildHotspotModal$65(Button button, View view) {
        toggleHotspot();
        button.setText(PsiphonShare.running ? "Stop hotspot" : "Start hotspot");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildHotspotModal$66(View view) {
        this.host.startActivity(new Intent(this.host, (Class<?>) PsiphonShareActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildHotspotModal$67(Button button, View view) {
        int i = 30;
        if (PsiphonShare.autoOffMinutes != 0) {
            i = PsiphonShare.autoOffMinutes == 30 ? 60 : 0;
        }
        PsiphonShare.setAutoOff(this.host, i);
        button.setText("Auto-off: " + (i == 0 ? "never" : i + " min"));
        refreshHotspot();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshHotspot() {
        String str;
        String str2;
        if (PsiphonShare.running) {
            String str3 = PsiphonShare.ssid;
            if (PsiphonShare.gatewayIp.isEmpty()) {
                str2 = "detecting IP";
            } else {
                str2 = PsiphonShare.gatewayIp + ":18080";
            }
            str = "On · " + str3 + " · proxy " + str2 + " · " + PsiphonShare.connectionsActive.get() + " client connection(s)";
        } else {
            str = "Off · share Psiphon by proxy";
        }
        if (this.hotspotRowStatus != null) {
            this.hotspotRowStatus.setText(str);
        }
        if (this.hotspotStatus != null) {
            StringBuilder sb = new StringBuilder();
            sb.append(PsiphonShare.status).append(StringUtils.LF);
            sb.append("Psiphon: ").append(PsiphonShare.psiphonPackage(this.host) == null ? "not installed" : "installed").append(" · VPN ").append(PsiphonShare.vpnActive(this.host) ? "active" : "not active").append(StringUtils.LF);
            if (PsiphonShare.running) {
                sb.append("SSID: ").append(PsiphonShare.ssid).append("\nPassword: ").append(PsiphonShare.password).append("\nClients connected (proxy): ").append(PsiphonShare.connectionsActive.get()).append(" active, ").append(PsiphonShare.connectionsTotal.get()).append(" total\n").append(PsiphonShare.instructions());
            } else {
                sb.append("Connect Psiphon first, then start. Clients join the hotspot and set the proxy shown here; only proxied apps use Psiphon.");
            }
            this.hotspotStatus.setText(sb.toString());
        }
    }

    private void buildWifiModal(LinearLayout linearLayout) {
        this.wifiStatus = Ui.body(this.host, "");
        linearLayout.addView(this.wifiStatus, Ui.wrap(0, 8, 0, 0, this.host));
        this.wifiGrantBtn = Ui.button(this.host, "Grant location permission (shows network names)", false);
        this.wifiGrantBtn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda55
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildWifiModal$68(view);
            }
        });
        linearLayout.addView(this.wifiGrantBtn, Ui.wrap(0, 8, 0, 0, this.host));
        LinearLayout linearLayoutRow = Ui.row(this.host);
        Button buttonSmallButton = Ui.smallButton(this.host, "Scan");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda56
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildWifiModal$69(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this.host, "Wi-Fi panel");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda57
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildWifiModal$70(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this.host));
        this.wifiScanBox = Ui.column(this.host);
        linearLayout.addView(this.wifiScanBox);
        this.wifiSwitch = bridgeSwitch(linearLayout, "Bridge switch — Wi-Fi", new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda58
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ConnectionsPanel.this.lambda$buildWifiModal$71(compoundButton, z);
            }
        });
        linearLayout.addView(Ui.body(this.host, "Open Wi-Fi diagnostics (last attempt):"), Ui.wrap(0, 8, 0, 0, this.host));
        final TextView textViewBody = Ui.body(this.host, OpenWifi.diagnostics(this.host));
        textViewBody.setTextIsSelectable(true);
        linearLayout.addView(textViewBody, Ui.wrap(0, 4, 0, 0, this.host));
        Button buttonSmallButton3 = Ui.smallButton(this.host, "Refresh diagnostics");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda59
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildWifiModal$72(textViewBody, view);
            }
        });
        linearLayout.addView(buttonSmallButton3, Ui.wrap(0, 4, 0, 0, this.host));
        refreshWifiScanResults();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildWifiModal$68(View view) {
        requestPerms(new String[]{"android.permission.ACCESS_FINE_LOCATION"});
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildWifiModal$69(View view) {
        scanWifi();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildWifiModal$70(View view) {
        openWifiPanel();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildWifiModal$71(CompoundButton compoundButton, boolean z) {
        flipWifi(z, this.wifiSwitch);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildWifiModal$72(TextView textView, View view) {
        textView.setText(OpenWifi.diagnostics(this.host));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openWifiPanel() {
        OpenWifi.openAndroidPanel(this.host, new OpenWifi.Outcome() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda33
            @Override // app.control.launcher.OpenWifi.Outcome
            public final void onResult(String str) {
                ConnectionsPanel.this.lambda$openWifiPanel$73(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openWifiPanel$73(String str) {
        Toast.makeText(this.host, str, 1).show();
    }

    private void flipWifi(boolean z, Switch r10) {
        bridgeToggle("Wi-Fi", z, r10, new BooleanSupplier() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda62
            @Override // java.util.function.BooleanSupplier
            public final boolean getAsBoolean() {
                return ConnectionsPanel.this.lambda$flipWifi$74();
            }
        }, new RadioCall() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda63
            @Override // app.control.launcher.ConnectionsPanel.RadioCall
            public final ShellBridgeClient.Response run(Context context, String str, boolean z2) {
                return BridgeControl.setWifi(context, str, z2);
            }
        }, false, null);
    }

    private WifiManager wifi() {
        return (WifiManager) this.host.getApplicationContext().getSystemService("wifi");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: wifiEnabled, reason: merged with bridge method [inline-methods] */
    public boolean lambda$flipWifi$74() {
        try {
            return wifi().isWifiEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean hasFineLocation() {
        return this.host.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshWifi() {
        String strReplace;
        WifiManager wifiManagerWifi = wifi();
        boolean zLambda$flipWifi$74 = lambda$flipWifi$74();
        StringBuilder sb = new StringBuilder();
        String str = "On";
        sb.append(zLambda$flipWifi$74 ? "On" : "Off");
        if (zLambda$flipWifi$74) {
            try {
                WifiInfo connectionInfo = wifiManagerWifi.getConnectionInfo();
                if (connectionInfo != null && connectionInfo.getNetworkId() != -1) {
                    String ssid = connectionInfo.getSSID();
                    if (!hasFineLocation()) {
                        sb.append(" · Connected — name hidden until location permission is granted");
                        strReplace = "Connected (name hidden)";
                    } else if (ssid == null || ssid.equals("<unknown ssid>")) {
                        sb.append(" · Connected");
                        strReplace = "Connected";
                    } else {
                        strReplace = ssid.replace("\"", "");
                        sb.append(" · Connected to ").append(strReplace);
                    }
                    String str2 = "On · " + strReplace;
                    int ipAddress = connectionInfo.getIpAddress();
                    if (ipAddress != 0) {
                        sb.append(" · ").append(ipAddress & 255).append('.').append((ipAddress >> 8) & 255).append('.').append((ipAddress >> 16) & 255).append('.').append((ipAddress >> 24) & 255);
                    }
                    if (connectionInfo.getLinkSpeed() > 0) {
                        sb.append(" · ").append(connectionInfo.getLinkSpeed()).append(" Mbps");
                    }
                    str = str2;
                } else {
                    sb.append(" · Not connected");
                    str = "On · Not connected";
                }
            } catch (Exception e) {
                sb.append(" · (status limited)");
            }
        } else {
            str = "Off";
        }
        this.wifiRowStatus.setText(str);
        if (this.wifiStatus != null) {
            this.wifiStatus.setText(sb.toString());
        }
        if (this.wifiGrantBtn != null) {
            this.wifiGrantBtn.setVisibility(hasFineLocation() ? 8 : 0);
        }
        syncSwitch(this.wifiSwitch, zLambda$flipWifi$74);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void scanWifi() {
        boolean zStartScan;
        String str;
        if (!hasFineLocation()) {
            Toast.makeText(this.host, "Wi-Fi scans need the location permission (Android's rule, not ours).", 1).show();
            requestPerms(new String[]{"android.permission.ACCESS_FINE_LOCATION"});
            return;
        }
        try {
            zStartScan = wifi().startScan();
        } catch (Exception e) {
            zStartScan = false;
        }
        ThemedActivity themedActivity = this.host;
        if (zStartScan) {
            str = "Scanning… (Android throttles scans to a few per minute)";
        } else {
            str = "Scan didn't start — Android throttles scans, or location services are off.";
        }
        Toast.makeText(themedActivity, str, 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshWifiScanResults() {
        if (this.wifiScanBox == null) {
            return;
        }
        try {
            List<ScanResult> scanResults = wifi().getScanResults();
            if (scanResults == null) {
                return;
            }
            this.wifiScanBox.removeAllViews();
            scanResults.sort(new Comparator() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda66
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return ConnectionsPanel.lambda$refreshWifiScanResults$76((ScanResult) obj, (ScanResult) obj2);
                }
            });
            int i = 0;
            for (final ScanResult scanResult : scanResults) {
                if (scanResult.SSID != null && !scanResult.SSID.isEmpty()) {
                    int i2 = i + 1;
                    if (i >= 12) {
                        i = i2;
                        break;
                    }
                    Button buttonSmallButton = Ui.smallButton(this.host, scanResult.SSID + "  ·  " + scanResult.level + " dBm" + (isOpenNet(scanResult) ? "  ·  open" : "  ·  secured"));
                    buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda67
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            ConnectionsPanel.this.lambda$refreshWifiScanResults$77(scanResult, view);
                        }
                    });
                    this.wifiScanBox.addView(buttonSmallButton, Ui.wrap(0, 4, 0, 0, this.host));
                    i = i2;
                }
            }
            if (i > 0) {
                this.wifiScanBox.addView(Ui.body(this.host, "Tapping a network suggests it to Android with the password you type — Android makes the final call on connecting."), Ui.wrap(0, 4, 0, 0, this.host));
            }
        } catch (Exception e) {
        }
    }

    static /* synthetic */ int lambda$refreshWifiScanResults$76(ScanResult scanResult, ScanResult scanResult2) {
        return scanResult2.level - scanResult.level;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshWifiScanResults$77(ScanResult scanResult, View view) {
        suggestNetwork(scanResult);
    }

    private static boolean isOpenNet(ScanResult scanResult) {
        return scanResult.capabilities == null || !(scanResult.capabilities.contains("WPA") || scanResult.capabilities.contains("WEP"));
    }

    private void suggestNetwork(final ScanResult scanResult) {
        if (Build.VERSION.SDK_INT < 29) {
            Toast.makeText(this.host, "Suggesting networks needs Android 10+.", 1).show();
            return;
        }
        if (isOpenNet(scanResult)) {
            doSuggest(scanResult.SSID, null);
            return;
        }
        final EditText editTextInput = Ui.input(this.host, "Password for " + scanResult.SSID);
        Ui.dialogBuilder(this.host).setTitle("Connect to " + scanResult.SSID).setView(editTextInput).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Suggest", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda73
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ConnectionsPanel.this.lambda$suggestNetwork$78(scanResult, editTextInput, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$suggestNetwork$78(ScanResult scanResult, EditText editText, DialogInterface dialogInterface, int i) {
        doSuggest(scanResult.SSID, editText.getText().toString());
    }

    private void doSuggest(String str, String str2) {
        String str3;
        try {
            WifiNetworkSuggestion.Builder ssid = new WifiNetworkSuggestion.Builder().setSsid(str);
            if (str2 != null && !str2.isEmpty()) {
                ssid.setWpa2Passphrase(str2);
            }
            ArrayList arrayList = new ArrayList();
            arrayList.add(ssid.build());
            int iAddNetworkSuggestions = wifi().addNetworkSuggestions(arrayList);
            ThemedActivity themedActivity = this.host;
            if (iAddNetworkSuggestions == 0) {
                str3 = "Suggested — Android will connect when it decides (watch the Wi-Fi panel).";
            } else {
                str3 = "Android refused the suggestion (status " + iAddNetworkSuggestions + ").";
            }
            Toast.makeText(themedActivity, str3, 1).show();
        } catch (Exception e) {
            Toast.makeText(this.host, "Couldn't suggest that network: " + e.getClass().getSimpleName(), 1).show();
        }
    }

    private void buildBluetoothModal(LinearLayout linearLayout) {
        this.btStatus = Ui.body(this.host, "");
        linearLayout.addView(this.btStatus, Ui.wrap(0, 8, 0, 0, this.host));
        this.btBox = Ui.column(this.host);
        linearLayout.addView(this.btBox);
        LinearLayout linearLayoutRow = Ui.row(this.host);
        Button buttonSmallButton = Ui.smallButton(this.host, "Turn on Bluetooth");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda88
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildBluetoothModal$79(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this.host, "Scan for devices");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda89
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildBluetoothModal$80(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        Button buttonSmallButton3 = Ui.smallButton(this.host, "Bluetooth settings");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda90
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildBluetoothModal$81(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton3);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this.host));
        this.btSwitch = bridgeSwitch(linearLayout, "Bridge switch — Bluetooth", new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda91
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ConnectionsPanel.this.lambda$buildBluetoothModal$82(compoundButton, z);
            }
        });
        refreshFoundBox();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildBluetoothModal$79(View view) {
        requestBtEnable();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildBluetoothModal$80(View view) {
        scanBluetooth();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildBluetoothModal$81(View view) {
        openBluetoothSettings();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildBluetoothModal$82(CompoundButton compoundButton, boolean z) {
        flipBluetooth(z, this.btSwitch);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openBluetoothSettings() {
        openSystem("android.settings.BLUETOOTH_SETTINGS");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestBtEnable() {
        try {
            this.host.startActivity(new Intent("android.bluetooth.adapter.action.REQUEST_ENABLE"));
        } catch (Exception e) {
            openSystem("android.settings.BLUETOOTH_SETTINGS");
        }
    }

    private void flipBluetooth(boolean z, Switch r10) {
        bridgeToggle("Bluetooth", z, r10, new BooleanSupplier() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda74
            @Override // java.util.function.BooleanSupplier
            public final boolean getAsBoolean() {
                return ConnectionsPanel.this.lambda$flipBluetooth$83();
            }
        }, new RadioCall() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda75
            @Override // app.control.launcher.ConnectionsPanel.RadioCall
            public final ShellBridgeClient.Response run(Context context, String str, boolean z2) {
                return BridgeControl.setBluetooth(context, str, z2);
            }
        }, false, null);
    }

    private BluetoothAdapter bt() {
        return BluetoothAdapter.getDefaultAdapter();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: btEnabled, reason: merged with bridge method [inline-methods] */
    public boolean lambda$flipBluetooth$83() {
        try {
            BluetoothAdapter bluetoothAdapterBt = bt();
            return bluetoothAdapterBt != null && bluetoothAdapterBt.isEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean hasBtPerms() {
        if (Build.VERSION.SDK_INT < 31) {
            return true;
        }
        return this.host.checkSelfPermission("android.permission.BLUETOOTH_SCAN") == 0 && this.host.checkSelfPermission("android.permission.BLUETOOTH_CONNECT") == 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshBluetooth() {
        BluetoothAdapter bluetoothAdapterBt = bt();
        if (bluetoothAdapterBt == null) {
            this.btRowStatus.setText("No Bluetooth radio");
            if (this.btStatus != null) {
                this.btStatus.setText("This phone has no Bluetooth radio.");
            }
            syncSwitch(this.btSwitch, false);
            return;
        }
        boolean zLambda$flipBluetooth$83 = lambda$flipBluetooth$83();
        StringBuilder sb = new StringBuilder(zLambda$flipBluetooth$83 ? "On" : "Off");
        String str = zLambda$flipBluetooth$83 ? "On" : "Off";
        if (this.btBox != null) {
            this.btBox.removeAllViews();
        }
        if (zLambda$flipBluetooth$83 && hasBtPerms()) {
            try {
                Set<BluetoothDevice> bondedDevices = bluetoothAdapterBt.getBondedDevices();
                sb.append(" · ").append(bondedDevices.size()).append(" paired");
                str = "On · " + bondedDevices.size() + " paired";
                if (this.btBox != null) {
                    Iterator<BluetoothDevice> it = bondedDevices.iterator();
                    while (it.hasNext()) {
                        this.btBox.addView(Ui.body(this.host, "Paired: " + safeBtName(it.next())), Ui.wrap(0, 2, 0, 0, this.host));
                    }
                }
            } catch (Exception e) {
                sb.append(" · (paired list needs Bluetooth permission)");
                str = "On · permission needed";
            }
        } else if (zLambda$flipBluetooth$83) {
            sb.append(" · Grant Bluetooth permission to list devices");
            str = "On · permission needed";
        }
        this.btRowStatus.setText(str);
        if (this.btStatus != null) {
            this.btStatus.setText(sb.toString());
        }
        syncSwitch(this.btSwitch, zLambda$flipBluetooth$83);
    }

    private String safeBtName(BluetoothDevice bluetoothDevice) {
        try {
            String name = bluetoothDevice.getName();
            return (name == null || name.isEmpty()) ? bluetoothDevice.getAddress() : name;
        } catch (Exception e) {
            return "(name needs permission)";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void scanBluetooth() {
        String str;
        BluetoothAdapter bluetoothAdapterBt = bt();
        if (bluetoothAdapterBt == null) {
            Toast.makeText(this.host, "No Bluetooth radio.", 1).show();
            return;
        }
        if (!lambda$flipBluetooth$83()) {
            Toast.makeText(this.host, "Bluetooth is off — turn it on first.", 1).show();
            return;
        }
        if (!hasBtPerms()) {
            requestPerms(new String[]{"android.permission.BLUETOOTH_SCAN", "android.permission.BLUETOOTH_CONNECT"});
            return;
        }
        this.foundDevices.clear();
        refreshFoundBox();
        try {
            if (bluetoothAdapterBt.isDiscovering()) {
                bluetoothAdapterBt.cancelDiscovery();
            }
            boolean zStartDiscovery = bluetoothAdapterBt.startDiscovery();
            ThemedActivity themedActivity = this.host;
            if (zStartDiscovery) {
                str = "Scanning for ~12 seconds… tap a device to pair.";
            } else {
                str = "Discovery didn't start.";
            }
            Toast.makeText(themedActivity, str, 1).show();
        } catch (Exception e) {
            Toast.makeText(this.host, "Discovery failed: " + e.getClass().getSimpleName(), 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onBtFound(BluetoothDevice bluetoothDevice) {
        Iterator<BluetoothDevice> it = this.foundDevices.iterator();
        while (it.hasNext()) {
            try {
                if (it.next().getAddress().equals(bluetoothDevice.getAddress())) {
                    return;
                }
            } catch (Exception e) {
            }
        }
        this.foundDevices.add(bluetoothDevice);
        refreshFoundBox();
    }

    private void refreshFoundBox() {
        refreshBluetooth();
        if (this.btBox == null) {
            return;
        }
        for (final BluetoothDevice bluetoothDevice : this.foundDevices) {
            Button buttonSmallButton = Ui.smallButton(this.host, "Found: " + safeBtName(bluetoothDevice) + " — tap to pair");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda113
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ConnectionsPanel.this.lambda$refreshFoundBox$85(bluetoothDevice, view);
                }
            });
            this.btBox.addView(buttonSmallButton, Ui.wrap(0, 4, 0, 0, this.host));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshFoundBox$85(BluetoothDevice bluetoothDevice, View view) {
        String str;
        try {
            boolean zCreateBond = bluetoothDevice.createBond();
            ThemedActivity themedActivity = this.host;
            if (zCreateBond) {
                str = "Pairing started — watch for the system prompt.";
            } else {
                str = "Pairing didn't start.";
            }
            Toast.makeText(themedActivity, str, 1).show();
        } catch (Exception e) {
            Toast.makeText(this.host, "Pairing failed: " + e.getClass().getSimpleName(), 1).show();
        }
    }

    private void buildCellularModal(LinearLayout linearLayout) {
        this.cellStatus = Ui.body(this.host, "");
        linearLayout.addView(this.cellStatus, Ui.wrap(0, 8, 0, 0, this.host));
        this.cellGrantBtn = Ui.button(this.host, "Grant phone-state permission (network type + signal)", false);
        this.cellGrantBtn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda114
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildCellularModal$86(view);
            }
        });
        linearLayout.addView(this.cellGrantBtn, Ui.wrap(0, 8, 0, 0, this.host));
        LinearLayout linearLayoutRow = Ui.row(this.host);
        Button buttonSmallButton = Ui.smallButton(this.host, "Internet panel");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda115
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildCellularModal$87(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this.host, "Mobile data settings");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda116
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildCellularModal$88(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this.host));
        this.dataSwitch = bridgeSwitch(linearLayout, "Bridge switch — Mobile data", new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda117
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ConnectionsPanel.this.lambda$buildCellularModal$89(compoundButton, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCellularModal$86(View view) {
        requestPerms(new String[]{"android.permission.READ_PHONE_STATE"});
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCellularModal$87(View view) {
        openInternetPanel();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCellularModal$88(View view) {
        openMobileSettings();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildCellularModal$89(CompoundButton compoundButton, boolean z) {
        flipMobileData(z, this.dataSwitch);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openInternetPanel() {
        openPanel("android.settings.panel.action.INTERNET_CONNECTIVITY", "android.settings.NETWORK_OPERATOR_SETTINGS");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openMobileSettings() {
        openSystem("android.settings.NETWORK_OPERATOR_SETTINGS");
    }

    private void flipMobileData(boolean z, Switch r10) {
        bridgeToggle("Mobile data", z, r10, new BooleanSupplier() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda139
            @Override // java.util.function.BooleanSupplier
            public final boolean getAsBoolean() {
                return ConnectionsPanel.this.lambda$flipMobileData$90();
            }
        }, new RadioCall() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda140
            @Override // app.control.launcher.ConnectionsPanel.RadioCall
            public final ShellBridgeClient.Response run(Context context, String str, boolean z2) {
                return BridgeControl.setMobileData(context, str, z2);
            }
        }, false, null);
    }

    private TelephonyManager tel() {
        return (TelephonyManager) this.host.getSystemService("phone");
    }

    private boolean hasPhoneState() {
        return this.host.checkSelfPermission("android.permission.READ_PHONE_STATE") == 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: mobileDataOn, reason: merged with bridge method [inline-methods] */
    public boolean lambda$flipMobileData$90() {
        try {
            return tel().getDataState() != 0;
        } catch (Exception e) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshCellular() {
        String networkOperatorName;
        boolean zLambda$flipMobileData$90;
        String str;
        String str2 = BooleanUtils.ON;
        TelephonyManager telephonyManagerTel = tel();
        StringBuilder sb = new StringBuilder();
        String strNetworkTypeName = "—";
        try {
            networkOperatorName = telephonyManagerTel.getNetworkOperatorName();
            if (networkOperatorName == null || networkOperatorName.isEmpty()) {
                networkOperatorName = "—";
            }
        } catch (Exception e) {
            networkOperatorName = "—";
        }
        sb.append("Carrier: ").append(networkOperatorName);
        if (hasPhoneState()) {
            try {
                strNetworkTypeName = networkTypeName(telephonyManagerTel.getDataNetworkType());
                sb.append(" · Network: ").append(strNetworkTypeName);
            } catch (Exception e2) {
                sb.append(" · Network: —");
            }
            try {
                SignalStrength signalStrength = telephonyManagerTel.getSignalStrength();
                if (signalStrength != null) {
                    sb.append(" · Signal: level ").append(signalStrength.getLevel()).append("/4");
                }
            } catch (Exception e3) {
            }
            try {
                ServiceState serviceState = telephonyManagerTel.getServiceState();
                if (serviceState != null && serviceState.getRoaming()) {
                    sb.append(" · Roaming");
                }
            } catch (Exception e4) {
            }
            try {
                zLambda$flipMobileData$90 = lambda$flipMobileData$90();
                try {
                    sb.append(" · Mobile data: ").append(zLambda$flipMobileData$90 ? BooleanUtils.ON : "off");
                } catch (Exception e5) {
                }
            } catch (Exception e6) {
                zLambda$flipMobileData$90 = false;
            }
            if (!zLambda$flipMobileData$90) {
                str2 = "off";
            }
            str = networkOperatorName + " · " + strNetworkTypeName + " · data " + str2;
        } else {
            sb.append(" · Grant phone-state permission for network type, signal and roaming");
            str = networkOperatorName + " · permission needed";
        }
        this.cellRowStatus.setText(str);
        if (this.cellStatus != null) {
            this.cellStatus.setText(sb.toString());
        }
        if (this.cellGrantBtn != null) {
            this.cellGrantBtn.setVisibility(hasPhoneState() ? 8 : 0);
        }
        syncSwitch(this.dataSwitch, lambda$flipMobileData$90());
    }

    private static String networkTypeName(int i) {
        switch (i) {
            case 0:
                return "unknown";
            case 1:
            case 2:
                return "2G";
            case 8:
            case 9:
            case 10:
            case 15:
                return "3G (HSPA)";
            case 13:
                return "LTE";
            case 18:
                return "Wi-Fi calling (IWLAN)";
            case 20:
                return "5G (NR)";
            default:
                return "type " + i;
        }
    }

    private void buildAirplaneModal(LinearLayout linearLayout) {
        this.airplaneStatus = Ui.body(this.host, "");
        linearLayout.addView(this.airplaneStatus, Ui.wrap(0, 8, 0, 0, this.host));
        Button buttonSmallButton = Ui.smallButton(this.host, "Airplane mode settings");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda80
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildAirplaneModal$92(view);
            }
        });
        linearLayout.addView(buttonSmallButton, Ui.wrap(0, 8, 0, 0, this.host));
        this.airplaneSwitch = bridgeSwitch(linearLayout, "Bridge switch — Airplane mode", new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda81
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ConnectionsPanel.this.lambda$buildAirplaneModal$93(compoundButton, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAirplaneModal$92(View view) {
        openAirplaneSettings();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildAirplaneModal$93(CompoundButton compoundButton, boolean z) {
        flipAirplane(z, this.airplaneSwitch);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openAirplaneSettings() {
        openSystem("android.settings.AIRPLANE_MODE_SETTINGS");
    }

    private void flipAirplane(boolean z, Switch r10) {
        bridgeToggle("Airplane mode", z, r10, new BooleanSupplier() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda101
            @Override // java.util.function.BooleanSupplier
            public final boolean getAsBoolean() {
                return ConnectionsPanel.this.lambda$flipAirplane$94();
            }
        }, new RadioCall() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda102
            @Override // app.control.launcher.ConnectionsPanel.RadioCall
            public final ShellBridgeClient.Response run(Context context, String str, boolean z2) {
                return BridgeControl.setAirplaneMode(context, str, z2);
            }
        }, true, "Turning airplane mode ON drops EVERY radio — Wi-Fi, Bluetooth, cellular and NFC — including every walkie-talkie path. The bridge itself is local and keeps running, so you can turn it back off here.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: airplaneOn, reason: merged with bridge method [inline-methods] */
    public boolean lambda$flipAirplane$94() {
        try {
            return Settings.Global.getInt(this.host.getContentResolver(), "airplane_mode_on", 0) != 0;
        } catch (Exception e) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshAirplane() {
        String str = lambda$flipAirplane$94() ? "ON — all radios are down" : "Off";
        this.airplaneRowStatus.setText(str);
        if (this.airplaneStatus != null) {
            this.airplaneStatus.setText(str);
        }
        syncSwitch(this.airplaneSwitch, lambda$flipAirplane$94());
    }

    private void buildNfcModal(LinearLayout linearLayout) {
        this.nfcStatus = Ui.body(this.host, "");
        linearLayout.addView(this.nfcStatus, Ui.wrap(0, 8, 0, 0, this.host));
        Button buttonSmallButton = Ui.smallButton(this.host, "NFC settings");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda132
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildNfcModal$96(view);
            }
        });
        linearLayout.addView(buttonSmallButton, Ui.wrap(0, 8, 0, 0, this.host));
        this.nfcSwitch = bridgeSwitch(linearLayout, "Bridge switch — NFC", new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda133
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ConnectionsPanel.this.lambda$buildNfcModal$97(compoundButton, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildNfcModal$96(View view) {
        openNfcSettings();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildNfcModal$97(CompoundButton compoundButton, boolean z) {
        flipNfc(z, this.nfcSwitch);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openNfcSettings() {
        try {
            this.host.startActivity(new Intent("android.settings.NFC_SETTINGS"));
        } catch (Exception e) {
            openSystem("android.settings.WIRELESS_SETTINGS");
        }
    }

    private void flipNfc(boolean z, Switch r10) {
        bridgeToggle("NFC", z, r10, new BooleanSupplier() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda48
            @Override // java.util.function.BooleanSupplier
            public final boolean getAsBoolean() {
                return ConnectionsPanel.this.lambda$flipNfc$98();
            }
        }, new RadioCall() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda49
            @Override // app.control.launcher.ConnectionsPanel.RadioCall
            public final ShellBridgeClient.Response run(Context context, String str, boolean z2) {
                return BridgeControl.setNfc(context, str, z2);
            }
        }, false, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: nfcOn, reason: merged with bridge method [inline-methods] */
    public boolean lambda$flipNfc$98() {
        try {
            NfcAdapter defaultAdapter = NfcAdapter.getDefaultAdapter(this.host);
            return defaultAdapter != null && defaultAdapter.isEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshNfc() {
        NfcAdapter defaultAdapter;
        String str;
        try {
            defaultAdapter = NfcAdapter.getDefaultAdapter(this.host);
        } catch (Exception e) {
            defaultAdapter = null;
        }
        String str2 = "On";
        if (defaultAdapter == null) {
            str = "This phone has no NFC radio.";
        } else {
            str = defaultAdapter.isEnabled() ? "On" : "Off";
        }
        TextView textView = this.nfcRowStatus;
        if (defaultAdapter == null) {
            str2 = "No NFC radio";
        } else if (!defaultAdapter.isEnabled()) {
            str2 = "Off";
        }
        textView.setText(str2);
        if (this.nfcStatus != null) {
            this.nfcStatus.setText(str);
        }
        syncSwitch(this.nfcSwitch, lambda$flipNfc$98());
        if (this.nfcSwitch == null || defaultAdapter != null) {
            return;
        }
        this.nfcSwitch.setVisibility(8);
    }

    private void buildLocationModal(LinearLayout linearLayout) {
        this.locStatus = Ui.body(this.host, "");
        linearLayout.addView(this.locStatus, Ui.wrap(0, 8, 0, 0, this.host));
        Button buttonSmallButton = Ui.smallButton(this.host, "Location settings");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda53
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildLocationModal$100(view);
            }
        });
        linearLayout.addView(buttonSmallButton, Ui.wrap(0, 8, 0, 0, this.host));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildLocationModal$100(View view) {
        openLocationSettings();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openLocationSettings() {
        openSystem("android.settings.LOCATION_SOURCE_SETTINGS");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshLocation() {
        LocationManager locationManager = (LocationManager) this.host.getSystemService("location");
        boolean zIsLocationEnabled = false;
        try {
            if (Build.VERSION.SDK_INT >= 28) {
                zIsLocationEnabled = locationManager.isLocationEnabled();
            } else if (locationManager.isProviderEnabled("gps") || locationManager.isProviderEnabled("network")) {
                zIsLocationEnabled = true;
            }
        } catch (Exception e) {
        }
        String str = zIsLocationEnabled ? "On" : "Off";
        this.locRowStatus.setText(str);
        if (this.locStatus != null) {
            this.locStatus.setText(str);
        }
    }

    private void buildFilterModal(LinearLayout linearLayout) {
        this.filterStatus = Ui.body(this.host, "");
        linearLayout.addView(this.filterStatus, Ui.wrap(0, 8, 0, 0, this.host));
        Button buttonSmallButton = Ui.smallButton(this.host, "Open filter settings");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda127
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildFilterModal$101(view);
            }
        });
        linearLayout.addView(buttonSmallButton, Ui.wrap(0, 8, 0, 0, this.host));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildFilterModal$101(View view) {
        openFilterSettings();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openFilterSettings() {
        SettingsActivity.openFloating(this.host);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshFilter() {
        String str;
        boolean z = Prefs.get(this.host).getBoolean(Prefs.KEY_FILTER_ON, false);
        try {
            String string = Settings.Global.getString(this.host.getContentResolver(), "private_dns_mode");
            String string2 = Settings.Global.getString(this.host.getContentResolver(), "private_dns_specifier");
            if ("off".equals(string)) {
                str = "off";
            } else if ("hostname".equals(string)) {
                if (string2 == null) {
                    string2 = "?";
                }
                str = "hostname (" + string2 + ")";
            } else {
                str = "automatic";
            }
        } catch (Exception e) {
            str = "unknown";
        }
        String str2 = "Ad filter VPN: " + (z ? BooleanUtils.ON : "off") + " · Private DNS: " + str;
        this.filterRowStatus.setText(str2);
        if (this.filterStatus != null) {
            this.filterStatus.setText(str2);
        }
    }

    private void buildMeshModal(LinearLayout linearLayout) {
        this.meshStatus = Ui.body(this.host, "");
        linearLayout.addView(this.meshStatus, Ui.wrap(0, 8, 0, 0, this.host));
        linearLayout.addView(Ui.body(this.host, "Mesh sharing is off unless you turn it on below. When on, this phone shares its Wi-Fi or mobile-data connection over Control's own mesh protocol (gateway relay), with a Wi-Fi Direct group only as a last resort. Mobile-data sharing needs its own switch because it is metered. If this phone's internet comes through Psiphon, mesh traffic exits via Psiphon's SOCKS proxy (127.0.0.1:1080). Android allows one VPN at a time: on the gateway, Psiphon is that VPN — Control's filter/NAT VPN stays off there; on the client, Control's mesh TUN is its VPN. "), Ui.wrap(0, 8, 0, 0, this.host));
        this.meshUseSwitch = meshSwitch(linearLayout, "Use mesh internet when offline", new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda37
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ConnectionsPanel.this.lambda$buildMeshModal$102(compoundButton, z);
            }
        });
        MeshHotspotGuard.addMeshSwitches(this, linearLayout);
        LinearLayout linearLayoutRow = Ui.row(this.host);
        Button buttonSmallButton = Ui.smallButton(this.host, "Find nearby phones");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda38
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildMeshModal$103(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        this.meshConsentBtn = Ui.smallButton(this.host, "Grant VPN permission");
        this.meshConsentBtn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda39
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildMeshModal$104(view);
            }
        });
        linearLayoutRow.addView(this.meshConsentBtn);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this.host));
        Button buttonSmallButton2 = Ui.smallButton(this.host, "Grant nearby permission");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda40
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildMeshModal$105(view);
            }
        });
        linearLayout.addView(buttonSmallButton2, Ui.wrap(0, 8, 0, 0, this.host));
        linearLayout.addView(Ui.body(this.host, "Diagnostic (open on BOTH phones — each names its exact stage):"), Ui.wrap(0, 8, 0, 0, this.host));
        this.meshDiag = Ui.body(this.host, MeshInternet.diagText());
        this.meshDiag.setTextIsSelectable(true);
        this.meshDiag.setTypeface(Typeface.MONOSPACE);
        this.meshDiag.setTextSize(12.0f);
        linearLayout.addView(this.meshDiag, Ui.wrap(0, 4, 0, 0, this.host));
        MeshInternet.reconcile(this.host, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMeshModal$102(CompoundButton compoundButton, boolean z) {
        setMeshUse(z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMeshModal$103(View view) {
        findNearbyPhones();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMeshModal$104(View view) {
        Intent intentPrepare = VpnService.prepare(this.host);
        if (intentPrepare != null) {
            this.host.startActivityForResult(intentPrepare, REQ_MESH_VPN);
        } else {
            MeshInternet.reconcile(this.host, true);
            refreshMesh();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMeshModal$105(View view) {
        this.host.requestPermissions(new String[]{"android.permission.NEARBY_WIFI_DEVICES", "android.permission.ACCESS_FINE_LOCATION"}, 7300);
    }

    private void setMeshUse(boolean z) {
        MeshInternet.setUse(this.host, z);
        MeshInternet.reconcile(this.host, true);
        refreshMesh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void findNearbyPhones() {
        this.peerDialogWanted = true;
        Intent intent = new Intent(this.host, (Class<?>) MeshInternetService.class);
        intent.setAction(MeshInternet.ACTION_DISCOVER_PEERS);
        this.host.startService(intent);
    }

    private Switch meshSwitch(LinearLayout linearLayout, String str, final CompoundButton.OnCheckedChangeListener onCheckedChangeListener) {
        Switch r0 = new Switch(this.host);
        r0.setText(str);
        r0.setTextColor(Ui.TEXT);
        r0.setTextSize(15.0f);
        r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda77
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ConnectionsPanel.this.lambda$meshSwitch$106(onCheckedChangeListener, compoundButton, z);
            }
        });
        linearLayout.addView(r0, Ui.wrap(0, 8, 0, 0, this.host));
        return r0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$meshSwitch$106(CompoundButton.OnCheckedChangeListener onCheckedChangeListener, CompoundButton compoundButton, boolean z) {
        if (this.syncingSwitches) {
            return;
        }
        onCheckedChangeListener.onCheckedChanged(compoundButton, z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:29:0x006b  */
    public void refreshMesh() {
        MeshHotspotGuard.syncMeshSwitches(this);
        String str = MeshInternet.state;
        String str2 = MeshInternet.gatewayName;
        StringBuilder sb = new StringBuilder();
        switch (str) {
            case "sharing":
                sb.append("Providing internet to the mesh");
                if (MeshInternet.clientCount > 0) {
                    sb.append(" — sharing with ").append(MeshInternet.clientCount).append(MeshInternet.clientCount == 1 ? " phone." : " phones.");
                    break;
                } else {
                    sb.append(" — no phone is using it right now.");
                    break;
                }
            case "sharing_no_internet":
                sb.append("Sharing is on, but this phone has no internet connection to share.");
                break;
            case "using":
                StringBuilder sbAppend = sb.append("Using mesh internet via ");
                if (str2 == null) {
                    str2 = "a nearby phone";
                }
                sbAppend.append(str2).append(".");
                break;
            case "searching":
                sb.append("Offline — looking for a nearby phone sharing its connection. First pairing needs a tap on each phone.");
                break;
            case "needs_consent":
                StringBuilder sbAppend2 = sb.append("A gateway (");
                if (str2 == null) {
                    str2 = "nearby phone";
                }
                sbAppend2.append(str2).append(") is nearby. VPN permission is needed to use it — tap the button below.");
                break;
            case "no_permission":
                sb.append("Nearby-device permission is missing, so mesh phones can't be found. Open the Walkie page once to grant it.");
                break;
            case "wifi_off":
                sb.append("Wi-Fi is off. Turn Wi-Fi on so phones can find each other on the mesh.");
                break;
            case "idle":
                sb.append("Online. Mesh internet only acts when this phone is offline.");
                break;
            default:
                sb.append("Mesh internet is starting.");
                break;
        }
        MeshHotspotGuard.appendUpstream(sb);
        this.meshRowStatus.setText(sb.toString());
        if (this.meshStatus == null) {
            return;
        }
        this.syncingSwitches = true;
        this.meshUseSwitch.setChecked(MeshInternet.useOn(this.host));
        this.syncingSwitches = false;
        boolean zNatOn = MeshInternet.natOn(this.host);
        boolean z = Prefs.get(this.host).getBoolean(Prefs.KEY_FILTER_ON, false);
        boolean z2 = Prefs.get(this.host).getBoolean(Prefs.KEY_FILTER_PARKED, false);
        sb.append("\nVPN slot: ");
        if (zNatOn) {
            sb.append("mesh internet, with ad blocking included.");
        } else if (z) {
            sb.append("ad filter.");
        } else if (z2) {
            sb.append("free — the filter was parked and is being restored.");
        } else {
            sb.append("free.");
        }
        this.meshStatus.setText(sb.toString());
        if (this.meshDiag != null) {
            this.meshDiag.setText(MeshInternet.diagText());
        }
        this.meshConsentBtn.setVisibility(MeshInternet.STATE_NEEDS_CONSENT.equals(str) ? 0 : 8);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showPeerDialog(String[] strArr) {
        if (strArr == null || strArr.length == 0) {
            Toast.makeText(this.host, "No nearby phones found yet — try again in a few seconds.", 1).show();
            return;
        }
        final String[] strArr2 = new String[strArr.length];
        final String[] strArr3 = new String[strArr.length];
        for (int i = 0; i < strArr.length; i++) {
            int iIndexOf = strArr[i].indexOf(124);
            if (iIndexOf >= 0) {
                strArr2[i] = strArr[i].substring(0, iIndexOf);
                strArr3[i] = strArr[i].substring(iIndexOf + 1);
            } else {
                strArr2[i] = strArr[i];
                strArr3[i] = strArr[i];
            }
        }
        Ui.dialogBuilder(this.host).setTitle("Connect to which phone?").setItems(strArr2, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda42
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                ConnectionsPanel.this.lambda$showPeerDialog$107(strArr3, strArr2, dialogInterface, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showPeerDialog$107(String[] strArr, String[] strArr2, DialogInterface dialogInterface, int i) {
        Intent intent = new Intent(this.host, (Class<?>) MeshInternetService.class);
        intent.setAction(MeshInternet.ACTION_CONNECT_PEER);
        intent.putExtra(MeshInternet.EXTRA_PEER_ADDR, strArr[i]);
        this.host.startService(intent);
        Toast.makeText(this.host, "Connecting to " + strArr2[i] + "…", 1).show();
    }

    private void buildBridgeModal(LinearLayout linearLayout) {
        this.bridgeDetail = Ui.body(this.host, "");
        linearLayout.addView(this.bridgeDetail, Ui.wrap(0, 8, 0, 0, this.host));
        LinearLayout linearLayoutRow = Ui.row(this.host);
        Button buttonSmallButton = Ui.smallButton(this.host, "Open Deep view");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda123
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildBridgeModal$108(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this.host, "Re-check");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda124
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ConnectionsPanel.this.lambda$buildBridgeModal$109(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        linearLayout.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this.host));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildBridgeModal$108(View view) {
        openDeepView();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildBridgeModal$109(View view) {
        pingBridge();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openDeepView() {
        this.host.startActivity(new Intent(this.host, (Class<?>) DeepViewActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pingBridge() {
        new Thread(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda137
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.lambda$pingBridge$111();
            }
        }, "conn-ping").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pingBridge$111() {
        final ShellBridgeClient.Response responsePing = ShellBridgeClient.ping(this.host);
        this.ui.post(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda43
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.lambda$pingBridge$110(responsePing);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pingBridge$110(ShellBridgeClient.Response response) {
        String str;
        String str2;
        this.bridgeOn = response.ok;
        TextView textView = this.bridgeRowStatus;
        if (response.ok) {
            str = "ON — bridge switches are real";
        } else {
            str = "OFF — status and panels only";
        }
        textView.setText(str);
        if (this.bridgeDetail != null) {
            TextView textView2 = this.bridgeDetail;
            if (response.ok) {
                str2 = "Deep view is ON — the bridge switches inside each item are real (bridge UID " + response.bridgeUid + ").";
            } else {
                str2 = "Deep view is OFF — live status and system panels only. Start Deep view and the bridge switches appear inside each item.";
            }
            textView2.setText(str2);
        }
        refreshAll();
    }

    private void bridgeToggle(final String str, final boolean z, final Switch r10, final BooleanSupplier booleanSupplier, final RadioCall radioCall, boolean z2, String str2) {
        if (!this.bridgeOn) {
            syncSwitch(r10, booleanSupplier.getAsBoolean());
        } else {
            confirmWrite(z2 && z, (z ? "Turn on " : "Turn off ") + str + "?", ((str2 == null || !z) ? "" : str2 + "\n\n") + "Control's bridge runs this one named switch — nothing else. The attempt is written to the audit log.", z ? "Turn on" : "Turn off", new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda99
                @Override // java.lang.Runnable
                public final void run() {
                    ConnectionsPanel.this.lambda$bridgeToggle$114(radioCall, z, str);
                }
            }, new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda100
                @Override // java.lang.Runnable
                public final void run() {
                    ConnectionsPanel.this.lambda$bridgeToggle$115(r10, booleanSupplier);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bridgeToggle$114(final RadioCall radioCall, final boolean z, final String str) {
        new Thread(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda104
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.lambda$bridgeToggle$113(radioCall, z, str);
            }
        }, "conn-radio").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bridgeToggle$113(RadioCall radioCall, final boolean z, final String str) {
        final ShellBridgeClient.Response responseRun = radioCall.run(this.host, BridgeControl.ORIGIN_UI, z);
        this.ui.post(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.this.lambda$bridgeToggle$112(responseRun, str, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bridgeToggle$112(ShellBridgeClient.Response response, String str, boolean z) {
        String str2;
        ThemedActivity themedActivity = this.host;
        if (response.ok) {
            str2 = str + (z ? " on." : " off.");
        } else {
            str2 = "Bridge refused / failed: " + response.error;
        }
        Toast.makeText(themedActivity, str2, 1).show();
        refreshAll();
        pingBridge();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bridgeToggle$115(Switch r1, BooleanSupplier booleanSupplier) {
        syncSwitch(r1, booleanSupplier.getAsBoolean());
    }

    private void confirmWrite(boolean z, String str, String str2, String str3, final Runnable runnable, final Runnable runnable2) {
        if (!z) {
            Ui.dialogBuilder(this.host).setTitle(str).setMessage(str2).setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda92
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    runnable2.run();
                }
            }).setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda93
                @Override // android.content.DialogInterface.OnCancelListener
                public final void onCancel(DialogInterface dialogInterface) {
                    runnable2.run();
                }
            }).setPositiveButton(str3, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda94
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    runnable.run();
                }
            }).show();
            return;
        }
        LinearLayout linearLayoutColumn = Ui.column(this.host);
        int iDp = Ui.dp(this.host, 18.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        linearLayoutColumn.addView(Ui.body(this.host, str2 + "\n\nStrong confirmation: press and hold the button below for 3 seconds."));
        final Button button = Ui.button(this.host, "Press and hold to confirm", false);
        linearLayoutColumn.addView(button, Ui.wrap(0, 14, 0, 0, this.host));
        final AlertDialog alertDialogCreate = Ui.dialogBuilder(this.host).setTitle(str).setView(linearLayoutColumn).setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda95
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                runnable2.run();
            }
        }).setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda96
            @Override // android.content.DialogInterface.OnCancelListener
            public final void onCancel(DialogInterface dialogInterface) {
                runnable2.run();
            }
        }).create();
        final Runnable runnable3 = new Runnable() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda97
            @Override // java.lang.Runnable
            public final void run() {
                ConnectionsPanel.lambda$confirmWrite$121(alertDialogCreate, runnable);
            }
        };
        button.setOnTouchListener(new View.OnTouchListener() { // from class: app.control.launcher.ConnectionsPanel$$ExternalSyntheticLambda98
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return ConnectionsPanel.this.lambda$confirmWrite$122(button, runnable3, view, motionEvent);
            }
        });
        alertDialogCreate.show();
    }

    static /* synthetic */ void lambda$confirmWrite$121(AlertDialog alertDialog, Runnable runnable) {
        alertDialog.dismiss();
        runnable.run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$confirmWrite$122(Button button, Runnable runnable, View view, MotionEvent motionEvent) {
        if (motionEvent.getAction() == 0) {
            button.setText("Keep holding…");
            this.ui.postDelayed(runnable, 3000L);
            return true;
        }
        if (motionEvent.getAction() == 1 || motionEvent.getAction() == 3) {
            this.ui.removeCallbacks(runnable);
            button.setText("Press and hold to confirm");
            return true;
        }
        return false;
    }

    public void refreshAll() {
        String str;
        refreshWifi();
        refreshHotspot();
        refreshCalls();
        refreshUnified();
        if (this.textingRowStatus != null) {
            this.textingRowStatus.setText(ByoSms.statusLine(this.host));
        }
        if (this.mmscRowStatus != null) {
            String strMyNumber = CallManager.myNumber(this.host);
            TextView textView = this.mmscRowStatus;
            if (strMyNumber.isEmpty()) {
                str = "claim your 5-digit Control number first (Connections \u2192 Calls)";
            } else {
                str = "sip:" + strMyNumber + "@relay.eyeknow.app";
            }
            textView.setText(str);
        }
        refreshBluetooth();
        refreshCellular();
        refreshAirplane();
        refreshNfc();
        refreshLocation();
        refreshFilter();
        refreshMesh();
    }

    public void onResumePanel() {
        refreshAll();
        pingBridge();
        if (!this.receiversOn) {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.net.wifi.WIFI_STATE_CHANGED");
            intentFilter.addAction("android.net.wifi.STATE_CHANGE");
            intentFilter.addAction("android.net.wifi.SCAN_RESULTS");
            intentFilter.addAction("android.bluetooth.adapter.action.STATE_CHANGED");
            intentFilter.addAction("android.bluetooth.device.action.FOUND");
            intentFilter.addAction("android.bluetooth.adapter.action.DISCOVERY_FINISHED");
            intentFilter.addAction("android.intent.action.AIRPLANE_MODE");
            intentFilter.addAction("android.nfc.action.ADAPTER_STATE_CHANGED");
            intentFilter.addAction("android.location.PROVIDERS_CHANGED");
            intentFilter.addAction(MeshInternet.ACTION_MESH_STATE_CHANGED);
            intentFilter.addAction(MeshInternet.ACTION_PEERS);
            if (Build.VERSION.SDK_INT >= 33) {
                this.host.registerReceiver(this.receiver, intentFilter, 4);
            } else {
                this.host.registerReceiver(this.receiver, intentFilter);
            }
            ConnectivityManager connectivityManager = (ConnectivityManager) this.host.getSystemService("connectivity");
            this.netCallback = new AnonymousClass3();
            try {
                connectivityManager.registerNetworkCallback(new NetworkRequest.Builder().build(), this.netCallback);
            } catch (Exception e) {
            }
            this.receiversOn = true;
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.ConnectionsPanel$3, reason: invalid class name */
    class AnonymousClass3 extends ConnectivityManager.NetworkCallback {
        AnonymousClass3() {
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onCapabilitiesChanged(Network network, NetworkCapabilities networkCapabilities) {
            ConnectionsPanel.this.ui.post(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$3$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass3.this.lambda$onCapabilitiesChanged$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onCapabilitiesChanged$0() {
            ConnectionsPanel.this.refreshWifi();
            ConnectionsPanel.this.refreshCellular();
        }

        @Override // android.net.ConnectivityManager.NetworkCallback
        public void onLost(Network network) {
            ConnectionsPanel.this.ui.post(new Runnable() { // from class: app.control.launcher.ConnectionsPanel$3$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass3.this.lambda$onLost$1();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onLost$1() {
            ConnectionsPanel.this.refreshWifi();
            ConnectionsPanel.this.refreshCellular();
        }
    }

    public void onPausePanel() {
        if (this.receiversOn) {
            try {
                this.host.unregisterReceiver(this.receiver);
            } catch (Exception e) {
            }
            ConnectivityManager connectivityManager = (ConnectivityManager) this.host.getSystemService("connectivity");
            if (this.netCallback != null) {
                try {
                    connectivityManager.unregisterNetworkCallback(this.netCallback);
                } catch (Exception e2) {
                }
                this.netCallback = null;
            }
            this.receiversOn = false;
        }
    }

    private void openPanel(String str, String str2) {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                this.host.startActivity(new Intent(str));
                return;
            } catch (Exception e) {
            }
        }
        openSystem(str2);
    }

    private void openSystem(String str) {
        try {
            this.host.startActivity(new Intent(str));
        } catch (Exception e) {
            Toast.makeText(this.host, "Couldn't open that system screen.", 1).show();
        }
    }

    private void requestPerms(String[] strArr) {
        try {
            this.host.requestPermissions(strArr, 7300);
        } catch (Exception e) {
        }
    }

    public void onRequestPermissionsResultPanel(int i) {
        if (i == REQ_MIC) {
            int i2 = this.pendingRecordTarget;
            this.pendingRecordTarget = -1;
            if (i2 >= 0 && this.host.checkSelfPermission("android.permission.RECORD_AUDIO") == 0) {
                openRecorder(i2, this.pendingToneStatus);
            } else if (i2 >= 0) {
                Toast.makeText(this.host, "Microphone permission not granted — recording needs it. Grant it in Android Settings → Apps → Control → Permissions if you change your mind.", 1).show();
            }
            this.pendingToneStatus = null;
            return;
        }
        if (i != 7300) {
            return;
        }
        if (this.pendingRegisterAfterPerm) {
            this.pendingRegisterAfterPerm = false;
            if (TelecomCalls.hasPhoneNumbersPermission(this.host)) {
                Toast.makeText(this.host, TelecomCalls.registerWithOutcome(this.host), 1).show();
            } else {
                Toast.makeText(this.host, "READ_PHONE_NUMBERS not granted — the system phone app cannot register Control's calling account without it.", 1).show();
            }
        }
        refreshAll();
    }

    public void onActivityResultPanel(int i, int i2, Intent intent) {
        if (i == 7711) {
            refreshUnified();
            this.ui.postDelayed(new ConnectionsPanel$$ExternalSyntheticLambda27(this), 800L);
            return;
        }
        if (i == REQ_TONE_FILE) {
            if (i2 == -1 && intent != null && intent.getData() != null && CallTones.importCustomFile(this.host, intent.getData())) {
                CallTones.setRingbackId(this.host, "custom");
                CallTones.setRingtoneId(this.host, "custom");
                Toast.makeText(this.host, "Audio file saved as your ringback + ringtone.", 1).show();
                CallTones.preview(this.host, "custom");
            } else if (i2 == -1) {
                Toast.makeText(this.host, "Couldn't read that audio file.", 1).show();
            }
            refreshAll();
            return;
        }
        if (i == REQ_MESH_VPN) {
            if (i2 == -1) {
                MeshInternet.reconcile(this.host, true);
            } else {
                Toast.makeText(this.host, "Mesh internet needs VPN permission to run.", 1).show();
            }
            refreshMesh();
        }
    }
}
