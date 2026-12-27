/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONObject;

public class ChannelsActivity extends ThemedActivity {
    static final String PREF_LAST_CHANNEL = "last_channel_number";
    private SlotAdapter adapter;
    private final Handler refreshHandler = new Handler(Looper.getMainLooper());
    private final Runnable refreshTick = new Runnable() { // from class: app.control.launcher.ChannelsActivity.1
        @Override // java.lang.Runnable
        public void run() {
            if (ChannelsActivity.this.adapter != null) {
                ChannelsActivity.this.adapter.notifyDataSetChanged();
            }
            ChannelsActivity.this.refreshHandler.postDelayed(this, 30000L);
        }
    };

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 16.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 16.0f), iDp, Ui.dp(this, 12.0f));
        setContentView(linearLayoutColumn);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Channels"));
        linearLayoutColumn.addView(Ui.body(this, "Tap a channel to tune. Long-press to label it or make it private. Channels marked ● listening keep arriving over the internet relay even when you're tuned elsewhere. Counts show everyone on the relay for that channel, not just contacts."));
        Button button = Ui.button(this, "Listen for a channel invite", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ChannelsActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChannelsActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 10, 0, 0, this));
        ListView listView = new ListView(this);
        listView.setDivider(null);
        this.adapter = new SlotAdapter();
        listView.setAdapter((ListAdapter) this.adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.ChannelsActivity$$ExternalSyntheticLambda1
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                ChannelsActivity.this.lambda$onCreate$1(adapterView, view, i, j);
            }
        });
        listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: app.control.launcher.ChannelsActivity$$ExternalSyntheticLambda2
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return ChannelsActivity.this.lambda$onCreate$2(adapterView, view, i, j);
            }
        });
        linearLayoutColumn.addView(listView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        startActivityForResult(AudioKeyListenActivity.channelIntent(this), ThemesPanel.REQ_PICK_PHOTO);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(AdapterView adapterView, View view, int i, long j) {
        int iSlotAt = ChannelListGroups.slotAt(this.adapter.rows(), i);
        if (iSlotAt < 1) {
            return;
        }
        Prefs.get(this).edit().putInt(PREF_LAST_CHANNEL, iSlotAt).apply();
        Toast.makeText(this, "Tuned to " + Profile.slotDisplayName(Profile.slot(this, iSlotAt)), 0).show();
        finish();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$onCreate$2(AdapterView adapterView, View view, int i, long j) {
        int iSlotAt = ChannelListGroups.slotAt(this.adapter.rows(), i);
        if (iSlotAt < 1) {
            return true;
        }
        Intent intent = new Intent(this, (Class<?>) ChannelEditActivity.class);
        intent.putExtra(SubscriptionService.EXTRA_NUMBER, iSlotAt);
        startActivity(intent);
        return true;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.adapter != null) {
            this.adapter.notifyDataSetChanged();
        }
        this.refreshHandler.removeCallbacks(this.refreshTick);
        this.refreshHandler.postDelayed(this.refreshTick, 30000L);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        this.refreshHandler.removeCallbacks(this.refreshTick);
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        String stringExtra;
        super.onActivityResult(i, i2, intent);
        if (i != 7401 || i2 != -1 || intent == null || (stringExtra = intent.getStringExtra(AudioKeyListenActivity.RESULT_TEXT)) == null) {
            return;
        }
        ChannelInvite.JoinResult joinResultJoin = ChannelInvite.join(this, stringExtra);
        if (joinResultJoin != null) {
            Toast.makeText(this, joinResultJoin.message, 1).show();
            if (joinResultJoin.joined) {
                finish();
            }
            if (this.adapter != null) {
                this.adapter.notifyDataSetChanged();
                return;
            }
            return;
        }
        Toast.makeText(this, "That sound wasn't a channel invite.", 1).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    class SlotAdapter extends BaseAdapter {
        private long countsAt;
        private int[][] countsCache;
        private List<Integer> rows;

        private SlotAdapter() {
        }

        private int[][] counts() {
            long jCurrentTimeMillis = System.currentTimeMillis();
            if (this.countsCache == null || jCurrentTimeMillis - this.countsAt > 15000) {
                int i = Prefs.get(ChannelsActivity.this).getInt(ChannelsActivity.PREF_LAST_CHANNEL, 1);
                this.countsCache = RelayPresence.channelCounts(ChannelsActivity.this, PresenceStore.live(ChannelsActivity.this), i, !MessageNotifier.isWalkieChannelVisible(i));
                this.countsAt = jCurrentTimeMillis;
                if (RelayPresence.cacheStale()) {
                    RelayPresence.refreshAsync(ChannelsActivity.this, new Runnable() { // from class: app.control.launcher.ChannelsActivity$SlotAdapter$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            SlotAdapter.this.lambda$counts$0();
                        }
                    });
                }
            }
            return this.countsCache;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$counts$0() {
            if (ChannelsActivity.this.adapter != null) {
                ChannelsActivity.this.adapter.notifyDataSetChanged();
            }
        }

        List<Integer> rows() {
            boolean[] zArr = new boolean[51];
            for (int i = 1; i <= 50; i++) {
                zArr[i] = Profile.isPrivate(Profile.slot(ChannelsActivity.this, i));
            }
            this.rows = ChannelListGroups.rows(zArr, 50);
            return this.rows;
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return rows().size();
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return rows().get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.BaseAdapter, android.widget.ListAdapter
        public boolean isEnabled(int i) {
            return ChannelListGroups.slotAt(rows(), i) > 0;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            int iIntValue = rows().get(i).intValue();
            if (iIntValue < 0) {
                TextView textViewSectionLabel = Ui.sectionLabel(ChannelsActivity.this, iIntValue == -1 ? "Private channels" : "Public channels");
                textViewSectionLabel.setPadding(Ui.dp(ChannelsActivity.this, 4.0f), Ui.dp(ChannelsActivity.this, 14.0f), Ui.dp(ChannelsActivity.this, 4.0f), Ui.dp(ChannelsActivity.this, 6.0f));
                return textViewSectionLabel;
            }
            JSONObject jSONObjectSlot = Profile.slot(ChannelsActivity.this, iIntValue);
            boolean zIsPrivate = Profile.isPrivate(jSONObjectSlot);
            boolean z = Prefs.get(ChannelsActivity.this).getInt(ChannelsActivity.PREF_LAST_CHANNEL, 1) == iIntValue;
            LinearLayout linearLayoutRow = Ui.row(ChannelsActivity.this);
            linearLayoutRow.setBackgroundColor(z ? Ui.SURFACE2 : Ui.SURFACE);
            linearLayoutRow.setPadding(Ui.dp(ChannelsActivity.this, 12.0f), Ui.dp(ChannelsActivity.this, 10.0f), Ui.dp(ChannelsActivity.this, 12.0f), Ui.dp(ChannelsActivity.this, 10.0f));
            linearLayoutRow.addView(Ui.text(ChannelsActivity.this, String.valueOf(iIntValue), 22.0f, zIsPrivate ? Ui.ACCENT : Ui.TEXT));
            LinearLayout linearLayoutColumn = Ui.column(ChannelsActivity.this);
            linearLayoutColumn.setPadding(Ui.dp(ChannelsActivity.this, 12.0f), 0, 0, 0);
            String strOptString = jSONObjectSlot.optString(AnnotatedPrivateKey.LABEL, "");
            ChannelsActivity channelsActivity = ChannelsActivity.this;
            if (strOptString.isEmpty()) {
                strOptString = zIsPrivate ? "Private" : "Open";
            }
            TextView textViewText = Ui.text(channelsActivity, strOptString, 15.0f, Ui.TEXT);
            textViewText.setSingleLine(true);
            linearLayoutColumn.addView(textViewText);
            boolean zIsSubscribed = ChannelSubscriptions.isSubscribed(ChannelsActivity.this, iIntValue);
            int iUnplayedCount = ChannelSubscriptions.unplayedCount(ChannelsActivity.this, jSONObjectSlot);
            StringBuilder sb = new StringBuilder();
            if (z) {
                sb.append("tuned");
            }
            if (zIsSubscribed) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append("● listening");
            }
            if (iUnplayedCount > 0) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append(iUnplayedCount).append(" new");
            }
            String strCountText = Presence.countText(counts()[iIntValue][0], counts()[iIntValue][1]);
            if (!strCountText.isEmpty()) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append(strCountText);
            }
            TextView textViewText2 = Ui.text(ChannelsActivity.this, sb.toString(), 12.0f, iUnplayedCount > 0 ? Ui.SIGNAL : Ui.ACCENT);
            textViewText2.setSingleLine(true);
            linearLayoutColumn.addView(textViewText2);
            linearLayoutRow.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
            return linearLayoutRow;
        }
    }
}
