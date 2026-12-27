/* M1 provenance: exact-patch-java. Verbatim from patches/src/ArchiveAdvance.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.view.View;
import android.widget.Toast;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

/**
 * Advance-after-archive for the messages views (new in
 * 3.150, Tim's bug report: "in the messages view, it doesn't
 * move to the next message after archiving the message in
 * view").
 *
 * Both surfaces archive the in-view conversation through the
 * archive-seen cleanup flow and, when it emptied, dropped
 * back to the list instead of moving on:
 * - FinderMessagesActivity.archiveSeen set openThread=null.
 * - MessagesPage.archiveMessages called closeFolder().
 * The smali hooks call finderAdvance / messagesAdvance at
 * exactly those points. The next conversation in the same
 * list order the user sees (threads / allFolders) with
 * unarchived messages opens; archiving the last one goes to
 * the previous remaining; none remaining returns to the list
 * with an "All caught up" toast.
 *
 * This is the auto-archive-after-5s path — the only archive
 * of the in-view item either surface has — and advancing is
 * what that cleanup setting promises (work through the
 * inbox), so the advance applies there. It only fires when
 * the open conversation has fully emptied, never mid-read
 * of a conversation that still has unarchived messages.
 * Undo (Finder) returns to the restored conversation.
 */
public final class ArchiveAdvance {

    private static final WeakHashMap<Object, Object>
            LAST_ARCHIVED = new WeakHashMap<>();

    private ArchiveAdvance() {}

    /** Pure next-item selection, harness-tested. */
    public static int nextIndex(List<Boolean> eligible,
                                int current) {
        return ArchiveOrder.nextIndex(eligible, current);
    }

    // ---- FinderMessagesActivity ----

    public static void finderAdvance(Activity activity) {
        try {
            Object openThread = get(activity, "openThread");
            List<?> threads =
                    (List<?>) get(activity, "threads");
            if (openThread != null) {
                LAST_ARCHIVED.put(activity, openThread);
            }
            List<Boolean> eligible = new ArrayList<>();
            int current = -1;
            for (int i = 0; i < threads.size(); i++) {
                Object thread = threads.get(i);
                if (thread == openThread) current = i;
                eligible.add(activeCount(thread) > 0);
            }
            int next = nextIndex(eligible, current);
            if (next >= 0) {
                set(activity, "openThread", threads.get(next));
                set(activity, "openMsg", null);
            } else {
                set(activity, "openThread", null);
                set(activity, "openMsg", null);
                Toast.makeText(activity,
                        "All caught up — no unarchived "
                                + "conversations left",
                        Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable e) {
            // Fall back to the old behavior rather than crash
            // the messages view.
            try {
                set(activity, "openThread", null);
                set(activity, "openMsg", null);
            } catch (Throwable ignored) {
            }
        }
    }

    /** After undoArchive's render: return to restored thread. */
    public static void finderUndoReturn(Activity activity) {
        try {
            Object restored = LAST_ARCHIVED.remove(activity);
            if (restored != null && activeCount(restored) > 0) {
                set(activity, "openThread", restored);
                set(activity, "openMsg", null);
                Method render = activity.getClass()
                        .getDeclaredMethod("render");
                render.setAccessible(true);
                render.invoke(activity);
            }
        } catch (Throwable ignored) {
            // Undo itself already succeeded; staying put is
            // the old behavior.
        }
    }

    private static int activeCount(Object thread)
            throws Exception {
        Method method = thread.getClass()
                .getDeclaredMethod("activeCount");
        method.setAccessible(true);
        return ((Integer) method.invoke(thread)).intValue();
    }

    // ---- MessagesPage ----

    public static void messagesAdvance(View page) {
        try {
            Object opened = get(page, "openedFolder");
            List<?> folders =
                    (List<?>) get(page, "allFolders");
            List<Boolean> eligible = new ArrayList<>();
            int current = -1;
            for (int i = 0; i < folders.size(); i++) {
                Object folder = folders.get(i);
                if (folder == opened) current = i;
                eligible.add(folderEligible(page, folder));
            }
            int next = nextIndex(eligible, current);
            if (next >= 0) {
                Method open = page.getClass().getDeclaredMethod(
                        "lambda$showThreadOptions$10",
                        folders.get(next).getClass());
                open.setAccessible(true);
                open.invoke(page, folders.get(next));
            } else {
                Method close = page.getClass()
                        .getDeclaredMethod("closeFolder");
                close.setAccessible(true);
                close.invoke(page);
                Toast.makeText(page.getContext(),
                        "All caught up — no unarchived "
                                + "conversations left",
                        Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable e) {
            try {
                Method close = page.getClass()
                        .getDeclaredMethod("closeFolder");
                close.setAccessible(true);
                close.invoke(page);
            } catch (Throwable ignored) {
            }
        }
    }

    private static boolean folderEligible(View page,
                                          Object folder)
            throws Exception {
        if (boolField(folder, "archivedFolder")
                || boolField(folder, "permissionFolder")) {
            return false;
        }
        Method isUtility = page.getClass().getDeclaredMethod(
                "isUtility", folder.getClass());
        isUtility.setAccessible(true);
        if (Boolean.TRUE.equals(
                isUtility.invoke(page, folder))) {
            return false;
        }
        if (boolField(folder, "chatFolder")) return true;
        List<?> threadDesc =
                (List<?>) get(folder, "threadDesc");
        return threadDesc != null && !threadDesc.isEmpty();
    }

    // ---- reflection plumbing ----

    private static Object get(Object target, String name)
            throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void set(Object target, String name,
                            Object value) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static boolean boolField(Object target, String name)
            throws Exception {
        Object value = get(target, name);
        return value instanceof Boolean
                && ((Boolean) value).booleanValue();
    }

    private static Field findField(Class<?> type, String name)
            throws Exception {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

}
