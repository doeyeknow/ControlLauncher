/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TouchDeviceProbe {
    private static final Pattern ADD = Pattern.compile("^add device \\d+:\\s+(\\S+)");
    private static final Pattern NAME = Pattern.compile("^\\s*name:\\s+\"(.*)\"");
    private static final Pattern AXIS = Pattern.compile("([0-9a-fA-F]{4})\\s*:\\s*value\\s+(-?\\d+)\\s*,\\s*min\\s+(-?\\d+)\\s*,\\s*max\\s+(-?\\d+)");
    private static final Pattern KEY_LINE = Pattern.compile("EV_KEY\\s*\\(0001\\)\\s*:(.*)");

    public static final class Device {
        public final int maxX;
        public final int maxY;
        public final int minX;
        public final int minY;
        public final boolean multiTouch;
        public final String name;
        public final String path;

        public Device(String str, String str2, boolean z, int i, int i2, int i3, int i4) {
            this.path = str;
            this.name = str2;
            this.multiTouch = z;
            this.minX = i;
            this.maxX = i2;
            this.minY = i3;
            this.maxY = i4;
        }
    }

    private TouchDeviceProbe() {
    }

    public static List<Device> parse(String str) {
        ArrayList arrayList = new ArrayList();
        if (str == null) {
            return arrayList;
        }
        Builder builder = null;
        for (String str2 : str.split("\\n")) {
            String strTrim = str2.trim();
            Matcher matcher = ADD.matcher(strTrim);
            if (matcher.find()) {
                if (builder != null) {
                    builder.finish(arrayList);
                }
                builder = new Builder(matcher.group(1));
            } else if (builder != null) {
                Matcher matcher2 = NAME.matcher(strTrim);
                if (matcher2.find()) {
                    builder.name = matcher2.group(1);
                } else {
                    Matcher matcher3 = AXIS.matcher(strTrim);
                    if (matcher3.find()) {
                        try {
                            try {
                                builder.axis(Integer.parseInt(matcher3.group(1), 16), Integer.parseInt(matcher3.group(3)), Integer.parseInt(matcher3.group(4)));
                            } catch (Exception e) {
                            }
                        } catch (Exception e2) {
                        }
                    } else {
                        Matcher matcher4 = KEY_LINE.matcher(strTrim);
                        if (matcher4.find()) {
                            for (String str3 : matcher4.group(1).trim().split("\\s+")) {
                                if ("014a".equalsIgnoreCase(str3)) {
                                    builder.btnTouch = true;
                                }
                            }
                        }
                    }
                }
            }
        }
        if (builder != null) {
            builder.finish(arrayList);
        }
        return arrayList;
    }

    public static Device pick(List<Device> list) {
        Device device = null;
        int i = -1;
        for (Device device2 : list) {
            int i2 = 0;
            int i3 = device2.multiTouch ? 2 : 0;
            if (device2.name != null && device2.name.toLowerCase().contains("touch")) {
                i2 = 1;
            }
            int i4 = i3 + i2;
            if (i4 > i) {
                device = device2;
                i = i4;
            }
        }
        return device;
    }

    private static final class Builder {
        boolean btnTouch;
        boolean hasMtX;
        boolean hasMtY;
        boolean hasStX;
        boolean hasStY;
        boolean hasTracking;
        int mtMaxX;
        int mtMaxY;
        int mtMinX;
        int mtMinY;
        String name = "";
        final String path;
        int stMaxX;
        int stMaxY;
        int stMinX;
        int stMinY;

        Builder(String str) {
            this.path = str;
        }

        void axis(int i, int i2, int i3) {
            switch (i) {
                case 0:
                    this.hasStX = true;
                    this.stMinX = i2;
                    this.stMaxX = i3;
                    break;
                case 1:
                    this.hasStY = true;
                    this.stMinY = i2;
                    this.stMaxY = i3;
                    break;
                case 53:
                    this.hasMtX = true;
                    this.mtMinX = i2;
                    this.mtMaxX = i3;
                    break;
                case 54:
                    this.hasMtY = true;
                    this.mtMinY = i2;
                    this.mtMaxY = i3;
                    break;
                case 57:
                    this.hasTracking = true;
                    break;
            }
        }

        void finish(List<Device> list) {
            if (this.path == null || !this.path.startsWith("/dev/input/event")) {
                return;
            }
            if (this.hasMtX && this.hasMtY && this.hasTracking && this.mtMaxX > this.mtMinX && this.mtMaxY > this.mtMinY) {
                list.add(new Device(this.path, this.name, true, this.mtMinX, this.mtMaxX, this.mtMinY, this.mtMaxY));
                return;
            }
            if (this.hasStX && this.hasStY && this.btnTouch && this.stMaxX > this.stMinX && this.stMaxY > this.stMinY) {
                list.add(new Device(this.path, this.name, false, this.stMinX, this.stMaxX, this.stMinY, this.stMaxY));
            }
        }
    }
}
