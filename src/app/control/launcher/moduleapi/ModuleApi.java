/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher.moduleapi;

import android.content.Context;
import android.view.View;

public interface ModuleApi {
    public static final int API_VERSION = 1;

    public interface HomeSectionFactory {
        View create(Context context);
    }

    public interface SwitchListener {
        void onChanged(boolean z);
    }

    void addHomeSection(HomeSectionFactory homeSectionFactory);

    int apiVersion();

    boolean getBool(String str, boolean z);

    String getPref(String str, String str2);

    String moduleId();

    void openUrl(String str);

    void putBool(String str, boolean z);

    void putPref(String str, String str2);

    void refreshHome();

    void registerSettingsRow(String str, Runnable runnable);

    void registerSettingsSwitch(String str, boolean z, SwitchListener switchListener);

    int themeColor(String str);

    void toast(String str);
}
