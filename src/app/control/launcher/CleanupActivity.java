/* M1 provenance: exact-patch-java. Verbatim from patches/src/CleanupActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Restored messages Cleanup menu (3.151). The cleanup
 * engine (detectors, deletedKeys, settings switches) never
 * left; the menu did. This screen scans all messages
 * Control can see — SMS provider up to {@link #SMS_SCAN_CAP}
 * most recent (MessagesPage loads 200; the cap is stated in
 * the UI) plus notification-feed messages — shows live
 * category counts with preview, per-run toggles defaulting
 * from Settings switches, starred conversations exempt,
 * confirm before removing, STOP only when the subscription
 * category is explicitly on for this run (never a default
 * side effect), and Undo restoring this run's deletedKeys.
 * Removal is Control-side (deletedKeys + notification feed);
 * SMS provider rows are only deleted by the default SMS
 * app, which this does not claim.
 */
public class CleanupActivity extends Activity {

    static final int SMS_SCAN_CAP = 2000;

    private LinearLayout listBox;
    private TextView status;
    private List<CleanupScan.Item> items = new ArrayList<>();
    private int[] counts = new int[4];
    private final EnumSet<CleanupScan.Category> selected =
            EnumSet.noneOf(CleanupScan.Category.class);
    private Set<String> lastAddedKeys = new HashSet<>();
    private boolean destroyed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Messages cleanup");
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        status = new TextView(this);
        status.setText("Scanning messages…");
        root.addView(status);
        ScrollView scroll = new ScrollView(this);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listBox);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        Button run = new Button(this);
        run.setText("Run cleanup…");
        run.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmRun();
            }
        });
        root.addView(run);
        Button clearAll = new Button(this);
        clearAll.setText("Clear all messages…");
        clearAll.setTextColor(0xFFB00020);
        clearAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClearAll();
            }
        });
        root.addView(clearAll);
        setContentView(root);
        defaultSelection();
        scan();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        super.onDestroy();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("control_prefs",
                MODE_PRIVATE);
    }

    private void defaultSelection() {
        SharedPreferences prefs = prefs();
        if (prefs.getBoolean("messages_auto_delete_otp",
                false)) {
            selected.add(CleanupScan.Category.ONE_TIME_CODE);
        }
        if (prefs.getBoolean("messages_auto_delete_spam",
                false)) {
            selected.add(CleanupScan.Category.SPAM);
        }
        // Subscriptions (STOP sends) deliberately NOT
        // defaulted on here even if the Settings switch is
        // on: sending requires explicitly ticking it for
        // this run.
        if (prefs.getBoolean("messages_flag_email_lists",
                false)) {
            selected.add(CleanupScan.Category.EMAIL_LIST);
        }
    }

    private void scan() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<CleanupScan.Item> found =
                        new ArrayList<>();
                scanSms(found, SMS_SCAN_CAP);
                scanNotifications(found);
                Set<String> starred = prefs().getStringSet(
                        "messages_starred_conversations", null);
                final int[] result = CleanupScan.classify(
                        found, starred == null
                                ? new HashSet<String>()
                                : starred);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (destroyed) return;
                        items = found;
                        counts = result;
                        render();
                    }
                });
            }
        }, "control-cleanup-scan").start();
    }

    private void scanSms(List<CleanupScan.Item> out, int cap) {
        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(
                    Telephony.Sms.CONTENT_URI,
                    new String[]{"address", "body", "date",
                            "type"},
                    null, null, "date DESC");
            if (cursor == null) return;
            while (cursor.moveToNext()
                    && out.size() < cap) {
                CleanupScan.Item item = new CleanupScan.Item();
                item.appKey = "sms";
                item.appName = "Text messages";
                item.address = cursor.getString(0);
                item.contact = item.address == null
                        ? "" : item.address;
                item.body = cursor.getString(1);
                item.time = cursor.getLong(2);
                item.mine = cursor.getInt(3) == 2;
                out.add(item);
            }
        } catch (Exception ignored) {
            // No SMS permission: notification road still scans.
        } finally {
            if (cursor != null) cursor.close();
        }
    }

    private void scanNotifications(
            List<CleanupScan.Item> out) {
        try {
            for (NotificationFeedStore.Entry entry
                    : NotificationFeedStore.list(this)) {
                if (!"msg".equals(entry.category)
                        && !"email".equals(entry.category)) {
                    continue;
                }
                CleanupScan.Item item = new CleanupScan.Item();
                item.time = entry.time;
                item.appKey = entry.pkg;
                item.appName = entry.f11app == null
                        || entry.f11app.isEmpty()
                        ? entry.pkg : entry.f11app;
                item.contact = entry.title == null
                        || entry.title.isEmpty()
                        ? item.appName : entry.title;
                item.body = entry.text == null
                        ? "" : entry.text;
                item.pkg = entry.pkg;
                item.notifKey = entry.key;
                item.category = entry.category;
                out.add(item);
            }
        } catch (Exception ignored) {
            // Feed unavailable; SMS road already scanned.
        }
    }

    private static String categoryLabel(
            CleanupScan.Category category) {
        switch (category) {
            case ONE_TIME_CODE:
                return "One-time codes";
            case SPAM:
                return "Spam-looking";
            case SUBSCRIPTION:
                return "SMS subscriptions (send STOP)";
            default:
                return "Email mailing lists (flag only)";
        }
    }

    private void render() {
        status.setText("Scanned " + items.size()
                + " messages (SMS up to " + SMS_SCAN_CAP
                + " most recent + notification feed). "
                + "Starred conversations are exempt. "
                + "Removal hides them in Control "
                + "(deletedKeys); SMS provider rows are "
                + "only deleted by the default SMS app.");
        listBox.removeAllViews();
        for (final CleanupScan.Category category
                : CleanupScan.Category.values()) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            final CheckBox box = new CheckBox(this);
            box.setChecked(selected.contains(category));
            box.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (box.isChecked()) {
                        selected.add(category);
                    } else {
                        selected.remove(category);
                    }
                }
            });
            row.addView(box);
            TextView label = new TextView(this);
            label.setText(categoryLabel(category) + " · "
                    + counts[category.ordinal()]
                    + " found · tap to preview");
            label.setTextSize(15f);
            label.setPadding(8, 16, 8, 16);
            label.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            preview(category);
                        }
                    });
            row.addView(label);
            listBox.addView(row);
        }
        if (!lastAddedKeys.isEmpty()) {
            Button undo = new Button(this);
            undo.setText("Undo last cleanup ("
                    + lastAddedKeys.size() + " restored)");
            undo.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    undo();
                }
            });
            listBox.addView(undo);
        }
    }

    private void preview(CleanupScan.Category category) {
        List<CleanupScan.Item> found = CleanupScan.inCategory(
                items, category);
        StringBuilder sb = new StringBuilder();
        int shown = Math.min(found.size(), 12);
        for (int i = 0; i < shown; i++) {
            sb.append("· ").append(found.get(i).preview())
                    .append('\n');
        }
        if (found.size() > shown) {
            sb.append("…and ").append(found.size() - shown)
                    .append(" more");
        }
        if (found.isEmpty()) sb.append("None found.");
        new AlertDialog.Builder(this)
                .setTitle(categoryLabel(category) + " · "
                        + found.size())
                .setMessage(sb.toString())
                .setPositiveButton("OK", null)
                .show();
    }

    private void confirmRun() {
        Set<String> deleted = prefs().getStringSet(
                "messages_deleted_keys", null);
        final Set<String> removal = CleanupScan.removalKeys(
                items, selected, deleted);
        Set<String> unsubscribed = prefs().getStringSet(
                "messages_sms_unsubscribed", null);
        final Set<String> stops = selected.contains(
                CleanupScan.Category.SUBSCRIPTION)
                ? CleanupScan.stopAddresses(items, unsubscribed)
                : new HashSet<String>();
        int flagged = selected.contains(
                CleanupScan.Category.EMAIL_LIST)
                ? counts[CleanupScan.Category.EMAIL_LIST
                        .ordinal()] : 0;
        StringBuilder sb = new StringBuilder();
        sb.append("Remove ").append(removal.size())
                .append(" message(s) in Control");
        if (!stops.isEmpty()) {
            sb.append("\nSend STOP to ").append(stops.size())
                    .append(" number(s) — STOP sends cannot "
                            + "be unsent");
        }
        if (flagged > 0) {
            sb.append("\nFlag ").append(flagged)
                    .append(" email mailing list message(s) "
                            + "(flag only, nothing removed)");
        }
        sb.append("\n\nStarred conversations exempt. Undo "
                + "restores removed messages in Control.");
        new AlertDialog.Builder(this)
                .setTitle("Run cleanup?")
                .setMessage(sb.toString())
                .setPositiveButton("Run cleanup",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int w) {
                                run(removal, stops);
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void run(Set<String> removal, Set<String> stops) {
        SharedPreferences prefs = prefs();
        Set<String> deleted = new HashSet<>(
                prefs.getStringSet("messages_deleted_keys",
                        new HashSet<String>()));
        int codes = 0;
        int spam = 0;
        for (CleanupScan.Item item : items) {
            if (!removal.contains(item.messageKey())) continue;
            if (item.categories.contains(
                    CleanupScan.Category.ONE_TIME_CODE)) {
                codes++;
            } else if (item.categories.contains(
                    CleanupScan.Category.SPAM)) {
                spam++;
            }
            if (item.notifKey != null
                    && !item.notifKey.isEmpty()) {
                NotificationFeedStore.deleteByKey(this,
                        item.notifKey);
            }
        }
        deleted.addAll(removal);
        prefs.edit().putStringSet("messages_deleted_keys",
                deleted).apply();
        lastAddedKeys = new HashSet<>(removal);

        int stopSent = 0;
        if (!stops.isEmpty()
                && checkSelfPermission(
                        "android.permission.SEND_SMS") == 0) {
            Set<String> unsubscribed = new HashSet<>(
                    prefs.getStringSet(
                            "messages_sms_unsubscribed",
                            new HashSet<String>()));
            for (String address : stops) {
                try {
                    SmsManager.getDefault().sendTextMessage(
                            address, null, "STOP", null, null);
                    unsubscribed.add(address);
                    stopSent++;
                } catch (Exception ignored) {
                    // Counted honestly below.
                }
            }
            prefs.edit().putStringSet(
                    "messages_sms_unsubscribed",
                    unsubscribed).apply();
        }
        int flagged = selected.contains(
                CleanupScan.Category.EMAIL_LIST)
                ? counts[CleanupScan.Category.EMAIL_LIST
                        .ordinal()] : 0;
        String result = "Removed " + codes + " code(s), "
                + spam + " spam; STOP sent to " + stopSent
                + "; flagged " + flagged + " email list(s).";
        Toast.makeText(this, result, Toast.LENGTH_LONG).show();
        status.setText(result + " Undo below restores "
                + "removed messages (STOP cannot be unsent).");
        scan();
    }

    /**
     * Clear all (3.192, Tim): deletes ALL messages Control
     * can see, starred included. Full uncapped SMS scan for
     * deletedKeys (the 2,000 cap is only for the category
     * scan), notification-feed entries deleted by key, and
     * SMS/MMS provider rows deleted only when Control is
     * the default SMS app (Android refuses otherwise; the
     * refusal is reported, never faked). Undo restores the
     * Control-side deletedKeys; provider/feed deletions
     * cannot be undone and the confirm dialog says so.
     */
    private void confirmClearAll() {
        status.setText("Counting all messages…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<CleanupScan.Item> all =
                        new ArrayList<>();
                scanSms(all, Integer.MAX_VALUE);
                final int smsCount = all.size();
                scanNotifications(all);
                final int notifCount = all.size() - smsCount;
                final boolean defaultSms = getPackageName()
                        .equals(Telephony.Sms
                                .getDefaultSmsPackage(
                                        CleanupActivity.this));
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (destroyed) return;
                        StringBuilder sb = new StringBuilder();
                        sb.append("Delete ALL ")
                                .append(all.size())
                                .append(" message(s) Control "
                                        + "can see?\n\n")
                                .append(smsCount)
                                .append(" text message(s), ")
                                .append(notifCount)
                                .append(" notification-feed "
                                        + "message(s). Starred "
                                        + "conversations are "
                                        + "included.\n\n");
                        if (defaultSms) {
                            sb.append("Control is the default "
                                    + "SMS app, so SMS/MMS "
                                    + "provider rows will also "
                                    + "be deleted. That part "
                                    + "cannot be undone.\n\n");
                        } else {
                            sb.append("Control is not the "
                                    + "default SMS app, so "
                                    + "provider rows stay on "
                                    + "the phone; messages are "
                                    + "removed in Control and "
                                    + "from the notification "
                                    + "feed. Feed deletions "
                                    + "cannot be undone.\n\n");
                        }
                        sb.append("Undo afterwards restores "
                                + "messages in Control only.");
                        new AlertDialog.Builder(
                                CleanupActivity.this)
                                .setTitle("Clear all messages?")
                                .setMessage(sb.toString())
                                .setPositiveButton(
                                        "Delete all",
                                        new DialogInterface
                                                .OnClickListener() {
                                            @Override
                                            public void onClick(
                                                    DialogInterface d,
                                                    int w) {
                                                runClearAll(all,
                                                        smsCount,
                                                        notifCount,
                                                        defaultSms);
                                            }
                                        })
                                .setNegativeButton("Cancel", null)
                                .show();
                    }
                });
            }
        }, "control-clear-all-count").start();
    }

    private void runClearAll(final List<CleanupScan.Item> all,
                             final int smsCount,
                             final int notifCount,
                             final boolean defaultSms) {
        status.setText("Deleting all messages…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                SharedPreferences prefs = prefs();
                Set<String> deleted = new HashSet<>(
                        prefs.getStringSet(
                                "messages_deleted_keys",
                                new HashSet<String>()));
                final Set<String> added =
                        CleanupScan.clearAllKeys(all, deleted);
                int feedDeleted = 0;
                for (CleanupScan.Item item : all) {
                    if (item.notifKey != null
                            && !item.notifKey.isEmpty()) {
                        try {
                            NotificationFeedStore.deleteByKey(
                                    CleanupActivity.this,
                                    item.notifKey);
                            feedDeleted++;
                        } catch (Exception ignored) {
                            // Counted honestly below.
                        }
                    }
                }
                deleted.addAll(added);
                prefs.edit().putStringSet(
                        "messages_deleted_keys", deleted)
                        .apply();
                int providerRows = -1;
                String providerNote;
                if (defaultSms) {
                    try {
                        providerRows = getContentResolver()
                                .delete(Telephony.Sms
                                        .CONTENT_URI, null, null);
                        int mms = getContentResolver().delete(
                                Telephony.Mms.CONTENT_URI,
                                null, null);
                        providerRows += Math.max(0, mms);
                        providerNote = providerRows
                                + " SMS/MMS provider row(s) "
                                + "deleted";
                    } catch (Exception e) {
                        providerNote = "provider delete "
                                + "refused: " + e;
                    }
                } else {
                    providerNote = "provider rows kept "
                            + "(Control is not default SMS app)";
                }
                final String result = "Cleared " + all.size()
                        + " message(s): " + smsCount
                        + " text, " + feedDeleted + "/"
                        + notifCount + " feed deleted, "
                        + added.size() + " hidden in Control; "
                        + providerNote + ".";
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (destroyed) return;
                        lastAddedKeys = new HashSet<>(added);
                        Toast.makeText(CleanupActivity.this,
                                result, Toast.LENGTH_LONG).show();
                        status.setText(result
                                + " Undo below restores "
                                + "messages in Control only.");
                        scan();
                    }
                });
            }
        }, "control-clear-all").start();
    }

    private void undo() {
        SharedPreferences prefs = prefs();
        Set<String> deleted = new HashSet<>(
                prefs.getStringSet("messages_deleted_keys",
                        new HashSet<String>()));
        prefs.edit().putStringSet("messages_deleted_keys",
                CleanupScan.undoDeletedKeys(deleted,
                        lastAddedKeys)).apply();
        Toast.makeText(this,
                "Restored " + lastAddedKeys.size()
                        + " message(s) in Control",
                Toast.LENGTH_LONG).show();
        lastAddedKeys = new HashSet<>();
        scan();
    }
}
