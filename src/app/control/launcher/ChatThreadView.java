/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.json.JSONObject;

public class ChatThreadView extends LinearLayout {
    private final Activity act;
    private MsgAdapter adapter;
    private String channelId;
    private byte[] channelKey;
    private String channelKeyB64;
    private View composerAnchor;
    private ListView list;
    private Listener listener;
    private final List<Msg> messages;
    private boolean open;
    private boolean pageActive;
    private String peerPub;
    private final Handler poll;
    private boolean polling;
    private boolean pulling;
    private final Set<String> seenCmids;
    private final Set<String> seenKeys;
    private Button shareButton;
    private TextView status;
    private final Runnable tick;
    private String title;
    private TextView titleView;

    public interface Listener {
        void onCloseThread();

        void onOpenConversation(String str, String str2, String str3, String str4);
    }

    static final class Msg {
        String ciphertext;
        boolean coded;
        boolean failed;
        KeyInvite.Invite invite;
        boolean mine;
        long seq;
        long ts;
        boolean undecryptable;
        String wire;
        String wordNote;
        String senderPub = "";
        String senderName = "";
        String text = "";
        String cmid = "";
        int plainBytes = -1;

        Msg() {
        }
    }

    public ChatThreadView(Activity activity) {
        super(activity);
        this.channelId = "";
        this.title = "";
        this.peerPub = "";
        this.messages = new ArrayList();
        this.seenCmids = new HashSet();
        this.seenKeys = new HashSet();
        this.poll = new Handler(Looper.getMainLooper());
        this.tick = new Runnable() { // from class: app.control.launcher.ChatThreadView.1
            @Override // java.lang.Runnable
            public void run() {
                if (ChatThreadView.this.polling) {
                    ChatThreadView.this.pullNow();
                    ChatThreadView.this.poll.postDelayed(this, 3000L);
                }
            }
        };
        this.act = activity;
        setOrientation(1);
        int iDp = Ui.dp(this.act, 16.0f);
        setPadding(iDp, Ui.dp(this.act, 16.0f), iDp, Ui.dp(this.act, 12.0f));
        LinearLayout linearLayoutRow = Ui.row(this.act);
        Button buttonSmallButton = Ui.smallButton(this.act, "‹ Chats");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChatThreadView$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChatThreadView.this.lambda$new$0(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        this.titleView = Ui.text(this.act, "Chat", 22.0f, Ui.TEXT);
        linearLayoutRow.addView(this.titleView, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.shareButton = Ui.smallButton(this.act, "Share key");
        this.shareButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChatThreadView$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChatThreadView.this.lambda$new$1(view);
            }
        });
        linearLayoutRow.addView(this.shareButton);
        addView(linearLayoutRow);
        TextView textViewText = Ui.text(this.act, "Sealed with this conversation's channel key (AES-256-GCM). The relay stores ciphertext only — it can see who talks and when, never what's said. Anyone holding the channel key can read: it is not Signal-grade end-to-end encryption.", 12.0f, Ui.DIM);
        textViewText.setTypeface(Typeface.MONOSPACE);
        addView(textViewText, Ui.wrap(0, 4, 0, 0, this.act));
        this.status = Ui.text(this.act, "", 13.0f, Ui.ACCENT);
        addView(this.status);
        this.list = new ListView(this.act);
        this.list.setDivider(null);
        this.adapter = new MsgAdapter();
        this.list.setAdapter((ListAdapter) this.adapter);
        this.list.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: app.control.launcher.ChatThreadView$$ExternalSyntheticLambda3
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return ChatThreadView.this.lambda$new$2(adapterView, view, i, j);
            }
        });
        addView(this.list, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        LinearLayout linearLayout = new LinearLayout(this.act);
        linearLayout.setOrientation(0);
        final EditText editTextInput = Ui.input(this.act, "Message");
        linearLayout.addView(editTextInput, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button = Ui.button(this.act, "Send", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChatThreadView$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChatThreadView.this.lambda$new$3(editTextInput, view);
            }
        });
        linearLayout.addView(button);
        this.composerAnchor = linearLayout;
        addView(linearLayout, Ui.wrap(0, 8, 0, 0, this.act));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(View view) {
        if (this.listener != null) {
            this.listener.onCloseThread();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1(View view) {
        shareKeySound();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$new$2(AdapterView adapterView, View view, int i, long j) {
        showMessageMenu(view, this.messages.get(i));
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$3(EditText editText, View view) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        editText.setText("");
        sendText(strTrim);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public boolean isOpen() {
        return this.open;
    }

    public void open(String str, String str2, String str3, String str4) {
        if (str == null) {
            str = "";
        }
        this.channelId = str;
        this.channelKeyB64 = str2;
        this.peerPub = str4 == null ? "" : str4;
        if (str3 == null) {
            str3 = "Chat";
        }
        this.title = str3;
        this.channelKey = RelayIds.decodeKey(str2);
        this.titleView.setText(this.title);
        this.shareButton.setVisibility((this.channelKey == null || !this.channelId.startsWith("chat:")) ? 8 : 0);
        this.status.setText("");
        this.messages.clear();
        this.seenCmids.clear();
        this.seenKeys.clear();
        Iterator<JSONObject> it = ChatStore.history(this.act, this.channelId, this.channelKey).iterator();
        while (it.hasNext()) {
            Msg msgMsgFromEntry = msgFromEntry(it.next());
            this.messages.add(msgMsgFromEntry);
            if (!msgMsgFromEntry.cmid.isEmpty()) {
                this.seenCmids.add(msgMsgFromEntry.cmid);
                this.seenKeys.add("cmid:" + msgMsgFromEntry.cmid);
            }
            if (msgMsgFromEntry.seq > 0) {
                this.seenKeys.add("seq:" + msgMsgFromEntry.seq);
            }
        }
        this.adapter.notifyDataSetChanged();
        if (!this.messages.isEmpty()) {
            this.list.setSelection(this.messages.size() - 1);
        }
        this.open = true;
        refreshVisibility();
        if (str4 != null && !str4.isEmpty()) {
            RelayClient.addMemberQuiet(this.act, this.channelId, str4);
        }
        RelayClient.ensureRegistered(this.act);
        updatePolling();
        if (this.polling) {
            pullNow();
        }
    }

    public void close() {
        this.open = false;
        refreshVisibility();
        updatePolling();
    }

    public void setPageActive(boolean z) {
        this.pageActive = z;
        refreshVisibility();
        updatePolling();
        if (this.polling) {
            pullNow();
        }
    }

    public void destroy() {
        this.open = false;
        refreshVisibility();
        this.polling = false;
        this.poll.removeCallbacks(this.tick);
    }

    private void refreshVisibility() {
        String str = (this.open && this.pageActive) ? this.channelId : "";
        MessageNotifier.setOpenChatChannel(str);
        SubscriptionService.setForegroundChatChannel(str);
    }

    private void updatePolling() {
        boolean z = this.open && this.pageActive;
        if (z == this.polling) {
            return;
        }
        this.polling = z;
        this.poll.removeCallbacks(this.tick);
        if (this.polling) {
            this.poll.postDelayed(this.tick, 3000L);
        }
    }

    boolean ownsGestureWithin(View view, float f, float f2) {
        return inside(view, this.list, f, f2) || inside(view, this.composerAnchor, f, f2);
    }

    private boolean inside(View view, View view2, float f, float f2) {
        if (view2 == null) {
            return false;
        }
        int[] iArr = new int[2];
        int[] iArr2 = new int[2];
        view.getLocationOnScreen(iArr);
        view2.getLocationOnScreen(iArr2);
        float f3 = iArr2[0] - iArr[0];
        float f4 = iArr2[1] - iArr[1];
        if (f < f3 || f >= f3 + view2.getWidth() || f2 < f4 || f2 >= f4 + view2.getHeight()) {
            return false;
        }
        return true;
    }

    private Msg msgFromEntry(JSONObject jSONObject) {
        Msg msg = new Msg();
        msg.cmid = jSONObject.optString("cmid", "");
        msg.seq = jSONObject.optLong("seq", 0L);
        msg.ts = jSONObject.optLong("ts", 0L);
        msg.senderPub = jSONObject.optString("sender", "");
        msg.mine = jSONObject.optBoolean("mine", false);
        msg.senderName = msg.mine ? "You" : ContactCard.senderName(this.act, msg.senderPub);
        msg.text = jSONObject.optString("text", "");
        msg.wire = jSONObject.has("wire") ? jSONObject.optString("wire", null) : null;
        msg.plainBytes = jSONObject.optInt("plainBytes", -1);
        msg.coded = jSONObject.optBoolean("coded", false);
        msg.wordNote = jSONObject.has("wordNote") ? jSONObject.optString("wordNote", null) : null;
        msg.ciphertext = jSONObject.optString("ciphertext", "");
        msg.undecryptable = jSONObject.optBoolean("undecryptable", false);
        msg.failed = jSONObject.optBoolean(SentReplies.FAILED, false);
        msg.invite = KeyInvite.fromJsonText(jSONObject.optString("invite", ""));
        if (msg.undecryptable) {
            msg.text = ChatStore.SEALED_TEXT;
        }
        return msg;
    }

    private JSONObject entryFromMsg(Msg msg) {
        return ChatStore.entry(msg.cmid, msg.seq, msg.senderPub, msg.mine, msg.ts, msg.text, msg.wire, msg.plainBytes, msg.coded, msg.wordNote, msg.undecryptable ? msg.ciphertext : null, msg.undecryptable, msg.failed, msg.invite == null ? null : msg.invite.toJson().toString());
    }

    private static long parseRelayTs(String str) {
        if (str == null || str.isEmpty()) {
            return System.currentTimeMillis();
        }
        try {
            return Instant.parse(str).toEpochMilli();
        } catch (Exception e) {
            return System.currentTimeMillis();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pullNow() {
        if (this.pulling || this.channelId.isEmpty()) {
            return;
        }
        this.pulling = true;
        RelayClient.pull(this.act, this.channelId, RelayClient.cursor(this.act, this.channelId), 200, new RelayClient.Cb<RelayCore.PullResult>() { // from class: app.control.launcher.ChatThreadView.2
            @Override // app.control.launcher.RelayClient.Cb
            public void ok(RelayCore.PullResult pullResult) {
                ChatThreadView.this.pulling = false;
                boolean zIngest = ChatThreadView.this.ingest(pullResult);
                RelayClient.setCursor(ChatThreadView.this.act, ChatThreadView.this.channelId, pullResult.nextAfter);
                if (zIngest) {
                    ChatThreadView.this.adapter.notifyDataSetChanged();
                    ChatThreadView.this.list.setSelection(ChatThreadView.this.messages.size() - 1);
                }
                if (!pullResult.messages.isEmpty()) {
                    ChatThreadView.this.status.setText("");
                }
            }

            @Override // app.control.launcher.RelayClient.Cb
            public void err(String str, String str2) {
                ChatThreadView.this.pulling = false;
                if ("not_a_member".equals(str)) {
                    ChatThreadView.this.status.setText("You're not a member of this channel yet — ask a member to send you a chat invite (it adds you automatically), or share your profile key: " + Profile.relayShortFingerprint(ChatThreadView.this.act));
                } else if ("channel_not_found".equals(str)) {
                    ChatThreadView.this.status.setText("This channel doesn't exist on the relay yet — it is created by the first member-add or message.");
                } else if ("unregistered_device".equals(str)) {
                    RelayClient.register(ChatThreadView.this.act, new RelayClient.Cb<Boolean>() { // from class: app.control.launcher.ChatThreadView.2.1
                        @Override // app.control.launcher.RelayClient.Cb
                        public void ok(Boolean bool) {
                        }

                        @Override // app.control.launcher.RelayClient.Cb
                        public void err(String str3, String str4) {
                        }
                    });
                    ChatThreadView.this.status.setText("Registering this profile key with the relay…");
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:11:0x0052  */
    /* JADX WARN: Code duplicated, block: B:13:0x006d  */
    /* JADX WARN: Code duplicated, block: B:9:0x004c  */
    public boolean ingest(RelayCore.PullResult pullResult) {
        String strMyPub = RelayClient.myPub(this.act);
        Msg msg = null;
        ChatIngest.Decoded decoded = null;
        boolean z2 = false;
        for (RelayCore.Msg msg2 : pullResult.messages) {
            // M2: jadx dropped seen-flag assignments; seen = cmid or seq known
            boolean z = (!msg2.clientMsgId.isEmpty() && this.seenKeys.contains("cmid:" + msg2.clientMsgId))
                    || (msg2.seq > 0 && this.seenKeys.contains("seq:" + msg2.seq));
            if (!z) {
                Msg msg3 = new Msg();
                msg3.senderPub = msg2.sender;
                msg3.mine = strMyPub.equals(msg2.sender);
                msg3.cmid = msg2.clientMsgId;
                msg3.seq = msg2.seq;
                msg3.ts = parseRelayTs(msg2.createdAt);
                msg3.senderName = msg3.mine ? "You" : ContactCard.senderName(this.act, msg2.sender);
                ChatIngest.Decoded decodedDecode = ChatIngest.decode(this.channelKey, msg2.ciphertext);
                if (decodedDecode.card != null) {
                    if (!msg3.mine) {
                        ContactCard.applyDetails(this.act, msg2.sender, CardDetails.fromJson(decodedDecode.card));
                    }
                    if (!msg3.cmid.isEmpty()) {
                        this.seenCmids.add(msg3.cmid);
                        this.seenKeys.add("cmid:" + msg3.cmid);
                    }
                    if (msg3.seq > 0) {
                        this.seenKeys.add("seq:" + msg3.seq);
                    }
                } else if (decodedDecode.presence != null) {
                    if (!msg3.mine) {
                        PresenceStore.put(this.act, msg2.sender, decodedDecode.presence);
                    }
                    if (!msg3.cmid.isEmpty()) {
                        this.seenCmids.add(msg3.cmid);
                        this.seenKeys.add("cmid:" + msg3.cmid);
                    }
                    if (msg3.seq > 0) {
                        this.seenKeys.add("seq:" + msg3.seq);
                    }
                } else {
                    msg3.text = decodedDecode.text;
                    msg3.wordNote = decodedDecode.wordNote;
                    msg3.wire = decodedDecode.wire;
                    msg3.coded = decodedDecode.coded;
                    msg3.plainBytes = decodedDecode.plainBytes;
                    msg3.invite = decodedDecode.invite;
                    msg3.undecryptable = decodedDecode.undecryptable;
                    msg3.ciphertext = decodedDecode.ciphertext;
                    if (decodedDecode.dictResult != null) {
                        DictStore.noteReceived(this.channelId, decodedDecode.dictResult);
                    }
                    if (ChatStore.append(this.act, this.channelId, entryFromMsg(msg3)) && !msg3.mine) {
                        msg = msg3;
                        decoded = decodedDecode;
                    }
                    if (!msg3.cmid.isEmpty()) {
                        this.seenCmids.add(msg3.cmid);
                        this.seenKeys.add("cmid:" + msg3.cmid);
                    }
                    if (msg3.seq > 0) {
                        this.seenKeys.add("seq:" + msg3.seq);
                    }
                    this.messages.add(msg3);
                    z2 = true;
                }
            }
        }
        if (msg != null) {
            MessageNotifier.notifyChat(this.act, this.channelId, this.title, this.channelKeyB64, this.peerPub, msg.senderName, ChatIngest.preview(decoded), ChatStore.dedupKey(msg.cmid, msg.seq), false, false);
        }
        return z2;
    }

    private void showMessageMenu(View view, final Msg msg) {
        PopupMenu popupMenu = new PopupMenu(this.act, view);
        popupMenu.getMenu().add("View encoded message");
        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { // from class: app.control.launcher.ChatThreadView$$ExternalSyntheticLambda0
            @Override // android.widget.PopupMenu.OnMenuItemClickListener
            public final boolean onMenuItemClick(MenuItem menuItem) {
                return ChatThreadView.this.lambda$showMessageMenu$4(msg, menuItem);
            }
        });
        popupMenu.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showMessageMenu$4(Msg msg, MenuItem menuItem) {
        EncodedMessageDialog.show(this.act, msg.wire, msg.plainBytes, msg.coded, msg.wordNote, msg.text, null);
        return true;
    }

    private void sendText(String str) {
        String strB64Std;
        final String string = UUID.randomUUID().toString();
        final Msg msg = new Msg();
        msg.mine = true;
        msg.senderPub = RelayClient.myPub(this.act);
        msg.senderName = "You";
        msg.text = str;
        msg.cmid = string;
        msg.ts = System.currentTimeMillis();
        ChatEnvelope.Built builtBuild = ChatEnvelope.build(str, this.channelId);
        msg.wire = builtBuild.wire;
        msg.coded = builtBuild.coded;
        msg.plainBytes = str.getBytes(StandardCharsets.UTF_8).length;
        this.messages.add(msg);
        this.seenCmids.add(string);
        this.seenKeys.add(ChatStore.dedupKey(string, 0L));
        ChatStore.append(this.act, this.channelId, entryFromMsg(msg));
        this.adapter.notifyDataSetChanged();
        this.list.setSelection(this.messages.size() - 1);
        byte[] bytes = builtBuild.envelope.getBytes(StandardCharsets.UTF_8);
        if (this.channelKey != null) {
            strB64Std = RelayCrypto.seal(this.channelKey, bytes);
        } else {
            strB64Std = RelayKeys.b64Std(bytes);
        }
        RelayClient.post(this.act, this.channelId, string, strB64Std, new RelayClient.Cb<RelayCore.PostResult>() { // from class: app.control.launcher.ChatThreadView.3
            @Override // app.control.launcher.RelayClient.Cb
            public void ok(RelayCore.PostResult postResult) {
                msg.seq = postResult.seq;
                msg.failed = false;
                if (postResult.seq > 0) {
                    ChatThreadView.this.seenKeys.add("seq:" + postResult.seq);
                }
                ChatStore.markSent(ChatThreadView.this.act, ChatThreadView.this.channelId, string, postResult.seq);
                ChatThreadView.this.adapter.notifyDataSetChanged();
            }

            @Override // app.control.launcher.RelayClient.Cb
            public void err(String str2, String str3) {
                msg.failed = true;
                ChatStore.markFailed(ChatThreadView.this.act, ChatThreadView.this.channelId, string);
                ChatThreadView.this.adapter.notifyDataSetChanged();
                Toast.makeText(ChatThreadView.this.act, "Not sent (" + str2 + "): " + str3, 1).show();
            }
        });
    }

    private void shareKeySound() {
        if (this.channelKeyB64 == null || this.channelKeyB64.isEmpty()) {
            Toast.makeText(this.act, "This conversation has no key to share.", 1).show();
        } else {
            Ui.dialogBuilder(this.act).setTitle("Share this chat").setItems(new String[]{"Invite a contact by chat", "Play key sound"}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ChatThreadView$$ExternalSyntheticLambda5
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ChatThreadView.this.lambda$shareKeySound$5(dialogInterface, i);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shareKeySound$5(DialogInterface dialogInterface, int i) {
        if (i == 0) {
            ChatInviteUi.pickAndSend(this.act, KeyInvite.chat(this.title, this.channelKeyB64));
        } else {
            this.act.startActivity(AudioKeyPlayActivity.chatKeyIntent(this.act, this.title, this.channelKeyB64));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void joinInvite(KeyInvite.Invite invite) {
        if (invite == null) {
            return;
        }
        if (KeyInvite.KIND_WALKIE.equals(invite.kind)) {
            ChannelInvite.JoinResult joinResultJoin = ChannelInvite.join(this.act, KeyInvite.walkieInviteJson(invite));
            Toast.makeText(this.act, joinResultJoin == null ? "That invite couldn't be read." : joinResultJoin.message, 1).show();
            return;
        }
        Profile.addChatChannel(this.act, invite.name, invite.keyB64);
        Toast.makeText(this.act, "Chat joined — " + invite.displayTitle(), 1).show();
        if (this.listener != null) {
            this.listener.onOpenConversation(invite.channelId, invite.keyB64, invite.name, "");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    class MsgAdapter extends BaseAdapter {
        private MsgAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return ChatThreadView.this.messages.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return ChatThreadView.this.messages.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            final Msg msg = (Msg) ChatThreadView.this.messages.get(i);
            LinearLayout linearLayout = new LinearLayout(ChatThreadView.this.act);
            linearLayout.setOrientation(1);
            linearLayout.setPadding(Ui.dp(ChatThreadView.this.act, 10.0f), Ui.dp(ChatThreadView.this.act, 7.0f), Ui.dp(ChatThreadView.this.act, 10.0f), Ui.dp(ChatThreadView.this.act, 7.0f));
            linearLayout.setBackground(Ui.roundedStroke(ChatThreadView.this.act, msg.mine ? Ui.SURFACE2 : Ui.PANEL, 12.0f, Ui.LINE));
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
            layoutParams.setMargins(0, Ui.dp(ChatThreadView.this.act, 3.0f), 0, Ui.dp(ChatThreadView.this.act, 3.0f));
            linearLayout.setLayoutParams(layoutParams);
            TextView textViewText = Ui.text(ChatThreadView.this.act, msg.senderName, 12.0f, msg.mine ? Ui.ACCENT : Ui.DIM);
            textViewText.setTypeface(Typeface.MONOSPACE);
            linearLayout.addView(textViewText);
            linearLayout.addView(Ui.text(ChatThreadView.this.act, msg.text, 16.0f, msg.undecryptable ? Ui.SIGNAL : Ui.TEXT));
            if (msg.invite != null) {
                Button button = Ui.button(ChatThreadView.this.act, msg.mine ? "Invite sent" : "Join", !msg.mine);
                button.setEnabled(true ^ msg.mine);
                button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChatThreadView$MsgAdapter$$ExternalSyntheticLambda0
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view2) {
                        MsgAdapter.this.lambda$getView$0(msg, view2);
                    }
                });
                linearLayout.addView(button, Ui.wrap(0, 6, 0, 0, ChatThreadView.this.act));
            }
            if (msg.failed) {
                linearLayout.addView(Ui.text(ChatThreadView.this.act, "Not sent — kept in history.", 11.0f, Ui.SIGNAL));
            }
            if (msg.wordNote != null && !msg.wordNote.isEmpty()) {
                linearLayout.addView(Ui.text(ChatThreadView.this.act, msg.wordNote, 11.0f, Ui.SIGNAL));
            }
            return linearLayout;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$getView$0(Msg msg, View view) {
            ChatThreadView.this.joinInvite(msg.invite);
        }
    }
}
