/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher.moduleapi;

public interface ControlModule {
    void onDisable(ModuleApi moduleApi);

    void onEnable(ModuleApi moduleApi);

    void onInstall(ModuleApi moduleApi);
}
