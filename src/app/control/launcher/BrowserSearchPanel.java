/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Telephony;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

public final class BrowserSearchPanel extends ScrollView {
    private static final String[] CATEGORY_ORDER = {"Apps", "Contacts", "Messages", "Files & downloads", "Websites"};
    private static final int MAX_FILES_SHOWN = 10;
    private static final int MAX_FILE_VISITS = 25000;
    private static final int MAX_PER_CATEGORY = 8;
    private final Context act;
    private List<InstalledApps.Entry> appIndex;
    private long appIndexAt;
    private List<String> appIndexHay;
    private List<String> appIndexTitle;
    private final Map<String, Category> categories;
    private List<SystemContacts.Contact> contactsCache;
    private long contactsCacheAt;
    private final LinearLayout content;
    private boolean destroyed;
    private List<FileEntry> fileIndex;
    private long fileIndexAt;
    private boolean fileIndexTruncated;
    private int fileIndexVisits;
    private int generation;
    private final Host host;
    private final Handler main;
    private Runnable pendingSearch;
    private final ExecutorService pool;
    private boolean publishQueued;
    private String query;
    private boolean ringMode;

    public interface Host {
        void onSearchResultChosen();

        void openApps();

        void openMessage(String str, String str2, String str3);

        void openMessagesHome();

        void openSearchRing(List<RingItems.Item> list, String str);

        void openWeb(String str, String str2);

        void setSearchQuery(String str);

        boolean updateSearchRing(List<RingItems.Item> list, String str);

        List<String[]> webHistory();
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Item {
        final Runnable action;
        SystemContacts.Contact contact;
        final String iconPackage;
        final int score;
        final String subtitle;
        final long time;
        final String title;

        Item(String str, String str2, String str3, Runnable runnable, int i, long j) {
            this.title = str == null ? "" : str;
            this.subtitle = str2 == null ? "" : str2;
            this.iconPackage = str3;
            this.action = runnable;
            this.score = i;
            this.time = j;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Category {
        int more;
        final String name;
        final List<Item> items = new ArrayList();
        String note = "";
        boolean loading = true;

        Category(String str) {
            this.name = str;
        }
    }

    public BrowserSearchPanel(Context context, Host host) {
        super(context);
        this.main = new Handler(Looper.getMainLooper());
        this.pool = Executors.newFixedThreadPool(4);
        this.categories = new LinkedHashMap();
        this.query = "";
        this.act = context;
        this.host = host;
        setBackgroundColor(translucent(Ui.BG, 51));
        setFillViewport(true);
        this.content = Ui.column(context);
        this.content.setBackgroundColor(0);
        int iDp = Ui.dp(context, 16.0f);
        this.content.setPadding(iDp, Ui.dp(context, 18.0f), iDp, Ui.dp(context, 28.0f));
        addView(this.content, new FrameLayout.LayoutParams(-1, -2));
        renderEmpty();
    }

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

    public void setQuery(String str) {
        String strTrim = str == null ? "" : str.trim();
        if (strTrim.equals(this.query) && this.pendingSearch == null) {
            return;
        }
        this.query = strTrim;
        this.generation++;
        if (this.pendingSearch != null) {
            this.main.removeCallbacks(this.pendingSearch);
        }
        if (this.query.isEmpty()) {
            this.pendingSearch = null;
            this.categories.clear();
            if (!this.ringMode) {
                renderEmpty();
            }
            this.host.updateSearchRing(emptyRingItems(), "Search");
            return;
        }
        final int i = this.generation;
        final String str2 = this.query;
        prepareCategories();
        if (this.ringMode) {
            this.host.updateSearchRing(ringSnapshot(), ringTitle());
        } else {
            renderResults();
        }
        this.pendingSearch = new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$setQuery$0(i, str2);
            }
        };
        this.main.postDelayed(this.pendingSearch, 60L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setQuery$0(int i, String str) {
        this.pendingSearch = null;
        if (this.destroyed || i != this.generation) {
            return;
        }
        startSearch(i, str);
    }

    public String query() {
        return this.query;
    }

    public void setRingMode(boolean z) {
        if (this.ringMode == z) {
            return;
        }
        this.ringMode = z;
        if (!z && !this.destroyed) {
            if (!this.query.isEmpty()) {
                renderResults();
            } else {
                renderEmpty();
            }
        }
    }

    public void showStart() {
        this.generation++;
        if (this.pendingSearch != null) {
            this.main.removeCallbacks(this.pendingSearch);
        }
        this.pendingSearch = null;
        this.query = "";
        this.categories.clear();
        renderEmpty();
    }

    public void refresh() {
        if (this.query.isEmpty()) {
            showStart();
            return;
        }
        this.generation++;
        if (this.pendingSearch != null) {
            this.main.removeCallbacks(this.pendingSearch);
        }
        this.pendingSearch = null;
        prepareCategories();
        if (!this.ringMode) {
            renderResults();
        }
        startSearch(this.generation, this.query);
    }

    public void recordSearch(String str) {
        final String strTrim = str == null ? "" : str.trim();
        if (strTrim.isEmpty()) {
            return;
        }
        List<String> listRecentSearches = recentSearches();
        listRecentSearches.removeIf(new Predicate() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda29
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return ((String) obj).equalsIgnoreCase(strTrim);
            }
        });
        listRecentSearches.add(0, strTrim);
        while (listRecentSearches.size() > 8) {
            listRecentSearches.remove(listRecentSearches.size() - 1);
        }
        JSONArray jSONArray = new JSONArray();
        Iterator<String> it = listRecentSearches.iterator();
        while (it.hasNext()) {
            jSONArray.put(it.next());
        }
        prefs().edit().putString("recent", jSONArray.toString()).apply();
    }

    public void destroy() {
        this.destroyed = true;
        this.generation++;
        if (this.pendingSearch != null) {
            this.main.removeCallbacks(this.pendingSearch);
        }
        this.pool.shutdownNow();
    }

