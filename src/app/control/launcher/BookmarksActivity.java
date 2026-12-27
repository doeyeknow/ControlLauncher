/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public class BookmarksActivity extends ThemedActivity {
    private BookmarkAdapter adapter;
    private final List<JSONObject> items = new ArrayList();

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 16.0f));
        setContentView(linearLayoutColumn);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Bookmarks"));
        linearLayoutColumn.addView(Ui.body(this, "Tap to open. Long-press to remove."));
        ListView listView = new ListView(this);
        listView.setDivider(null);
        this.adapter = new BookmarkAdapter();
        listView.setAdapter((ListAdapter) this.adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.BookmarksActivity$$ExternalSyntheticLambda0
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                BookmarksActivity.this.lambda$onCreate$0(adapterView, view, i, j);
            }
        });
        listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() { // from class: app.control.launcher.BookmarksActivity$$ExternalSyntheticLambda1
            @Override // android.widget.AdapterView.OnItemLongClickListener
            public final boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
                return BookmarksActivity.this.lambda$onCreate$1(adapterView, view, i, j);
            }
        });
        linearLayoutColumn.addView(listView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        reload();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(AdapterView adapterView, View view, int i, long j) {
        String strOptString = this.items.get(i).optString("url");
        Intent intent = new Intent(this, (Class<?>) BrowserActivity.class);
        intent.setAction("android.intent.action.VIEW");
        intent.setData(Uri.parse(strOptString));
        startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$onCreate$1(AdapterView adapterView, View view, int i, long j) {
        Profile.removeBookmark(this, this.items.get(i).optString("url"));
        reload();
        Toast.makeText(this, "Removed", 0).show();
        return true;
    }

    private void reload() {
        this.items.clear();
        JSONArray jSONArrayBookmarks = Profile.bookmarks(this);
        for (int i = 0; i < jSONArrayBookmarks.length(); i++) {
            this.items.add(jSONArrayBookmarks.optJSONObject(i));
        }
        this.adapter.notifyDataSetChanged();
    }

    private class BookmarkAdapter extends BaseAdapter {
        private BookmarkAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return Math.max(1, BookmarksActivity.this.items.size());
        }

        @Override // android.widget.Adapter
        public Object getItem(int i) {
            return BookmarksActivity.this.items.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public View getView(int i, View view, ViewGroup viewGroup) {
            if (BookmarksActivity.this.items.isEmpty()) {
                return Ui.body(BookmarksActivity.this, "No bookmarks yet. In the browser: ⋮ → Bookmark this page.");
            }
            JSONObject jSONObject = (JSONObject) BookmarksActivity.this.items.get(i);
            LinearLayout linearLayout = new LinearLayout(BookmarksActivity.this);
            linearLayout.setOrientation(1);
            linearLayout.setPadding(0, Ui.dp(BookmarksActivity.this, 10.0f), 0, Ui.dp(BookmarksActivity.this, 10.0f));
            linearLayout.addView(Ui.text(BookmarksActivity.this, jSONObject.optString("title", "Page"), 16.0f, Ui.TEXT));
            TextView textViewText = Ui.text(BookmarksActivity.this, jSONObject.optString("url", ""), 13.0f, Ui.DIM);
            textViewText.setMaxLines(1);
            linearLayout.addView(textViewText);
            return linearLayout;
        }
    }
}
