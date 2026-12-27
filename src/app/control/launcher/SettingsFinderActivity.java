/* M1 provenance: exact-patch-java. Verbatim from patches/src/SettingsFinderActivity.java. Baseline 3.294/499. */
package app.control.launcher;

/**
 * 3.289 (Tim): Settings creates its own
 * Recent entry, distinct from Finder, even
 * though Settings lives in the Finder frame.
 * An activity-alias cannot do that (alias
 * launchMode/taskAffinity are ignored; it
 * would share the Finder task), so Settings
 * is a real activity subclassing the Finder
 * host with its own taskAffinity
 * (app.control.launcher.settingsfinder),
 * singleTask, label Settings. The intent
 * carries finder_embed=Settings so the
 * Finder frame opens with Settings
 * selected; relaunch brings this task
 * front. Finder static tab state is shared
 * process-wide (known ceiling): opening
 * Settings selects the Settings tab in the
 * shared frame state, and returning to the
 * Finder task re-applies its tab on resume
 * only when an explicit tab extra arrives.
 */
public class SettingsFinderActivity
        extends FileManagerActivity {
}
