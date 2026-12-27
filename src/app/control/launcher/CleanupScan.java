/* M1 provenance: exact-patch-java. Verbatim from patches/src/CleanupScan.java. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Messages cleanup classification (restored menu, 3.151).
 * Detector logic replicates MessagesPage's existing
 * isOneTimeCode / isSpam / isSmsSubscription /
 * isEmailMailingList exactly, so the menu and the silent
 * load-time cleanup agree. Starred conversations are exempt.
 */
public final class CleanupScan {

    public enum Category {
        ONE_TIME_CODE, SPAM, SUBSCRIPTION, EMAIL_LIST
    }

    public static final class Item {
        public String contact;
        public String address;
        public String body;
        public String appName;
        public String category;
        public String pkg;
        public String appKey;
        public String notifKey;
        public long time;
        public boolean mine;
        public final EnumSet<Category> categories =
                EnumSet.noneOf(Category.class);

        /** MessagesPage.messageKey format. */
        public String messageKey() {
            String text = body == null ? "" : body;
            return time + "|"
                    + (appKey == null ? "" : appKey) + "|"
                    + (contact == null ? "" : contact) + "|"
                    + (address == null ? "" : address) + "|"
                    + text.hashCode();
        }

        public String preview() {
            String snippet = body == null ? "" : body.trim();
            if (snippet.length() > 90) {
                snippet = snippet.substring(0, 90) + "…";
            }
            return (contact == null || contact.isEmpty()
                    ? (address == null ? "?" : address)
                    : contact) + " — " + snippet;
        }
    }

    private CleanupScan() {}

    private static String cleanupText(Item item) {
        return ((item.contact == null ? "" : item.contact)
                + " " + (item.appName == null ? ""
                        : item.appName)
                + " " + (item.body == null ? "" : item.body))
                .toLowerCase(Locale.US);
    }

    public static boolean isOneTimeCode(Item item) {
        if (item.mine) return false;
        String text = cleanupText(item);
        return (text.contains("code")
                || text.contains("passcode")
                || text.contains("otp")
                || text.contains("verification")
                || text.contains("verify")
                || text.contains("one-time")
                || text.contains("one time")
                || text.contains("security code")
                || text.contains("login code"))
                && (Pattern.compile("\\b\\d{4,8}\\b")
                        .matcher(text).find()
                        || Pattern.compile(
                                "\\b\\d[ -]\\d[ -]\\d[ -]\\d\\b")
                                .matcher(text).find());
    }

    public static boolean isSmsSubscription(Item item) {
        if (item.mine || item.address == null) return false;
        String text = cleanupText(item);
        return text.contains("reply stop")
                || text.contains("text stop")
                || text.contains("stop to unsubscribe")
                || text.contains("unsubscribe")
                || text.contains("subscription")
                || text.contains("msg&data rates")
                || text.contains("message and data rates");
    }

    public static boolean isSpam(Item item) {
        if (item.mine) return false;
        String text = cleanupText(item);
        int score = isSmsSubscription(item) ? 2 : 0;
        if (text.contains("http://")
                || text.contains("https://")
                || text.contains("bit.ly")
                || text.contains(".com/")) {
            score++;
        }
        if (text.contains("free") || text.contains("winner")
                || text.contains("won ")
                || text.contains("claim")
                || text.contains("limited time")
                || text.contains("act now")
                || text.contains("discount")
                || text.contains("% off")
                || text.contains("gift card")
                || text.contains("offer")
                || text.contains("sale")
                || text.contains("loan")
                || text.contains("crypto")) {
            score++;
        }
        if (item.address != null && item.address
                .replaceAll("[^0-9]", "").length() <= 6) {
            score++;
        }
        if ("email".equals(item.category)) score++;
        return score >= 2;
    }

