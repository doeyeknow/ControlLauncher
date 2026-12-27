/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.Toast;
import app.control.launcher.moduleapi.ControlModule;
import app.control.launcher.moduleapi.ModuleApi;
import dalvik.system.DexClassLoader;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CodeModuleHost {
    private static final Map<String, Loaded> LOADED = new LinkedHashMap();
    private static final String PREFS = "code-modules";
    private static boolean loadAttempted;

    private CodeModuleHost() {
    }

    public static final class SettingsEntry {
        public final boolean initialValue;
        public final boolean isSwitch;
        public final String moduleId;
        public final ModuleApi.SwitchListener switchListener;
        public final Runnable tapAction;
        public final String title;

        SettingsEntry(String str, String str2, boolean z, boolean z2, ModuleApi.SwitchListener switchListener, Runnable runnable) {
            this.moduleId = str;
            this.title = str2;
            this.isSwitch = z;
            this.initialValue = z2;
            this.switchListener = switchListener;
            this.tapAction = runnable;
        }
    }

    private static final class Loaded {
        final CodeModuleVerify.Manifest manifest;
        final ControlModule module;
        final List<SettingsEntry> settings = new ArrayList();
        final List<ModuleApi.HomeSectionFactory> homeSections = new ArrayList();

        Loaded(CodeModuleVerify.Manifest manifest, ControlModule controlModule) {
            this.manifest = manifest;
            this.module = controlModule;
        }
    }

    private static File dirFor(Context context, String str) {
        return new File(new File(context.getFilesDir(), "modules-code"), str == null ? "" : str.replaceAll("[^A-Za-z0-9._-]", "_"));
    }

    public static boolean isInstalled(Context context, String str) {
        try {
            File fileDirFor = dirFor(context, str);
            return new File(fileDirFor, "module.json").isFile() && new File(fileDirFor, "classes.dex").isFile();
        } catch (Throwable th) {
            return false;
        }
    }

    public static String installedVersion(Context context, String str) {
        CodeModuleVerify.Manifest manifest;
        try {
            File file = new File(dirFor(context, str), "module.json");
            if (file.isFile() && (manifest = CodeModuleVerify.parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8))) != null) {
                return manifest.version;
            }
            return "";
        } catch (Throwable th) {
            return "";
        }
    }

    public static String installVerified(Context context, String str, byte[] bArr) {
        try {
            CodeModuleVerify.Manifest manifest = CodeModuleVerify.parse(str);
            if (manifest == null) {
                return "this code module's manifest is not valid and it was not installed";
            }
            if (!CodeModuleVerify.verify(manifest, bArr)) {
                OwnLog.log(context, "CodeModules", "refused unsigned/bad-signature module " + manifest.id);
                return "this code module is not signed by Control and was not installed";
            }
            File fileDirFor = dirFor(context, manifest.id);
            if (!fileDirFor.exists()) {
                fileDirFor.mkdirs();
            }
            File file = new File(fileDirFor, "classes.dex");
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            try {
                fileOutputStream.write(bArr);
                fileOutputStream.close();
                file.setReadOnly();
                FileOutputStream fileOutputStream2 = new FileOutputStream(new File(fileDirFor, "module.json"));
                try {
                    fileOutputStream2.write(str.getBytes(StandardCharsets.UTF_8));
                    fileOutputStream2.close();
                    String strLoadOne = loadOne(context, manifest, file);
                    if (!strLoadOne.isEmpty()) {
                        return strLoadOne;
                    }
                    prefs(context).edit().putBoolean("installed_" + manifest.id, true).apply();
                    return "";
                } catch (Throwable th) {
                    try {
                        fileOutputStream2.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Throwable th3) {
                try {
                    fileOutputStream.close();
                } catch (Throwable th4) {
                    th3.addSuppressed(th4);
                }
                throw th3;
            }
        } catch (Throwable th5) {
            OwnLog.log(context, "CodeModules", "install failed: " + String.valueOf(th5));
            return "this code module could not be installed";
        }
    }

    public static void loadAll(Context context) {
        CodeModuleVerify.Manifest manifest;
        try {
            if (loadAttempted) {
                return;
            }
            loadAttempted = true;
            File[] fileArrListFiles = new File(context.getFilesDir(), "modules-code").listFiles();
            if (fileArrListFiles == null) {
                return;
            }
            for (File file : fileArrListFiles) {
                try {
                    if (file.isDirectory()) {
                        File file2 = new File(file, "module.json");
                        File file3 = new File(file, "classes.dex");
                        if (file2.isFile() && file3.isFile() && (manifest = CodeModuleVerify.parse(new String(Files.readAllBytes(file2.toPath()), StandardCharsets.UTF_8))) != null) {
                            if (!CodeModuleVerify.verify(manifest, Files.readAllBytes(file3.toPath()))) {
                                OwnLog.log(context, "CodeModules", "skipped unverifiable module " + manifest.id);
                            } else {
                                loadOne(context, manifest, file3);
                            }
                        }
                    }
                } catch (Throwable th) {
                    OwnLog.log(context, "CodeModules", "load skipped: " + String.valueOf(th));
                }
            }
        } catch (Throwable th2) {
            try {
                OwnLog.log(context, "CodeModules", "loadAll failed: " + String.valueOf(th2));
            } catch (Throwable th3) {
            }
        }
    }

    private static String loadOne(Context context, CodeModuleVerify.Manifest manifest, File file) {
        try {
            File file2 = new File(context.getCodeCacheDir(), "modules-code/" + manifest.id);
            if (!file2.exists()) {
                file2.mkdirs();
            }
            Object objNewInstance = new DexClassLoader(file.getAbsolutePath(), file2.getAbsolutePath(), null, CodeModuleHost.class.getClassLoader()).loadClass(manifest.entryClass).getDeclaredConstructor(new Class[0]).newInstance(new Object[0]);
            if (!(objNewInstance instanceof ControlModule)) {
                OwnLog.log(context, "CodeModules", manifest.id + " entry class is not a ControlModule");
                return "this code module could not be loaded and was not installed";
            }
            Loaded loaded = new Loaded(manifest, (ControlModule) objNewInstance);
            ApiImpl apiImpl = new ApiImpl(context, loaded);
            synchronized (LOADED) {
                LOADED.put(manifest.id, loaded);
            }
            try {
                if (!prefs(context).getBoolean("installed_" + manifest.id, false)) {
                    loaded.module.onInstall(apiImpl);
                }
                loaded.module.onEnable(apiImpl);
                return "";
            } catch (Throwable th) {
                OwnLog.log(context, "CodeModules", manifest.id + " enable failed: " + String.valueOf(th));
                synchronized (LOADED) {
                    LOADED.remove(manifest.id);
                    return "this code module failed to start and was not installed";
                }
            }
        } catch (Throwable th2) {
            OwnLog.log(context, "CodeModules", manifest.id + " load failed: " + String.valueOf(th2));
            return "this code module could not be loaded and was not installed";
        }
    }

    public static void remove(Context context, String str) {
        Loaded loadedRemove;
        try {
            synchronized (LOADED) {
                loadedRemove = LOADED.remove(str);
            }
            if (loadedRemove != null) {
                try {
                    loadedRemove.module.onDisable(new ApiImpl(context, loadedRemove));
                } catch (Throwable th) {
                    OwnLog.log(context, "CodeModules", str + " disable failed: " + String.valueOf(th));
                }
            }
            File fileDirFor = dirFor(context, str);
            File[] fileArrListFiles = fileDirFor.listFiles();
            if (fileArrListFiles != null) {
                for (File file : fileArrListFiles) {
                    try {
                        file.setWritable(true);
                        file.delete();
                    } catch (Throwable th2) {
                    }
                }
            }
            fileDirFor.delete();
            prefs(context).edit().remove("installed_" + str).apply();
        } catch (Throwable th3) {
            try {
                OwnLog.log(context, "CodeModules", "remove failed: " + String.valueOf(th3));
            } catch (Throwable th4) {
            }
        }
    }

    public static List<SettingsEntry> settingsEntries(Context context) {
        ArrayList arrayList = new ArrayList();
        try {
            loadAll(context);
            synchronized (LOADED) {
                Iterator<Loaded> it = LOADED.values().iterator();
                while (it.hasNext()) {
                    arrayList.addAll(it.next().settings);
                }
            }
        } catch (Throwable th) {
        }
        return arrayList;
    }

    public static List<View> homeSectionViews(Context context) {
        ArrayList arrayList = new ArrayList();
        try {
            loadAll(context);
            ArrayList arrayList2 = new ArrayList();
            synchronized (LOADED) {
                Iterator<Loaded> it = LOADED.values().iterator();
                while (it.hasNext()) {
                    arrayList2.addAll(it.next().homeSections);
                }
            }
            Iterator it2 = arrayList2.iterator();
            while (it2.hasNext()) {
                try {
                    View viewCreate = ((ModuleApi.HomeSectionFactory) it2.next()).create(context);
                    if (viewCreate != null) {
                        arrayList.add(viewCreate);
                    }
                } catch (Throwable th) {
                    OwnLog.log(context, "CodeModules", "home section failed: " + String.valueOf(th));
                }
            }
        } catch (Throwable th2) {
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    private static final class ApiImpl implements ModuleApi {

        /* JADX INFO: renamed from: app, reason: collision with root package name */
        private final Context f8app;
        private final Loaded loaded;

        ApiImpl(Context context, Loaded loaded) {
            this.f8app = context.getApplicationContext();
            this.loaded = loaded;
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public int apiVersion() {
            return 1;
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public String moduleId() {
            return this.loaded.manifest.id;
        }

        private boolean cap(String str) {
            return this.loaded.manifest.hasCapability(str);
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public void registerSettingsSwitch(String str, boolean z, ModuleApi.SwitchListener switchListener) {
            try {
                if (cap("settings") && str != null && switchListener != null) {
                    this.loaded.settings.add(new SettingsEntry(this.loaded.manifest.id, str, true, z, switchListener, null));
                }
            } catch (Throwable th) {
            }
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public void registerSettingsRow(String str, Runnable runnable) {
            try {
                if (cap("settings") && str != null && runnable != null) {
                    this.loaded.settings.add(new SettingsEntry(this.loaded.manifest.id, str, false, false, null, runnable));
                }
            } catch (Throwable th) {
            }
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public void addHomeSection(ModuleApi.HomeSectionFactory homeSectionFactory) {
            try {
                if (cap("home") && homeSectionFactory != null) {
                    this.loaded.homeSections.add(homeSectionFactory);
                }
            } catch (Throwable th) {
            }
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public String getPref(String str, String str2) {
            try {
                if (!cap("prefs")) {
                    return str2;
                }
                return CodeModuleHost.prefs(this.f8app).getString(this.loaded.manifest.id + ":" + str, str2);
            } catch (Throwable th) {
                return str2;
            }
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public void putPref(String str, String str2) {
            try {
                if (cap("prefs")) {
                    CodeModuleHost.prefs(this.f8app).edit().putString(this.loaded.manifest.id + ":" + str, str2).apply();
                }
            } catch (Throwable th) {
            }
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public boolean getBool(String str, boolean z) {
            try {
                if (!cap("prefs")) {
                    return z;
                }
                return CodeModuleHost.prefs(this.f8app).getBoolean(this.loaded.manifest.id + ":" + str, z);
            } catch (Throwable th) {
                return z;
            }
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public void putBool(String str, boolean z) {
            try {
                if (cap("prefs")) {
                    CodeModuleHost.prefs(this.f8app).edit().putBoolean(this.loaded.manifest.id + ":" + str, z).apply();
                }
            } catch (Throwable th) {
            }
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public void toast(String str) {
            try {
                if (cap("toast") && str != null) {
                    Toast.makeText(this.f8app, str, 0).show();
                }
            } catch (Throwable th) {
            }
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public void openUrl(String str) {
            try {
                if (cap("browser") && str != null && str.startsWith("https://")) {
                    MainActivity.openBrowserUrl(str);
                }
            } catch (Throwable th) {
            }
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Code duplicated, block: B:8:0x0014  */
        @Override // app.control.launcher.moduleapi.ModuleApi
        public int themeColor(String str) {
            try {
                if (cap("theme") && str != null) {
                    switch (str) {
                        case "bg":
                            return Ui.BG;
                        case "panel":
                            return Ui.PANEL;
                        case "surface":
                            return Ui.SURFACE;
                        case "dim":
                            return Ui.DIM;
                        case "accent":
                            return Ui.ACCENT;
                        case "line":
                            return Ui.LINE;
                        case "signal":
                            return Ui.SIGNAL;
                        default:
                            return Ui.TEXT;
                    }
                }
                return Ui.TEXT;
            } catch (Throwable th) {
                return Ui.TEXT;
            }
        }

        @Override // app.control.launcher.moduleapi.ModuleApi
        public void refreshHome() {
            try {
                MainActivity.refreshHomeSections(this.f8app);
            } catch (Throwable th) {
            }
        }
    }
}
