/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.Toast;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.json.JSONObject;

public final class ChatInviteUi {
    private ChatInviteUi() {
    }

    public static void pickAndSend(final Activity activity, final KeyInvite.Invite invite) {
        boolean z;
        if (invite == null) {
            Toast.makeText(activity, "This channel has no key to invite with.", 1).show();
            return;
        }
        final ArrayList arrayList = new ArrayList();
        final ArrayList arrayList2 = new ArrayList();
        ArrayList arrayList3 = new ArrayList();
        List<JSONObject> listContactList = Profile.contactList(activity);
        for (int i = 0; i < listContactList.size(); i++) {
            JSONObject jSONObject = listContactList.get(i);
            String strOptString = jSONObject.optString("relayKey", "");
            String strOptString2 = jSONObject.optString("dmKey", "");
            String strOptString3 = jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed");
            if (KeyInvite.sendPlan(invite, strOptString, strOptString2) != null) {
                z = true;
            } else {
                z = false;
            }
            arrayList.add(jSONObject);
            arrayList2.add(Integer.valueOf(i));
            if (!z) {
                strOptString3 = strOptString3 + " · by sound";
            }
            arrayList3.add(strOptString3);
        }
        if (arrayList.isEmpty()) {
            openSound(activity, invite);
            return;
        }
        ListView listView = new ListView(activity);
        listView.setAdapter((ListAdapter) new ArrayAdapter(activity, android.R.layout.simple_list_item_1, arrayList3));
        final AlertDialog alertDialogCreate = Ui.dialogBuilder(activity).setTitle("Invite").setMessage("Invite to " + invite.displayTitle() + ". Contacts with a DM key get a sealed chat invite; the rest get the sound screen. Long-press a contact for their submenu.").setView(listView).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).create();
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.ChatInviteUi$$ExternalSyntheticLambda0
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i2, long j) {
                ChatInviteUi.lambda$pickAndSend$0(alertDialogCreate, arrayList, invite, activity, adapterView, view, i2, j);
            }
        });
        listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: app.control.launcher.ChatInviteUi$$ExternalSyntheticLambda1
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i2, long j) {
                return ChatInviteUi.lambda$pickAndSend$1(activity, arrayList2, adapterView, view, i2, j);
            }
        });
        alertDialogCreate.show();
    }

    static /* synthetic */ void lambda$pickAndSend$0(AlertDialog alertDialog, List list, KeyInvite.Invite invite, Activity activity, AdapterView adapterView, View view, int i, long j) {
        alertDialog.dismiss();
        JSONObject jSONObject = (JSONObject) list.get(i);
        if (AutoRoads.inviteRoad(KeyInvite.sendPlan(invite, jSONObject.optString("relayKey", ""), jSONObject.optString("dmKey", "")) != null) == AutoRoads.InviteRoad.CHAT) {
            send(activity, invite, jSONObject);
        } else {
            openSound(activity, invite);
        }
    }

    static /* synthetic */ boolean lambda$pickAndSend$1(Activity activity, List list, AdapterView adapterView, View view, int i, long j) {
        ContactSubmenu.show(activity, ContactSubmenu.forProfile(activity, ((Integer) list.get(i)).intValue()), null);
        return true;
    }

    private static void openSound(Activity activity, KeyInvite.Invite invite) {
        if (KeyInvite.KIND_WALKIE.equals(invite.kind)) {
            activity.startActivity(AudioKeyPlayActivity.channelIntent(activity, Profile.slot(activity, invite.number)));
        } else {
            activity.startActivity(AudioKeyPlayActivity.chatKeyIntent(activity, invite.name, invite.keyB64));
        }
    }

    private static void send(final Activity activity, final KeyInvite.Invite invite, JSONObject jSONObject) {
        String strOptString = jSONObject.optString("relayKey", "");
        String strOptString2 = jSONObject.optString("dmKey", "");
        final String strOptString3 = jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed");
        final KeyInvite.SendPlan sendPlan = KeyInvite.sendPlan(invite, strOptString, strOptString2);
        byte[] bArrDecodeKey = RelayIds.decodeKey(strOptString2);
        if (sendPlan == null || bArrDecodeKey == null) {
            Toast.makeText(activity, "Exchange contact cards with " + strOptString3 + " first — a chat invite needs their DM key.", 1).show();
            return;
        }
        RelayClient.ensureRegistered(activity);
        RelayClient.post(activity, sendPlan.dmChannelId, UUID.randomUUID().toString(), RelayCrypto.seal(bArrDecodeKey, ChatEnvelope.buildInvite(invite).envelope.getBytes(StandardCharsets.UTF_8)), new RelayClient.Cb<RelayCore.PostResult>() { // from class: app.control.launcher.ChatInviteUi.1
            @Override // app.control.launcher.RelayClient.Cb
            public void ok(RelayCore.PostResult postResult) {
                RelayClient.addMember(activity, sendPlan.targetChannelId, sendPlan.memberPubB64, new RelayClient.Cb<Boolean>() { // from class: app.control.launcher.ChatInviteUi.1.1
                    @Override // app.control.launcher.RelayClient.Cb
                    public void ok(Boolean bool) {
                        Toast.makeText(activity, "Invite sent to " + strOptString3 + " — relay membership added.", 1).show();
                        OwnLog.log(activity, "Key share", "Chat invite for " + invite.displayTitle() + " sent to " + strOptString3 + ", origin UI");
                    }

                    @Override // app.control.launcher.RelayClient.Cb
                    public void err(String str, String str2) {
                        Toast.makeText(activity, "Invite sent to " + strOptString3 + ", but relay membership couldn't be added (" + str + ") — a member needs to add them.", 1).show();
                    }
                });
            }

            @Override // app.control.launcher.RelayClient.Cb
            public void err(String str, String str2) {
                Toast.makeText(activity, "Invite not sent (" + str + "): " + str2, 1).show();
            }
        });
    }
}