    private void startAct(Intent intent) {
        if (!(this.act instanceof Activity)) {
            intent.addFlags(268435456);
        }
        this.act.startActivity(intent);
    }

    private SharedPreferences prefs() {
        return this.act.getSharedPreferences("browser_search", 0);
    }

    private List<String> recentSearches() {
        ArrayList arrayList = new ArrayList();
        try {
            JSONArray jSONArray = new JSONArray(prefs().getString("recent", "[]"));
            for (int i = 0; i < jSONArray.length(); i++) {
                String strTrim = jSONArray.optString(i, "").trim();
                if (!strTrim.isEmpty()) {
                    arrayList.add(strTrim);
                }
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    private void prepareCategories() {
        this.categories.clear();
        for (String str : CATEGORY_ORDER) {
            this.categories.put(str, new Category(str));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startSearch$2(int i, String str) {
        publish(i, searchApps(str));
    }

    private void startSearch(final int i, final String str) {
        this.pool.execute(new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$startSearch$2(i, str);
            }
        });
        this.pool.execute(new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$startSearch$3(i, str);
            }
        });
        this.pool.execute(new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$startSearch$4(i, str);
            }
        });
        this.pool.execute(new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$startSearch$5(i, str);
            }
        });
        this.pool.execute(new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$startSearch$6(i, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startSearch$3(int i, String str) {
        publish(i, searchContacts(str));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startSearch$4(int i, String str) {
        publish(i, searchMessages(i, str));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startSearch$5(int i, String str) {
        publish(i, searchFiles(i, str));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startSearch$6(int i, String str) {
        publish(i, searchWebsites(str));
    }

    private void publish(final int i, final Category category) {
        if (category == null) {
            return;
        }
        this.main.post(new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$publish$8(i, category);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$publish$8(final int i, Category category) {
        if (this.destroyed || i != this.generation) {
            return;
        }
        category.loading = false;
        this.categories.put(category.name, category);
        if (this.publishQueued) {
            return;
        }
        this.publishQueued = true;
        this.main.postDelayed(new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda23
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$publish$7(i);
            }
        }, 16L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$publish$7(int i) {
        this.publishQueued = false;
        if (this.destroyed || i != this.generation) {
            return;
        }
        if (!this.ringMode) {
            renderResults();
        }
        this.host.updateSearchRing(ringSnapshot(), ringTitle());
    }

    private String ringTitle() {
        if (this.query.isEmpty()) {
            return "Search";
        }
        return "Results for “" + this.query + "”";
    }

    public List<RingItems.Item> emptyRingItems() {
        ArrayList arrayList = new ArrayList();
        RingItems.Item itemGlyph = RingItems.Item.glyph("Type to search", 25, null);
        itemGlyph.detail = "Apps · Contacts · Messages · Files · Websites";
        arrayList.add(itemGlyph);
        return arrayList;
    }

    public List<RingItems.Item> ringSnapshot() {
        if (this.query.isEmpty()) {
            return emptyRingItems();
        }
        List<RingItems.Item> listRingItems = ringItems();
        if (!listRingItems.isEmpty()) {
            return listRingItems;
        }
        boolean z = false;
        for (String str : CATEGORY_ORDER) {
            Category category = this.categories.get(str);
            if (category != null && category.loading) {
                z = true;
            }
        }
        RingItems.Item itemGlyph = RingItems.Item.glyph(z ? "Searching…" : "No matches", 25, null);
        itemGlyph.detail = ringTitle();
        listRingItems.add(itemGlyph);
        return listRingItems;
    }

    public String ringSnapshotTitle() {
        return ringTitle();
    }

    private int resultCount() {
        int size = 0;
        for (String str : CATEGORY_ORDER) {
            Category category = this.categories.get(str);
            if (category != null) {
                size += category.items.size();
            }
        }
        return size;
    }

    private List<RingItems.Item> ringItems() {
        Category category;
        RingItems.Action actionRunnable;
        RingItems.Item itemGlyph;
        ArrayList arrayList = new ArrayList();
        HashSet hashSet = new HashSet();
        for (final String str : CATEGORY_ORDER) {
            if (hashSet.add(str) && (category = this.categories.get(str)) != null) {
                if (!category.items.isEmpty() || category.more > 0) {
                    RingItems.Item itemGlyph2 = RingItems.Item.glyph(str, glyphFor(str), null);
                    itemGlyph2.divider = true;
                    itemGlyph2.detail = str + " · " + category.items.size() + " result" + (category.items.size() == 1 ? "" : "s");
                    arrayList.add(itemGlyph2);
                }
                for (final Item item : category.items) {
                    if (item.contact != null) {
                        actionRunnable = RingItems.Action.contactSubmenu(item.contact);
                    } else {
                        actionRunnable = RingItems.Action.runnable(new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda3
                            @Override // java.lang.Runnable
                            public final void run() {
                                BrowserSearchPanel.this.lambda$ringItems$9(item);
                            }
                        });
                    }
                    if (item.iconPackage != null && !item.iconPackage.isEmpty()) {
                        final String str2 = item.iconPackage;
                        itemGlyph = RingItems.Item.appLazy(item.title, new RingItems.Item.IconSource() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda4
                            @Override // app.control.launcher.RingItems.Item.IconSource
                            public final Drawable get() {
                                return BrowserSearchPanel.this.lambda$ringItems$10(str2);
                            }
                        }, actionRunnable);
                    } else {
                        itemGlyph = RingItems.Item.glyph(item.title, glyphFor(str), actionRunnable);
                    }
                    itemGlyph.detail = str + (item.subtitle.isEmpty() ? "" : " · " + item.subtitle);
                    arrayList.add(itemGlyph);
                }
                if (category.more > 0) {
                    RingItems.Item itemGlyph3 = RingItems.Item.glyph("More in " + str, glyphFor(str), RingItems.Action.runnable(new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda5
                        @Override // java.lang.Runnable
                        public final void run() {
                            BrowserSearchPanel.this.lambda$ringItems$11(str);
                        }
                    }));
                    itemGlyph3.detail = category.more + " more matches";
                    arrayList.add(itemGlyph3);
                }
            }
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ringItems$9(Item item) {
        this.host.onSearchResultChosen();
        if (!this.query.isEmpty()) {
            recordSearch(this.query);
        }
        if (item.action != null) {
            item.action.run();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Drawable lambda$ringItems$10(String str) {
        return InstalledApps.iconFor(this.act, str);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:17:0x0032  */
    private static int glyphFor(String str) {
        switch (str) {
            case "Apps":
                return 3;
            case "Contacts":
                return 19;
            case "Messages":
                return 18;
            case "Files & downloads":
                return 17;
            default:
                return 1;
        }
    }

    private void renderEmpty() {
        final int scrollY = getScrollY();
        this.content.removeAllViews();
        TextView textViewText = Ui.text(this.act, "Search everything", 28.0f, Ui.TEXT);
        textViewText.setTypeface(Ui.typeface(this.act, 1));
        this.content.addView(scrim(textViewText));
        TextView textViewBody = Ui.body(this.act, "Apps, contacts, messages, files, downloads and websites — start typing above.");
        textViewBody.setTextSize(15.0f);
        this.content.addView(scrim(textViewBody), Ui.wrap(0, 6, 0, 18, this.act));
        List<String> listRecentSearches = recentSearches();
        if (!listRecentSearches.isEmpty()) {
            this.content.addView(sectionHeader("Recent searches"));
            for (final String str : listRecentSearches) {
                this.content.addView(resultRow(new Item(str, "Search again", null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda6
                    @Override // java.lang.Runnable
                    public final void run() {
                        BrowserSearchPanel.this.lambda$renderEmpty$12(str);
                    }
                }, 0, 0L)));
            }
        }
        this.content.addView(sectionHeader("Websites"));
        final String strBrowserHomepage = Profile.browserHomepage(this.act);
        this.content.addView(resultRow(new Item("Homepage", strBrowserHomepage, null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$renderEmpty$13(strBrowserHomepage);
            }
        }, 0, 0L)));
        JSONArray jSONArrayBookmarks = Profile.bookmarks(this.act);
        int i = 0;
        for (int i2 = 0; i2 < jSONArrayBookmarks.length() && i < 8; i2++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayBookmarks.optJSONObject(i2);
            if (jSONObjectOptJSONObject != null) {
                final String strOptString = jSONObjectOptJSONObject.optString("url", "");
                if (!strOptString.isEmpty()) {
                    this.content.addView(resultRow(new Item(jSONObjectOptJSONObject.optString("title", strOptString), strOptString, null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda8
                        @Override // java.lang.Runnable
                        public final void run() {
                            BrowserSearchPanel.this.lambda$renderEmpty$14(strOptString);
                        }
                    }, 0, 0L)));
                    i++;
                }
            }
        }
        if (i == 0) {
            this.content.addView(note("No bookmarks yet. Bookmarked pages will appear here."));
        }
        post(new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$renderEmpty$15(scrollY);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderEmpty$12(String str) {
        this.host.setSearchQuery(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderEmpty$13(String str) {
        this.host.openWeb(str, "");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderEmpty$14(String str) {
        this.host.openWeb(str, "");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderEmpty$15(int i) {
        scrollTo(0, Math.min(i, Math.max(0, this.content.getHeight())));
    }

    private void renderResults() {
        final int scrollY = getScrollY();
        this.content.removeAllViews();
        TextView textViewText = Ui.text(this.act, "Results", 24.0f, Ui.TEXT);
        textViewText.setTypeface(Ui.typeface(this.act, 1));
        this.content.addView(scrim(textViewText));
        this.content.addView(scrim(Ui.body(this.act, "For “" + this.query + "”")), Ui.wrap(0, 2, 0, 12, this.act));
        int iResultCount = resultCount();
        if (iResultCount > 0) {
            this.content.addView(resultRow(new Item("Open results in 3D ring", iResultCount + " result" + (iResultCount == 1 ? "" : "s") + " — spin, tap to open", null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda25
                @Override // java.lang.Runnable
                public final void run() {
                    BrowserSearchPanel.this.lambda$renderResults$16();
                }
            }, 0, 0L)));
        }
        for (final String str : CATEGORY_ORDER) {
            Category category = this.categories.get(str);
            if (category != null) {
                this.content.addView(sectionHeader(str));
                if (!category.note.isEmpty()) {
                    this.content.addView(note(category.note));
                }
                if (category.items.isEmpty()) {
                    this.content.addView(note(category.loading ? "Searching…" : "No matches."));
                } else {
                    Iterator<Item> it = category.items.iterator();
                    while (it.hasNext()) {
                        this.content.addView(resultRow(it.next()));
                    }
                    if (category.more > 0) {
                        this.content.addView(resultRow(new Item("More in " + str, category.more + " more match" + (category.more == 1 ? "" : "es") + " — open the full view", null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda26
                            @Override // java.lang.Runnable
                            public final void run() {
                                BrowserSearchPanel.this.lambda$ringItems$11(str);
                            }
                        }, 0, 0L)));
                    }
                }
            }
        }
        post(new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda27
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$renderResults$18(scrollY);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderResults$16() {
        this.host.openSearchRing(ringItems(), ringTitle());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderResults$18(int i) {
        scrollTo(0, i);
    }

    private TextView sectionHeader(String str) {
        TextView textViewText = Ui.text(this.act, str, 15.0f, Ui.ACCENT);
        textViewText.setTypeface(Ui.typeface(this.act, 1));
        textViewText.setAllCaps(true);
        textViewText.setPadding(0, Ui.dp(this.act, 16.0f), 0, Ui.dp(this.act, 6.0f));
        return scrim(textViewText);
    }

    private TextView note(String str) {
        TextView textViewBody = Ui.body(this.act, str);
        textViewBody.setPadding(Ui.dp(this.act, 2.0f), Ui.dp(this.act, 2.0f), Ui.dp(this.act, 2.0f), Ui.dp(this.act, 6.0f));
        return scrim(textViewBody);
    }

    private View resultRow(final Item item) {
        LinearLayout linearLayoutRow = Ui.row(this.act);
        linearLayoutRow.setBackground(Ui.roundedStroke(this.act, translucent(Ui.SURFACE, 235), 14.0f, Ui.LINE));
        linearLayoutRow.setPadding(Ui.dp(this.act, 12.0f), Ui.dp(this.act, 10.0f), Ui.dp(this.act, 12.0f), Ui.dp(this.act, 10.0f));
        if (item.iconPackage != null && !item.iconPackage.isEmpty()) {
            ImageView imageView = new ImageView(this.act);
            try {
                imageView.setImageDrawable(InstalledApps.iconFor(this.act, item.iconPackage));
            } catch (Exception e) {
            }
            int iDp = Ui.dp(this.act, 38.0f);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(iDp, iDp);
            layoutParams.setMargins(0, 0, Ui.dp(this.act, 12.0f), 0);
            linearLayoutRow.addView(imageView, layoutParams);
        }
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        TextView textViewText = Ui.text(this.act, item.title, 16.0f, Ui.TEXT);
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutColumn.addView(textViewText);
        if (!item.subtitle.isEmpty()) {
            TextView textViewBody = Ui.body(this.act, item.subtitle);
            textViewBody.setTextSize(13.0f);
            textViewBody.setMaxLines(2);
            textViewBody.setEllipsize(TextUtils.TruncateAt.END);
            linearLayoutColumn.addView(textViewBody);
        }
        linearLayoutRow.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                BrowserSearchPanel.this.lambda$resultRow$19(item, view);
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.setMargins(0, 0, 0, Ui.dp(this.act, 8.0f));
        linearLayoutRow.setLayoutParams(layoutParams2);
        return linearLayoutRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resultRow$19(Item item, View view) {
        if (!this.query.isEmpty()) {
            recordSearch(this.query);
        }
        if (item.action != null) {
            item.action.run();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:17:0x0030  */
    /* JADX INFO: renamed from: openMore, reason: merged with bridge method [inline-methods] and merged with bridge method [inline-methods] */
    public void lambda$ringItems$11(String str) {
        switch (str) {
            case "Apps":
                this.host.openApps();
                break;
            case "Contacts":
                startAct(new Intent(this.act, (Class<?>) ContactsActivity.class));
                break;
            case "Messages":
                this.host.openMessagesHome();
                break;
            case "Files & downloads":
                FileManagerActivity.openFloating(this.act, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getAbsolutePath());
                break;
            default:
                this.host.openWeb(webSearchUrl(this.query), this.query);
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static String norm(String str) {
        return str == null ? "" : str.toLowerCase(Locale.US).trim();
    }

    private static boolean matches(String str, String str2) {
        return matchesNorm(norm(str), terms(str2));
    }

    private static String[] terms(String str) {
        return norm(str).split("\\s+");
    }

    private static boolean matchesNorm(String str, String[] strArr) {
        for (String str2 : strArr) {
            if (!str2.isEmpty() && !str.contains(str2)) {
                return false;
            }
        }
        return true;
    }

    private static int scoreNorm(String str, String str2, String str3, String[] strArr) {
        if (str.equals(str3)) {
            return 100;
        }
        if (str.startsWith(str3)) {
            return 80;
        }
        if (str.contains(str3)) {
            return 60;
        }
        return matchesNorm(str2, strArr) ? 30 : 0;
    }

    private static int score(String str, String str2, String str3) {
        String strNorm = norm(str);
        String strNorm2 = norm(str3);
        if (strNorm.equals(strNorm2)) {
            return 100;
        }
        if (strNorm.startsWith(strNorm2)) {
            return 80;
        }
        if (strNorm.contains(strNorm2)) {
            return 60;
        }
        return matches(str2, strNorm2) ? 30 : 0;
    }

    private static void sortAndCap(Category category, int i) {
        Collections.sort(category.items, new Comparator() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda30
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return BrowserSearchPanel.lambda$sortAndCap$20((BrowserSearchPanel.Item) obj, (BrowserSearchPanel.Item) obj2);
            }
        });
        if (category.items.size() > i) {
            category.more = category.items.size() - i;
            category.items.subList(i, category.items.size()).clear();
        }
    }

    static /* synthetic */ int lambda$sortAndCap$20(Item item, Item item2) {
        int iCompare = Integer.compare(item2.score, item.score);
        if (iCompare != 0) {
            return iCompare;
        }
        int iCompare2 = Long.compare(item2.time, item.time);
        return iCompare2 != 0 ? iCompare2 : item.title.compareToIgnoreCase(item2.title);
    }

    private static String snippet(String str) {
        if (str == null) {
            return "";
        }
        String strTrim = str.replace('\n', ' ').trim();
        if (strTrim.length() <= 110) {
            return strTrim;
        }
        return strTrim.substring(0, 110) + "…";
    }

    private static String timeText(long j) {
        return j <= 0 ? "" : new SimpleDateFormat("MMM d, h:mm a", Locale.US).format(new Date(j));
    }

    private synchronized void buildAppIndex() {
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (this.appIndex == null || jCurrentTimeMillis - this.appIndexAt >= 60000) {
            this.appIndex = InstalledApps.all(this.act);
            this.appIndexHay = new ArrayList(this.appIndex.size());
            this.appIndexTitle = new ArrayList(this.appIndex.size());
            for (InstalledApps.Entry entry : this.appIndex) {
                this.appIndexHay.add(norm(entry.label + StringUtils.SPACE + entry.pkg));
                this.appIndexTitle.add(norm(entry.label));
            }
            this.appIndexAt = jCurrentTimeMillis;
        }
    }

    private Category searchApps(String str) {
        Category category = new Category("Apps");
        try {
            buildAppIndex();
            String strNorm = norm(str);
            String[] strArrTerms = terms(str);
            for (int i = 0; i < this.appIndex.size(); i++) {
                InstalledApps.Entry entry = this.appIndex.get(i);
                if (matchesNorm(this.appIndexHay.get(i), strArrTerms)) {
                    final String str2 = entry.pkg;
                    category.items.add(new Item(entry.label, str2, str2, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda24
                        @Override // java.lang.Runnable
                        public final void run() {
                            BrowserSearchPanel.this.lambda$searchApps$21(str2);
                        }
                    }, scoreNorm(this.appIndexTitle.get(i), this.appIndexHay.get(i), strNorm, strArrTerms), 0L));
                }
            }
        } catch (Exception e) {
            category.note = "Apps couldn't be read.";
        }
        sortAndCap(category, 8);
        return category;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$searchApps$21(String str) {
        if (!InstalledApps.launch(this.act, str)) {
            Toast.makeText(this.act, "That app can't be opened.", 1).show();
        }
    }

    private synchronized List<SystemContacts.Contact> contacts() {
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (this.contactsCache == null || jCurrentTimeMillis - this.contactsCacheAt > 60000) {
            this.contactsCache = SystemContacts.load(this.act);
            this.contactsCacheAt = jCurrentTimeMillis;
        }
        return new ArrayList(this.contactsCache);
    }

    private Category searchContacts(String str) {
        Category category = new Category("Contacts");
        if (!SystemContacts.hasPermission(this.act)) {
            category.note = "Contacts permission needed for phone/Google/SIM contacts — showing Control profile contacts only.";
        }
        try {
            String strNorm = norm(str);
            String[] strArrTerms = terms(str);
            for (final SystemContacts.Contact contact : contacts()) {
                String strNorm2 = norm(contact.name + StringUtils.SPACE + contact.phone + StringUtils.SPACE + contact.source);
                if (matchesNorm(strNorm2, strArrTerms)) {
                    Item item = new Item(contact.name, (contact.phone == null || contact.phone.isEmpty()) ? contact.source : contact.phone + " · " + contact.source, null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda31
                        @Override // java.lang.Runnable
                        public final void run() {
                            BrowserSearchPanel.this.lambda$searchContacts$23(contact);
                        }
                    }, scoreNorm(norm(contact.name), strNorm2, strNorm, strArrTerms), 0L);
                    item.contact = contact;
                    category.items.add(item);
                }
            }
        } catch (Exception e) {
            category.note = "Contacts couldn't be read.";
        }
        sortAndCap(category, 8);
        return category;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$searchContacts$23(SystemContacts.Contact contact) {
        if (this.act instanceof Activity) {
            ContactSubmenu.show((Activity) this.act, contact, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    BrowserSearchPanel.this.lambda$searchContacts$22();
                }
            });
        } else {
            this.host.openMessage(contact.name, contact.phone, "Contacts");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$searchContacts$22() {
        this.host.openMessagesHome();
    }

    private Category searchMessages(int i, String str) {
        Category category = new Category("Messages");
        ArrayList arrayList = new ArrayList();
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        if (this.act.checkSelfPermission("android.permission.READ_SMS") != 0) {
            arrayList.add("SMS permission needed for text-message search.");
        } else {
            searchSms(str, linkedHashMap);
        }
        if (i != this.generation) {
            return category;
        }
        searchNotificationMessages(str, linkedHashMap);
        if (i != this.generation) {
            return category;
        }
        searchChat(i, str, linkedHashMap);
        category.items.addAll(linkedHashMap.values());
        category.note = String.join(StringUtils.SPACE, arrayList);
        sortAndCap(category, 8);
        return category;
    }

    private void searchSms(String str, Map<String, Item> map) {
        int i;
        String str2; // M2: assigned per loop iteration; captured copy below
        HashMap map2 = new HashMap();
        try {
            for (SystemContacts.Contact contact : contacts()) {
                String strPhoneKey = Profile.phoneKey(contact.phone);
                if (strPhoneKey.length() >= 7) {
                    map2.putIfAbsent(strPhoneKey, contact.name);
                }
            }
        } catch (Exception e) {
        }
        ArrayList<String> arrayList = new ArrayList();
        for (String str3 : norm(str).split("\\s+")) {
            if (!str3.isEmpty()) {
                arrayList.add(str3.replace("%", "").replace("_", ""));
            }
        }
        if (arrayList.isEmpty()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        ArrayList arrayList2 = new ArrayList();
        for (String str4 : arrayList) {
            if (sb.length() > 0) {
                sb.append(" AND ");
            }
            sb.append("(").append(SceneStats.EL_BODY).append(" LIKE ? OR ").append("address").append(" LIKE ?)");
            String str5 = "%" + str4 + "%";
            arrayList2.add(str5);
            arrayList2.add(str5);
        }
        try {
            Cursor cursorQuery = this.act.getContentResolver().query(Telephony.Sms.CONTENT_URI, new String[]{"address", SceneStats.EL_BODY, FinderChrome.SORT_DATE}, sb.toString(), (String[]) arrayList2.toArray(new String[0]), "date DESC LIMIT 300");
            if (cursorQuery != null) {
                try {
                    HashMap<String, Integer> map3 = new HashMap<>();
                    while (true) {
                        i = 1;
                        if (!cursorQuery.moveToNext()) {
                            break;
                        }
                        final String string = cursorQuery.getString(0);
                        String string2 = cursorQuery.getString(1);
                        long j = cursorQuery.getLong(2);
                        String str6 = "sms:" + Profile.phoneKey(string);
                        map3.put(str6, Integer.valueOf(((Integer) map3.getOrDefault(str6, 0)).intValue() + 1));
                        if (!map.containsKey(str6)) {
                            String str7 = (String) map2.get(Profile.phoneKey(string));
                            if (str7 != null && !str7.isEmpty()) {
                                str2 = str7;
                            } else if (string == null) {
                                str7 = "Text message";
                                str2 = str7;
                            } else {
                                str2 = string;
                            }
                            final String strTitle = str2;
                            map.put(str6, new Item(strTitle, "Text · " + snippet(string2) + (timeText(j).isEmpty() ? "" : " · " + timeText(j)), null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda28
                                @Override // java.lang.Runnable
                                public final void run() {
                                    BrowserSearchPanel.this.lambda$searchSms$24(strTitle, string);
                                }
                            }, score(strTitle, strTitle + StringUtils.SPACE + string + StringUtils.SPACE + string2, str), j));
                        }
                    }
                    for (Map.Entry entry : map3.entrySet()) {
                        if (((Integer) entry.getValue()).intValue() > i) {
                            Item item = map.get(entry.getKey());
                            if (item != null) {
                                map.put((String) entry.getKey(), new Item(item.title, item.subtitle + " · " + String.valueOf(entry.getValue()) + " matches", item.iconPackage, item.action, item.score, item.time));
                            }
                            i = 1;
                        }
                    }
                    if (cursorQuery != null) {
                        cursorQuery.close();
                        return;
                    }
                    return;
                } catch (Throwable th) {
                    if (cursorQuery == null) {
                        throw th;
                    }
                    try {
                        cursorQuery.close();
                        throw th;
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                        throw th;
                    }
                }
            }
            if (cursorQuery != null) {
                cursorQuery.close();
            }
        } catch (Exception e2) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$searchSms$24(String str, String str2) {
        this.host.openMessage(str, str2, "Text messages");
    }

    private void searchNotificationMessages(String str, Map<String, Item> map) {
        try {
            for (final NotificationFeedStore.Entry entry : NotificationFeedStore.list(this.act)) {
                if ("msg".equals(entry.category) || "email".equals(entry.category)) {
                    String str2 = entry.title + StringUtils.SPACE + entry.text + StringUtils.SPACE + entry.f11app + StringUtils.SPACE + entry.pkg;
                    if (matches(str2, str)) {
                        String str3 = "notif:" + entry.pkg + ":" + norm(entry.title);
                        if (!map.containsKey(str3)) {
                            final String str4 = (entry.title == null || entry.title.isEmpty()) ? entry.f11app : entry.title;
                            map.put(str3, new Item(str4, entry.f11app + " · " + snippet(entry.text) + (timeText(entry.time).isEmpty() ? "" : " · " + timeText(entry.time)), entry.pkg, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda1
                                @Override // java.lang.Runnable
                                public final void run() {
                                    BrowserSearchPanel.this.lambda$searchNotificationMessages$25(str4, entry);
                                }
                            }, score(str4, str2, str), entry.time));
                        }
                    }
                }
            }
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$searchNotificationMessages$25(String str, NotificationFeedStore.Entry entry) {
        this.host.openMessage(str, null, entry.f11app);
    }

    private void searchChat(int i, String str, Map<String, Item> map) {
        String strOptString;
        String strChatChannelId;
        String strDmChannelId;
        try {
            for (JSONObject jSONObject : Profile.contactList(this.act)) {
                if (i != this.generation) {
                    return;
                }
                String strOptString2 = jSONObject.optString("relayKey", "");
                String strOptString3 = jSONObject.optString("dmKey", "");
                if (!strOptString2.isEmpty() && !strOptString3.isEmpty() && (strDmChannelId = RelayIds.dmChannelId(strOptString3)) != null) {
                    addChatResult(i, str, map, strDmChannelId, strOptString3, jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed"), strOptString2, "Chat DM");
                }
            }
        } catch (Exception e) {
        }
        try {
            JSONArray jSONArrayChatChannels = Profile.chatChannels(this.act);
            for (int i2 = 0; i2 < jSONArrayChatChannels.length() && i == this.generation; i2++) {
                JSONObject jSONObjectOptJSONObject = jSONArrayChatChannels.optJSONObject(i2);
                if (jSONObjectOptJSONObject != null && (strChatChannelId = RelayIds.chatChannelId((strOptString = jSONObjectOptJSONObject.optString("key", "")))) != null) {
                    addChatResult(i, str, map, strChatChannelId, strOptString, jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, "Chat"), "", "Chat");
                }
            }
        } catch (Exception e2) {
        }
    }

    private void addChatResult(int i, String str, Map<String, Item> map, final String str2, final String str3, final String str4, final String str5, String str6) {
        String strOptString;
        long j = 0; // M2: outer-catch road leaves ts unset; 0 = no time
        String str7;
        String str8 = "";
        long jOptLong = 0;
        try {
            List<JSONObject> listHistory = ChatStore.history(this.act, str2, RelayIds.decodeKey(str3));
            int size = listHistory.size() - 1;
            while (true) {
                if (size < 0) {
                    strOptString = "";
                    break;
                }
                if ((size & 63) == 0 && i != this.generation) {
                    return;
                }
                JSONObject jSONObject = listHistory.get(size);
                strOptString = jSONObject.optString("text", "");
                if (matches(strOptString, str)) {
                    try {
                        jOptLong = jSONObject.optLong("ts", 0L);
                        break;
                    } catch (Exception e) {
                        j = 0;
                    }
                } else {
                    size--;
                }
            }
            j = jOptLong;
        } catch (Exception e2) {
            strOptString = "";
        }
        if (matches(str4, str) || !strOptString.isEmpty()) {
            if (strOptString.isEmpty()) {
                str7 = "";
            } else {
                str7 = " · " + snippet(strOptString);
            }
            if (!timeText(j).isEmpty()) {
                str8 = " · " + timeText(j);
            }
            map.put("chat:" + str2, new Item(str4, str6 + str7 + str8, null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda16
                @Override // java.lang.Runnable
                public final void run() {
                    BrowserSearchPanel.this.lambda$addChatResult$26(str2, str3, str4, str5);
                }
            }, score(str4, str4 + StringUtils.SPACE + strOptString, str), j));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addChatResult$26(String str, String str2, String str3, String str4) {
        Intent intent = new Intent(this.act, (Class<?>) ChatActivity.class);
        intent.putExtra(MainActivity.EXTRA_CHAT_CHANNEL_ID, str);
        intent.putExtra(MainActivity.EXTRA_CHAT_CHANNEL_KEY, str2);
        intent.putExtra(MainActivity.EXTRA_CHAT_NAME, str3);
        intent.putExtra(MainActivity.EXTRA_CHAT_PEER, str4);
        ChatActivity.openFloating(this.act, intent);
    }

    private static final class Root {
        final File dir;
        final String label;

        Root(String str, File file) {
            this.label = str;
            this.dir = file;
        }
    }

    private static final class FileEntry {
        final boolean dir;
        final File file;
        final String nameNorm;
        final String rootLabel;

        FileEntry(File file, String str, boolean z) {
            this.file = file;
            this.rootLabel = str;
            this.dir = z;
            this.nameNorm = BrowserSearchPanel.norm(file.getName());
        }
    }

    private synchronized List<FileEntry> fileIndex(int i) {
        boolean[] zArr;
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (this.fileIndex != null && jCurrentTimeMillis - this.fileIndexAt < 60000) {
            return this.fileIndex;
        }
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Root("Download", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)));
        arrayList.add(new Root("Documents", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)));
        arrayList.add(new Root("Pictures", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)));
        arrayList.add(new Root("DCIM", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)));
        arrayList.add(new Root("Music", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)));
        arrayList.add(new Root("Movies", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)));
        arrayList.add(new Root("Control downloads", this.act.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)));
        ArrayList arrayList2 = new ArrayList();
        HashSet hashSet = new HashSet();
        int[] iArr = {0};
        boolean[] zArr2 = {false};
        Iterator it = arrayList.iterator();
        while (true) {
            if (!it.hasNext()) {
                zArr = zArr2;
                break;
            }
            Root root = (Root) it.next();
            if (root.dir != null && root.dir.exists()) {
                zArr = zArr2;
                scanFiles(i, root, root.dir, hashSet, iArr, zArr2, arrayList2);
                if (zArr[0]) {
                    break;
                }
                zArr2 = zArr;
            }
        }
        this.fileIndex = arrayList2;
        this.fileIndexAt = jCurrentTimeMillis;
        this.fileIndexTruncated = zArr[0];
        this.fileIndexVisits = iArr[0];
        return arrayList2;
    }

    private Category searchFiles(int i, String str) {
        Category category = new Category("Files & downloads");
        if (!Environment.isExternalStorageManager()) {
            category.note = "All-files access is off — file search is limited to folders Android lets Control read.";
        }
        String strNorm = norm(str);
        String[] strArrTerms = terms(str);
        for (FileEntry fileEntry : fileIndex(i)) {
            if (i != this.generation) {
                return category;
            }
            if (matchesNorm(fileEntry.nameNorm, strArrTerms)) {
                final File file = fileEntry.file;
                category.items.add(new Item(file.getName(), fileEntry.rootLabel + " · " + file.getAbsolutePath() + (fileEntry.dir ? " · Folder" : " · " + formatBytes(file.length())), null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda22
                    @Override // java.lang.Runnable
                    public final void run() {
                        BrowserSearchPanel.this.lambda$searchFiles$27(file);
                    }
                }, scoreNorm(fileEntry.nameNorm, fileEntry.nameNorm, strNorm, strArrTerms) + (fileEntry.dir ? 0 : 5), file.lastModified()));
                strNorm = strNorm;
            }
        }
        if (this.fileIndexTruncated) {
            String str2 = "Search stopped after scanning " + this.fileIndexVisits + " files/folders — narrow the name for a complete scan.";
            if (!category.note.isEmpty()) {
                str2 = category.note + StringUtils.SPACE + str2;
            }
            category.note = str2;
        }
        sortAndCap(category, 10);
        return category;
    }

    private void scanFiles(int i, Root root, File file, Set<String> set, int[] iArr, boolean[] zArr, List<FileEntry> list) {
        File[] fileArrListFiles;
        ArrayDeque arrayDeque = new ArrayDeque();
        ArrayDeque arrayDeque2 = new ArrayDeque();
        arrayDeque.push(file);
        arrayDeque2.push(0);
        while (!arrayDeque.isEmpty()) {
            if (iArr[0] >= MAX_FILE_VISITS) {
                zArr[0] = true;
                return;
            }
            File file2 = (File) arrayDeque.pop();
            int iIntValue = ((Integer) arrayDeque2.pop()).intValue();
            iArr[0] = iArr[0] + 1;
            if (set.add(file2.getAbsolutePath())) {
                boolean zIsDirectory = file2.isDirectory();
                if (!file2.equals(root.dir)) {
                    list.add(new FileEntry(file2, root.label, zIsDirectory));
                }
                if (zIsDirectory && iIntValue < 10) {
                    try {
                        fileArrListFiles = file2.listFiles();
                    } catch (Exception e) {
                        fileArrListFiles = null;
                    }
                    if (fileArrListFiles != null) {
                        for (int length = fileArrListFiles.length - 1; length >= 0; length--) {
                            arrayDeque.push(fileArrListFiles[length]);
                            arrayDeque2.push(Integer.valueOf(iIntValue + 1));
                        }
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: openFile, reason: merged with bridge method [inline-methods] */
    public void lambda$searchFiles$27(File file) {
        if (file == null || !file.exists()) {
            Toast.makeText(this.act, "That file is no longer there.", 1).show();
            return;
        }
        if (file.isDirectory()) {
            FileManagerActivity.openFloating(this.act, file.getAbsolutePath());
            return;
        }
        if (FileKinds.isDatabase(file)) {
            Intent intent = new Intent(this.act, (Class<?>) DatabaseViewerActivity.class);
            intent.putExtra(DatabaseViewerActivity.EXTRA_PATH, file.getAbsolutePath());
            startAct(intent);
            return;
        }
        if (FileKinds.isTextLike(file)) {
            Intent intent2 = new Intent(this.act, (Class<?>) FileEditorActivity.class);
            intent2.putExtra(FileEditorActivity.EXTRA_PATH, file.getAbsolutePath());
            startAct(intent2);
            return;
        }
        Uri uriUriFor = DownloadsProvider.uriFor(this.act, file);
        String type = this.act.getContentResolver().getType(uriUriFor);
        try {
            Intent intent3 = new Intent("android.intent.action.VIEW");
            intent3.setDataAndType(uriUriFor, type);
            intent3.addFlags(1);
            startAct(intent3);
        } catch (Exception e) {
            try {
                Intent intent4 = new Intent("android.intent.action.VIEW");
                intent4.setDataAndType(uriUriFor, "*/*");
                intent4.addFlags(1);
                startAct(Intent.createChooser(intent4, "Open " + file.getName() + " with"));
            } catch (Exception e2) {
                Toast.makeText(this.act, "No app found to open that file.", 1).show();
            }
        }
    }

    private static String formatBytes(long j) {
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        if (j < FileUtils.ONE_MB) {
            return String.format(Locale.US, "%.1f KB", Double.valueOf(j / 1024.0d));
        }
        if (j < 1073741824) {
            return String.format(Locale.US, "%.1f MB", Double.valueOf(j / 1048576.0d));
        }
        return String.format(Locale.US, "%.2f GB", Double.valueOf(j / 1.073741824E9d));
    }

    private Category searchWebsites(final String str) {
        Category category = new Category("Websites");
        HashSet hashSet = new HashSet();
        final String strDirectUrl = directUrl(str);
        if (strDirectUrl != null) {
            category.items.add(new Item("Open " + str, strDirectUrl, null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda17
                @Override // java.lang.Runnable
                public final void run() {
                    BrowserSearchPanel.this.lambda$searchWebsites$28(strDirectUrl, str);
                }
            }, 100, 0L));
            hashSet.add(strDirectUrl);
        }
        try {
            JSONArray jSONArrayBookmarks = Profile.bookmarks(this.act);
            for (int i = 0; i < jSONArrayBookmarks.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArrayBookmarks.optJSONObject(i);
                if (jSONObjectOptJSONObject != null) {
                    final String strOptString = jSONObjectOptJSONObject.optString("url", "");
                    String strOptString2 = jSONObjectOptJSONObject.optString("title", strOptString);
                    if (!strOptString.isEmpty() && !hashSet.contains(strOptString) && matches(strOptString2 + StringUtils.SPACE + strOptString, str)) {
                        hashSet.add(strOptString);
                        category.items.add(new Item(strOptString2, "Bookmark · " + strOptString, null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda18
                            @Override // java.lang.Runnable
                            public final void run() {
                                BrowserSearchPanel.this.lambda$searchWebsites$29(strOptString, str);
                            }
                        }, score(strOptString2, strOptString2 + StringUtils.SPACE + strOptString, str), 0L));
                    }
                }
            }
        } catch (Exception e) {
        }
        try {
            for (String[] strArr : this.host.webHistory()) {
                if (strArr != null && strArr.length >= 2) {
                    String str2 = (strArr[0] == null || strArr[0].isEmpty()) ? strArr[1] : strArr[0];
                    final String str3 = strArr[1];
                    if (str3 != null && !str3.isEmpty() && !hashSet.contains(str3) && matches(str2 + StringUtils.SPACE + str3, str)) {
                        hashSet.add(str3);
                        category.items.add(new Item(str2, "History · " + str3, null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda19
                            @Override // java.lang.Runnable
                            public final void run() {
                                BrowserSearchPanel.this.lambda$searchWebsites$30(str3, str);
                            }
                        }, score(str2, str2 + StringUtils.SPACE + str3, str), 0L));
                    }
                }
            }
        } catch (Exception e2) {
        }
        final String strBrowserHomepage = Profile.browserHomepage(this.act);
        if (matches("homepage " + strBrowserHomepage, str) && !hashSet.contains(strBrowserHomepage)) {
            category.items.add(new Item("Homepage", strBrowserHomepage, null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda20
                @Override // java.lang.Runnable
                public final void run() {
                    BrowserSearchPanel.this.lambda$searchWebsites$31(strBrowserHomepage, str);
                }
            }, 40, 0L));
        }
        category.items.add(new Item("Search the web for “" + str + "”", "DuckDuckGo", null, new Runnable() { // from class: app.control.launcher.BrowserSearchPanel$$ExternalSyntheticLambda21
            @Override // java.lang.Runnable
            public final void run() {
                BrowserSearchPanel.this.lambda$searchWebsites$32(str);
            }
        }, 10, 0L));
        sortAndCap(category, 8);
        return category;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$searchWebsites$28(String str, String str2) {
        this.host.openWeb(str, str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$searchWebsites$29(String str, String str2) {
        this.host.openWeb(str, str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$searchWebsites$30(String str, String str2) {
        this.host.openWeb(str, str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$searchWebsites$31(String str, String str2) {
        this.host.openWeb(str, str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$searchWebsites$32(String str) {
        this.host.openWeb(webSearchUrl(str), str);
    }

    private static String webSearchUrl(String str) {
        return "https://duckduckgo.com/?q=" + Uri.encode(str);
    }

    private static String directUrl(String str) {
        String strTrim = str == null ? "" : str.trim();
        if (strTrim.isEmpty() || strTrim.contains(StringUtils.SPACE)) {
            return null;
        }
        if (strTrim.startsWith("http://") || strTrim.startsWith("https://")) {
            return strTrim;
        }
        String str2 = strTrim.split("[/?#]", 2)[0];
        if (!str2.contains(".")) {
            return null;
        }
        String[] strArrSplit = str2.split("\\.");
        if (strArrSplit.length < 2) {
            return null;
        }
        for (String str3 : strArrSplit) {
            if (str3.isEmpty() || !str3.matches("[A-Za-z0-9-]+")) {
                return null;
            }
        }
        String str4 = strArrSplit[strArrSplit.length - 1];
        if (str4.length() < 2 || !str4.matches("[A-Za-z]+")) {
            return null;
        }
        return "https://" + strTrim;
    }
}