    public static boolean isEmailMailingList(Item item) {
        if (item.mine) return false;
        if (!("email".equals(item.category)
                || "com.google.android.gm".equals(item.pkg)
                || "com.microsoft.office.outlook"
                        .equals(item.pkg)
                || "com.yahoo.mobile.client.android.mail"
                        .equals(item.pkg))) {
            return false;
        }
        String text = cleanupText(item);
        return text.contains("unsubscribe")
                || text.contains("newsletter")
                || text.contains("mailing list")
                || text.contains("view in browser")
                || text.contains("email preferences")
                || text.contains("manage preferences")
                || text.contains("promotion")
                || text.contains("sale")
                || text.contains("offer")
                || text.contains("discount");
    }

    public static String conversationKey(String contact) {
        return contact == null ? ""
                : contact.trim().toLowerCase(Locale.US);
    }

    /**
     * Classify items in place; starred conversations get no
     * categories (exempt). Returns per-category counts.
     */
    public static int[] classify(List<Item> items,
                                 Set<String> starred) {
        int[] counts = new int[Category.values().length];
        for (Item item : items) {
            item.categories.clear();
            if (starred != null && starred.contains(
                    conversationKey(item.contact))) {
                continue;
            }
            if (isOneTimeCode(item)) {
                item.categories.add(Category.ONE_TIME_CODE);
            }
            if (isSpam(item)) {
                item.categories.add(Category.SPAM);
            }
            if (isSmsSubscription(item)) {
                item.categories.add(Category.SUBSCRIPTION);
            }
            if (isEmailMailingList(item)) {
                item.categories.add(Category.EMAIL_LIST);
            }
            for (Category category : item.categories) {
                counts[category.ordinal()]++;
            }
        }
        return counts;
    }

    public static List<Item> inCategory(List<Item> items,
                                        Category category) {
        List<Item> out = new ArrayList<>();
        for (Item item : items) {
            if (item.categories.contains(category)) {
                out.add(item);
            }
        }
        return out;
    }

    /**
     * Keys a run would add to deletedKeys for the selected
     * removable categories (OTP/spam; subscriptions only via
     * STOP, email lists flag-only — neither deletes).
     */
    public static Set<String> removalKeys(
            List<Item> items, Set<Category> selected,
            Set<String> alreadyDeleted) {
        Set<String> keys = new HashSet<>();
        for (Item item : items) {
            boolean remove = (selected.contains(
                            Category.ONE_TIME_CODE)
                    && item.categories.contains(
                            Category.ONE_TIME_CODE))
                    || (selected.contains(Category.SPAM)
                    && item.categories.contains(
                            Category.SPAM));
            if (remove) {
                String key = item.messageKey();
                if (alreadyDeleted == null
                        || !alreadyDeleted.contains(key)) {
                    keys.add(key);
                }
            }
        }
        return keys;
    }

    /**
     * Clear-all keys (3.192): every scanned item, starred
     * included — Tim asked for a button that deletes all
     * messages, so no category/starred exemption here (the
     * confirm dialog says so). Already-deleted keys are
     * excluded so Undo only restores what this run added.
     */
    public static Set<String> clearAllKeys(
            List<Item> items, Set<String> alreadyDeleted) {
        Set<String> keys = new HashSet<>();
        for (Item item : items) {
            String key = item.messageKey();
            if (alreadyDeleted == null
                    || !alreadyDeleted.contains(key)) {
                keys.add(key);
            }
        }
        return keys;
    }

    /** Undo set math: prior deletedKeys minus this run's. */
    public static Set<String> undoDeletedKeys(
            Set<String> current, Set<String> addedThisRun) {
        Set<String> out = new HashSet<>(current);
        out.removeAll(addedThisRun);
        return out;
    }

    /** Distinct subscription addresses not yet unsubscribed. */
    public static Set<String> stopAddresses(
            List<Item> items, Set<String> alreadyUnsubscribed) {
        Set<String> addresses = new HashSet<>();
        for (Item item : items) {
            if (item.categories.contains(
                    Category.SUBSCRIPTION)
                    && item.address != null
                    && (alreadyUnsubscribed == null
                            || !alreadyUnsubscribed.contains(
                                    item.address))) {
                addresses.add(item.address);
            }
        }
        return addresses;
    }
}
