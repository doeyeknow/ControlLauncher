/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

public final class EnergyPolicy {
    public static final int LOW_BATTERY_PCT = 30;
    public static final int MAX_PER_PASS = 5;
    public static final long PASS_INTERVAL_MS = 900000;
    public static final long RECENT_USE_MS = 1800000;
    public static final long SCREEN_OFF_IDLE_MS = 7200000;

    private EnergyPolicy() {
    }

    public static final class Candidate {
        public final boolean favorite;
        public final long foregroundMs24h;
        public final boolean foregroundNow;
        public final long idleMs;
        public final boolean ownPackage;
        public final String pkg;
        public final boolean systemApp;

        public Candidate(String str, long j, long j2, boolean z, boolean z2, boolean z3, boolean z4) {
            this.pkg = str;
            this.idleMs = j;
            this.foregroundMs24h = j2;
            this.favorite = z;
            this.foregroundNow = z2;
            this.systemApp = z3;
            this.ownPackage = z4;
        }
    }

    public static List<String> chooseStops(List<Candidate> list, int i, boolean z, boolean z2) {
        ArrayList arrayList = new ArrayList();
        if (z) {
            return arrayList;
        }
        boolean z3 = i >= 0 && i <= 30;
        if (!z2 && !z3) {
            return arrayList;
        }
        long j = z3 ? RECENT_USE_MS : SCREEN_OFF_IDLE_MS;
        ArrayList arrayList2 = new ArrayList();
        for (Candidate candidate : list) {
            if (!candidate.ownPackage && !candidate.foregroundNow && !candidate.favorite && candidate.idleMs >= j) {
                arrayList2.add(candidate);
            }
        }
        arrayList2.sort(new Comparator() { // from class: app.control.launcher.EnergyPolicy$$ExternalSyntheticLambda0
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return EnergyPolicy.lambda$chooseStops$0((EnergyPolicy.Candidate) obj, (EnergyPolicy.Candidate) obj2);
            }
        });
        Iterator it = arrayList2.iterator();
        while (it.hasNext()) {
            arrayList.add(((Candidate) it.next()).pkg);
            if (arrayList.size() >= 5) {
                break;
            }
        }
        return arrayList;
    }

    static /* synthetic */ int lambda$chooseStops$0(Candidate candidate, Candidate candidate2) {
        int iCompare = Long.compare(candidate2.idleMs, candidate.idleMs);
        if (iCompare != 0) {
            return iCompare;
        }
        return Long.compare(candidate2.foregroundMs24h, candidate.foregroundMs24h);
    }

    public static int pollScale(int i, boolean z) {
        if (z || i < 0) {
            return 1;
        }
        if (i <= 10) {
            return 8;
        }
        if (i <= 20) {
            return 4;
        }
        return i <= 35 ? 2 : 1;
    }
}
