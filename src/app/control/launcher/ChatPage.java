/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public class ChatPage extends FrameLayout implements PagerLayout.PagerPage {
    private final Activity act;
    private ConvoAdapter adapter;
    private int autoHighlight;
    private BroadcastReceiver chatReceiver;
    private ListView convoList;
    private final List<Convo> convos;
    private Runnable convosChangedListener;
    private TextView identityView;
    private LinearLayout listRoot;
    private TextView nameView;
    private boolean pageVisible;
    private final Handler poll;
    private final Runnable pollTick;
    private boolean polling;
    private TextView statusView;
    private Runnable threadClosedListener;
    private ChatThreadView threadView;
    private boolean transparentBackground;

    static final class Convo {
        boolean hasNew;
        String channelId = "";
        String keyB64 = "";
        String title = "";
        String kind = "";
        String peerPub = "";
        String note = "";

        Convo() {
        }
    }

    public void setConvosChangedListener(Runnable runnable) {
        this.convosChangedListener = runnable;
    }

    public void setThreadClosedListener(Runnable runnable) {
        this.threadClosedListener = runnable;
    }

    private void notifyConvosChanged() {
        if (this.convosChangedListener != null) {
            this.convosChangedListener.run();
        }
    }

    public ChatPage(Activity activity) {
        super(activity);
        this.convos = new ArrayList();
        this.autoHighlight = -1;
        this.poll = new Handler(Looper.getMainLooper());
        this.pollTick = new Runnable() { // from class: app.control.launcher.ChatPage.1
            @Override // java.lang.Runnable
            public void run() {
                if (ChatPage.this.polling) {
                    ChatPage.this.refreshServer();
                    ChatPage.this.poll.postDelayed(this, NotifyPolicy.TALKING_REFRESH_MS);
                }
            }
        };
        this.act = activity;
        setBackgroundColor(Ui.BG);
        this.listRoot = Ui.column(this.act);
        int iDp = Ui.dp(this.act, 20.0f);
        this.listRoot.setPadding(iDp, Ui.dp(this.act, 20.0f), iDp, Ui.dp(this.act, 16.0f));
        LinearLayout linearLayoutRow = Ui.row(this.act);
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.addView(Ui.screenTitle(this.act, "Chat"));
        this.nameView = Ui.text(this.act, Profile.displayName(this.act), 17.0f, Ui.TEXT);
        linearLayoutColumn.addView(this.nameView);
        this.identityView = Ui.text(this.act, "You are your profile key · " + Profile.relayShortFingerprint(this.act), 13.0f, Ui.ACCENT);
        this.identityView.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(this.identityView);
        linearLayoutRow.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button buttonSmallButton = Ui.smallButton(this.act, "?");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChatPage$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChatPage.this.lambda$new$0(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.gravity = 48;
        linearLayoutRow.addView(buttonSmallButton, layoutParams);
        this.listRoot.addView(linearLayoutRow);
        LinearLayout linearLayout = new LinearLayout(this.act);
        linearLayout.setOrientation(0);
        Button button = Ui.button(this.act, "New chat", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChatPage$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChatPage.this.lambda$new$1(view);
            }
        });
        linearLayout.addView(button, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button2 = Ui.button(this.act, "Contacts", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChatPage$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChatPage.this.lambda$new$2(view);
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams2.setMargins(Ui.dp(this.act, 8.0f), 0, 0, 0);
        linearLayout.addView(button2, layoutParams2);
        Button button3 = Ui.button(this.act, "Listen", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChatPage$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChatPage.this.lambda$new$3(view);
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams3.setMargins(Ui.dp(this.act, 8.0f), 0, 0, 0);
        linearLayout.addView(button3, layoutParams3);
        this.listRoot.addView(linearLayout, Ui.wrap(0, 12, 0, 0, this.act));
        this.statusView = Ui.text(this.act, "", 13.0f, Ui.DIM);
        this.statusView.setTypeface(Typeface.MONOSPACE);
        this.listRoot.addView(this.statusView, Ui.wrap(0, 8, 0, 0, this.act));
        this.convoList = new ListView(this.act);
        this.convoList.setDivider(null);
        this.adapter = new ConvoAdapter();
        this.convoList.setAdapter((ListAdapter) this.adapter);
        this.convoList.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.ChatPage$$ExternalSyntheticLambda4
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                ChatPage.this.lambda$new$4(adapterView, view, i, j);
            }
        });
        this.convoList.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: app.control.launcher.ChatPage$$ExternalSyntheticLambda5
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return ChatPage.this.lambda$new$5(adapterView, view, i, j);
            }
        });
        this.listRoot.addView(this.convoList, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        addView(this.listRoot, new FrameLayout.LayoutParams(-1, -1));
        this.threadView = new ChatThreadView(this.act);
        this.threadView.setListener(new ChatThreadView.Listener() { // from class: app.control.launcher.ChatPage.2
            @Override // app.control.launcher.ChatThreadView.Listener
            public void onCloseThread() {
                ChatPage.this.closeThread();
            }

            @Override // app.control.launcher.ChatThreadView.Listener
            public void onOpenConversation(String str, String str2, String str3, String str4) {
                ChatPage.this.rebuildLocal();
                ChatPage.this.openConversation(str, str2, str3, str4);
            }
        });
        this.threadView.setVisibility(8);
        addView(this.threadView, new FrameLayout.LayoutParams(-1, -1));
        RelayClient.ensureRegistered(this.act);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(View view) {
        showHelpPopup();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1(View view) {
        newChatDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$2(View view) {
        this.act.startActivity(new Intent(this.act, (Class<?>) ContactsActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$3(View view) {
        this.act.startActivityForResult(AudioKeyListenActivity.anyIntent(this.act), MainActivity.REQ_CHAT_LISTEN);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$4(AdapterView adapterView, View view, int i, long j) {
        if (i < 0 || i >= this.convos.size()) {
            return;
        }
        Convo convo = this.convos.get(i);
        if (!showDmSubmenu(convo)) {
            lambda$showDmSubmenu$6(convo);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$new$5(AdapterView adapterView, View view, int i, long j) {
        if (i < 0 || i >= this.convos.size()) {
            return false;
        }
        return showDmSubmenu(this.convos.get(i));
    }

    public void setTransparentBackground(boolean z) {
        this.transparentBackground = z;
        setBackgroundColor(z ? 0 : Ui.BG);
        int iArgb = Color.argb(105, Color.red(Ui.BG), Color.green(Ui.BG), Color.blue(Ui.BG));
        if (this.listRoot != null) {
            this.listRoot.setBackgroundColor(z ? iArgb : 0);
        }
        if (this.threadView != null) {
            this.threadView.setBackgroundColor(z ? iArgb : 0);
        }
    }

    private void showHelpPopup() {
        Ui.dialogBuilder(this.act).setMessage("No account, no sign-in, no password — this key is the identity. Messages are sealed with each conversation's channel key; the relay stores ciphertext only and sees who talks and when, never what's said.").setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private void registerChatReceiver() {
        if (this.chatReceiver != null) {
            return;
        }
        this.chatReceiver = new BroadcastReceiver() { // from class: app.control.launcher.ChatPage.3
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                if (intent != null && SubscriptionService.ACTION_CHAT_MESSAGE.equals(intent.getAction())) {
                    ChatPage.this.rebuildLocal();
                }
            }
        };
        IntentFilter intentFilter = new IntentFilter(SubscriptionService.ACTION_CHAT_MESSAGE);
        if (Build.VERSION.SDK_INT >= 33) {
            this.act.registerReceiver(this.chatReceiver, intentFilter, 4);
        } else {
            this.act.registerReceiver(this.chatReceiver, intentFilter);
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageShown() {
        this.pageVisible = true;
        registerChatReceiver();
        SubscriptionService.reconcile(this.act);
        this.nameView.setText(Profile.displayName(this.act));
        this.identityView.setText("You are your profile key · " + Profile.relayShortFingerprint(this.act));
        rebuildLocal();
        if (this.threadView.isOpen()) {
            this.threadView.setPageActive(true);
        } else {
            refreshServer();
            startListPoll();
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageHidden() {
        this.pageVisible = false;
        stopListPoll();
        this.threadView.setPageActive(false);
        if (this.chatReceiver != null) {
            try {
                this.act.unregisterReceiver(this.chatReceiver);
            } catch (Exception e) {
            }
            this.chatReceiver = null;
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageDestroy() {
        this.pageVisible = false;
        stopListPoll();
        this.threadView.destroy();
        if (this.chatReceiver != null) {
            try {
                this.act.unregisterReceiver(this.chatReceiver);
            } catch (Exception e) {
            }
            this.chatReceiver = null;
        }
    }

    public boolean onBackPressed() {
        if (this.threadView.isOpen()) {
            closeThread();
            return true;
        }
        return false;
    }

    public boolean isThreadOpen() {
        return this.threadView.isOpen();
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public boolean ownsHorizontalGesture(float f, float f2) {
        if (this.threadView.isOpen()) {
            return this.threadView.ownsGestureWithin(this, f, f2);
        }
        return inside(this.convoList, f, f2);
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

    private void startListPoll() {
        if (this.polling || !this.pageVisible || this.threadView.isOpen()) {
            return;
        }
        this.polling = true;
        this.poll.removeCallbacks(this.pollTick);
        this.poll.postDelayed(this.pollTick, NotifyPolicy.TALKING_REFRESH_MS);
    }

    private void stopListPoll() {
        this.polling = false;
        this.poll.removeCallbacks(this.pollTick);
    }

    public List<Convo> ringConvos() {
        if (this.convos.isEmpty()) {
            rebuildLocal();
        }
        return new ArrayList(this.convos);
    }

    private boolean showDmSubmenu(final Convo convo) {
        SystemContacts.Contact contactForRelayKey;
        if (convo == null || !"dm".equals(convo.kind) || (contactForRelayKey = ContactSubmenu.forRelayKey(this.act, convo.peerPub, convo.title)) == null) {
            return false;
        }
        ContactSubmenu.show(this.act, contactForRelayKey, new Runnable() { // from class: app.control.launcher.ChatPage$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                ChatPage.this.lambda$showDmSubmenu$6(convo);
            }
        });
        return true;
    }

    public boolean openConvoById(String str) {
        if (str == null) {
            return false;
        }
        for (Convo convo : this.convos) {
            if (str.equals(convo.channelId)) {
                lambda$showDmSubmenu$6(convo);
                return true;
            }
        }
        return false;
    }

    private void applyPreview(Convo convo) {
        String strPreview = ChatStore.preview(ChatStore.lastEntry(this.act, convo.channelId));
        if (!strPreview.isEmpty()) {
            convo.note = strPreview;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rebuildLocal() {
        String strOptString;
        String strChatChannelId;
        String strDmChannelId;
        this.convos.clear();
        for (JSONObject jSONObject : Profile.contactList(this.act)) {
            String strOptString2 = jSONObject.optString("relayKey", "");
            String strOptString3 = jSONObject.optString("dmKey", "");
            if (!strOptString2.isEmpty() && !strOptString3.isEmpty() && (strDmChannelId = RelayIds.dmChannelId(strOptString3)) != null) {
                Convo convo = new Convo();
                convo.channelId = strDmChannelId;
                convo.keyB64 = strOptString3;
                convo.title = jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed");
                convo.kind = "dm";
                convo.peerPub = strOptString2;
                convo.note = "Direct message";
                applyPreview(convo);
                this.convos.add(convo);
            }
        }
        JSONArray jSONArrayChatChannels = Profile.chatChannels(this.act);
        for (int i = 0; i < jSONArrayChatChannels.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayChatChannels.optJSONObject(i);
            if (jSONObjectOptJSONObject != null && (strChatChannelId = RelayIds.chatChannelId((strOptString = jSONObjectOptJSONObject.optString("key", "")))) != null) {
                Convo convo2 = new Convo();
                convo2.channelId = strChatChannelId;
                convo2.keyB64 = strOptString;
                convo2.title = jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, "Chat");
                convo2.kind = KeyInvite.KIND_CHAT;
                convo2.note = "Chat channel";
                applyPreview(convo2);
                this.convos.add(convo2);
            }
        }
        this.adapter.notifyDataSetChanged();
        notifyConvosChanged();
        if (this.convos.isEmpty()) {
            this.statusView.setText("No conversations yet — exchange contact cards (Contacts) or start a chat.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshServer() {
        RelayClient.listChannels(this.act, new RelayClient.Cb<List<RelayCore.ChannelInfo>>() { // from class: app.control.launcher.ChatPage.4
            @Override // app.control.launcher.RelayClient.Cb
            public void ok(List<RelayCore.ChannelInfo> list) {
                ChatPage.this.mergeServer(list);
            }

            @Override // app.control.launcher.RelayClient.Cb
            public void err(String str, String str2) {
                if ("unregistered_device".equals(str)) {
                    RelayClient.register(ChatPage.this.act, new RelayClient.Cb<Boolean>() { // from class: app.control.launcher.ChatPage.4.1
                        @Override // app.control.launcher.RelayClient.Cb
                        public void ok(Boolean bool) {
                        }

                        @Override // app.control.launcher.RelayClient.Cb
                        public void err(String str3, String str4) {
                        }
                    });
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void mergeServer(List<RelayCore.ChannelInfo> list) {
        Convo next;
        HashSet hashSet = new HashSet();
        Iterator<Convo> it = this.convos.iterator();
        while (it.hasNext()) {
            hashSet.add(it.next().channelId);
        }
        String strDmChannelId = RelayIds.dmChannelId(Profile.cardDmKey(this.act));
        boolean z = false;
        for (RelayCore.ChannelInfo channelInfo : list) {
            Iterator<Convo> it2 = this.convos.iterator();
            do {
                if (!it2.hasNext()) {
                    next = null;
                    break;
                }
                next = it2.next();
            } while (!next.channelId.equals(channelInfo.id));
            if (next != null) {
                boolean z2 = channelInfo.lastSeq > RelayClient.cursor(this.act, channelInfo.id);
                if (z2 != next.hasNew) {
                    next.hasNew = z2;
                    z = true;
                }
            } else if (!channelInfo.id.startsWith("open:") && !channelInfo.id.startsWith("priv:")) {
                Convo convo = new Convo();
                convo.channelId = channelInfo.id;
                if (channelInfo.id.equals(strDmChannelId)) {
                    convo.keyB64 = Profile.cardDmKey(this.act);
                    convo.kind = "dm";
                    convo.title = "Direct message";
                    convo.note = "Someone messaged your contact card — open it to see who";
                } else {
                    convo.kind = "locked";
                    convo.title = channelInfo.id.startsWith("dm:") ? "Direct message" : "Chat channel";
                    convo.note = "You're a member, but this conversation's key isn't on this phone — ask for the key (chat) or a fresh contact card (DM)";
                }
                convo.hasNew = channelInfo.lastSeq > RelayClient.cursor(this.act, channelInfo.id);
                applyPreview(convo);
                this.convos.add(convo);
                z = true;
            }
        }
        if (z) {
            this.adapter.notifyDataSetChanged();
            notifyConvosChanged();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: openConvo, reason: merged with bridge method [inline-methods] */
    public void lambda$showDmSubmenu$6(Convo convo) {
        if ("locked".equals(convo.kind)) {
            Toast.makeText(this.act, convo.note, 1).show();
        } else {
            openConversation(convo.channelId, convo.keyB64, convo.title, convo.peerPub);
        }
    }

    public void openConversation(String str, String str2, String str3, String str4) {
        stopListPoll();
        this.listRoot.setVisibility(8);
        this.threadView.setVisibility(0);
        this.threadView.open(str, str2, str3, str4);
        this.threadView.setPageActive(this.pageVisible);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeThread() {
        this.threadView.close();
        this.threadView.setVisibility(8);
        this.listRoot.setVisibility(0);
        rebuildLocal();
        refreshServer();
        startListPoll();
        SubscriptionService.reconcile(this.act);
        if (this.threadClosedListener != null) {
            this.threadClosedListener.run();
        }
    }

    private void newChatDialog() {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setPadding(Ui.dp(this.act, 16.0f), Ui.dp(this.act, 8.0f), Ui.dp(this.act, 16.0f), 0);
        final EditText editTextInput = Ui.input(this.act, "Chat name, e.g. Crew");
        linearLayoutColumn.addView(editTextInput);
        final ArrayList arrayList = new ArrayList();
        final ArrayList arrayList2 = new ArrayList();
        List<JSONObject> listContactList = Profile.contactList(this.act);
        for (int i = 0; i < listContactList.size(); i++) {
            final int fi = i;
            JSONObject jSONObject = listContactList.get(i);
            String strOptString = jSONObject.optString("relayKey", "");
            CheckBox checkBox = new CheckBox(this.act);
            checkBox.setText(jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed") + (strOptString.isEmpty() ? " — no relay key yet" : ""));
            checkBox.setTextColor(Ui.TEXT);
            checkBox.setTextSize(15.0f);
            if (strOptString.isEmpty()) {
                checkBox.setAlpha(0.55f);
                checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ChatPage$$ExternalSyntheticLambda7
                    @Override // android.widget.CompoundButton.OnCheckedChangeListener
                    public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                        ChatPage.lambda$newChatDialog$7(compoundButton, z);
                    }
                });
            }
            ContactSubmenu.attachLongPress(checkBox, this.act, new ContactSubmenu.ContactSource() { // from class: app.control.launcher.ChatPage$$ExternalSyntheticLambda8
                @Override // app.control.launcher.ContactSubmenu.ContactSource
                public final SystemContacts.Contact get() {
                    return ChatPage.this.lambda$newChatDialog$8(fi);
                }
            }, null);
            arrayList.add(checkBox);
            arrayList2.add(jSONObject);
            linearLayoutColumn.addView(checkBox);
        }
        if (arrayList2.isEmpty()) {
            linearLayoutColumn.addView(Ui.body(this.act, "No contacts yet — a chat starts empty and its key can be shared from inside."));
        }
        Ui.dialogBuilder(this.act).setTitle("New chat channel").setView(linearLayoutColumn).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Create", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ChatPage$$ExternalSyntheticLambda9
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                ChatPage.this.lambda$newChatDialog$9(editTextInput, arrayList, arrayList2, dialogInterface, i2);
            }
        }).show();
    }

    static /* synthetic */ void lambda$newChatDialog$7(CompoundButton compoundButton, boolean z) {
        if (z) {
            compoundButton.setChecked(false);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ SystemContacts.Contact lambda$newChatDialog$8(int i) {
        return ContactSubmenu.forProfile(this.act, i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$newChatDialog$9(EditText editText, List list, List list2, DialogInterface dialogInterface, int i) {
        String str;
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            strTrim = "Chat";
        }
        String strNewChannelKey = Profile.newChannelKey();
        Profile.addChatChannel(this.act, strTrim, strNewChannelKey);
        String strChatChannelId = RelayIds.chatChannelId(strNewChannelKey);
        int i2 = 0;
        for (int i3 = 0; i3 < list.size(); i3++) {
            if (((CheckBox) list.get(i3)).isChecked()) {
                String strOptString = ((JSONObject) list2.get(i3)).optString("relayKey", "");
                if (!strOptString.isEmpty()) {
                    RelayClient.addMemberQuiet(this.act, strChatChannelId, strOptString);
                    i2++;
                }
            }
        }
        Activity activity = this.act;
        if (i2 > 0) {
            str = "Chat created — members added over the relay. Share the chat key from inside the chat so they can read it.";
        } else {
            str = "Chat created. Share its key from inside the chat.";
        }
        Toast.makeText(activity, str, 1).show();
        rebuildLocal();
        refreshServer();
        Convo convo = new Convo();
        convo.channelId = strChatChannelId;
        convo.keyB64 = strNewChannelKey;
        convo.title = strTrim;
        convo.kind = KeyInvite.KIND_CHAT;
        lambda$showDmSubmenu$6(convo);
    }

    public void handleHeardText(String str) {
        if (str == null) {
            return;
        }
        JSONObject jSONObject = ContactCard.parse(str);
        if (jSONObject != null) {
            Toast.makeText(this.act, ContactCard.apply(this.act, jSONObject), 1).show();
            rebuildLocal();
            return;
        }
        JSONObject chatKey = parseChatKey(str);
        if (chatKey != null) {
            Profile.addChatChannel(this.act, chatKey.optString(FinderChrome.SORT_NAME, "Chat"), chatKey.optString("key", ""));
            Toast.makeText(this.act, "Chat key saved — the chat is in the list. If pulls say you're not a member, ask a member to send a chat invite — it adds you automatically.", 1).show();
            rebuildLocal();
            return;
        }
        Toast.makeText(this.act, "That sound wasn't a contact card or a chat key.", 1).show();
    }

    public static JSONObject parseChatKey(String str) {
        if (str == null) {
            return null;
        }
        try {
            JSONObject jSONObject = new JSONObject(str);
            if ("control-chat".equals(jSONObject.optString("app")) && !jSONObject.optString("key", "").isEmpty()) {
                return jSONObject;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    static String shortId(String str) {
        if (str == null || str.isEmpty()) {
            return "";
        }
        try {
            return RelayKeys.fingerprint(RelayKeys.b64UrlDecode(str));
        } catch (Exception e) {
            return str.length() > 12 ? str.substring(0, 12) : str;
        }
    }

    public void advanceAuto() {
        if (this.convos.size() < 2 || this.threadView.isOpen() || this.convoList == null) {
            return;
        }
        this.autoHighlight = (this.autoHighlight + 1) % this.convos.size();
        if (this.adapter != null) {
            this.adapter.notifyDataSetChanged();
        }
        this.convoList.smoothScrollToPosition(this.autoHighlight);
    }

    private class ConvoAdapter extends BaseAdapter {
        private ConvoAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return ChatPage.this.convos.size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return ChatPage.this.convos.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            int i2;
            Convo convo = (Convo) ChatPage.this.convos.get(i);
            LinearLayout linearLayout = new LinearLayout(ChatPage.this.act);
            linearLayout.setOrientation(1);
            linearLayout.setPadding(Ui.dp(ChatPage.this.act, 12.0f), Ui.dp(ChatPage.this.act, 10.0f), Ui.dp(ChatPage.this.act, 12.0f), Ui.dp(ChatPage.this.act, 10.0f));
            boolean z = i == ChatPage.this.autoHighlight;
            Activity activity = ChatPage.this.act;
            if (z) {
                i2 = Ui.SURFACE2;
            } else {
                i2 = "locked".equals(convo.kind) ? Ui.PANEL : Ui.SURFACE;
            }
            linearLayout.setBackground(Ui.roundedStroke(activity, i2, 14.0f, z ? Ui.ACCENT : Ui.LINE));
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
            layoutParams.setMargins(0, Ui.dp(ChatPage.this.act, 4.0f), 0, Ui.dp(ChatPage.this.act, 4.0f));
            linearLayout.setLayoutParams(layoutParams);
            linearLayout.addView(Ui.text(ChatPage.this.act, convo.title + (convo.hasNew ? "  ●" : ""), 17.0f, convo.hasNew ? Ui.ACCENT : Ui.TEXT));
            TextView textViewText = Ui.text(ChatPage.this.act, convo.note, 13.0f, Ui.DIM);
            textViewText.setTypeface(Typeface.MONOSPACE);
            linearLayout.addView(textViewText);
            return linearLayout;
        }
    }
}
