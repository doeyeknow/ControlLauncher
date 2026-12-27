/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.lang3.StringUtils;

final class SensorServiceDump {
    int otherLineCount;
    private static final Pattern SENSOR_HEADER = Pattern.compile("^(0x[0-9a-fA-F]+)\\)\\s+(.*?)\\s*\\|\\s*(.*?)\\s*\\|\\s*ver:\\s*([^|]+?)\\s*\\|\\s*type:\\s*(\\S+?)\\((-?\\d+)\\)\\s*\\|\\s*perm:\\s*([^|]+?)\\s*\\|\\s*flags:\\s*(\\S+)\\s*$");
    private static final Pattern DEVICE_ACTIVE = Pattern.compile("^(0x[0-9a-fA-F]+)\\)\\s+active-count\\s*=\\s*(\\d+);\\s*sampling_period\\(ms\\)\\s*=\\s*\\{([^}]*)\\},\\s*selected\\s*=\\s*([^;]+);\\s*batching_period\\(ms\\)\\s*=\\s*\\{([^}]*)\\},\\s*selected\\s*=\\s*(.+)$");
    private static final Pattern KEY_VALUE = Pattern.compile("(maxRange|range|resolution|power|maxDelay|minDelay|minRate|maxRate)\\s*=\\s*([^|,\\s]+(?:\\s*mA)?)");
    private static final Pattern FUSION = Pattern.compile("^(.+?)\\s+(enabled|disabled)\\s*\\((\\d+) clients?\\),\\s*gyro-rate=\\s*([^,]+),\\s*q=<\\s*([^>]*)>\\s*\\([^)]*\\),\\s*b=<\\s*([^>]*)>\\s*$");
    private static final Pattern RECENT_HEADER = Pattern.compile("^(.+): last (\\d+) events$");
    private static final Pattern RECENT_EVENT = Pattern.compile("^(\\d+)\\s+\\(ts=([^,]+),\\s*wall=([^)]+)\\)\\s*(.*)$");
    private static final Pattern ACTIVE_SENSOR = Pattern.compile("(.+?)\\s+\\(handle=(0x[0-9a-fA-F]+),\\s*connections=(\\d+)\\)");
    private static final Pattern CLIENT_HEADER = Pattern.compile("^(.*?)\\s*\\|\\s*WakeLockRefCount\\s+(\\d+)\\s*\\|\\s*uid\\s+(\\d+)\\s*\\|\\s*cache size\\s+(\\d+)\\s*\\|\\s*max cache size\\s+(\\d+)\\s*$");
    private static final Pattern CLIENT_SENSOR = Pattern.compile("^(.*)\\s+(0x[0-9a-fA-F]+)\\s*\\|\\s*status:\\s*([^|]+?)\\s*\\|\\s*pending flush events\\s+(\\d+)\\s*$");
    private static final Pattern REGISTRATION = Pattern.compile("^(\\d\\d:\\d\\d:\\d\\d)\\s+([+-])\\s+(0x[0-9a-fA-F]+)\\s+pid=\\s*(\\d+)\\s+uid=\\s*(\\d+)\\s+package=(\\S+)(?:\\s+samplingPeriod=(\\d+)us\\s+batchingPeriod=(\\d+)us)?\\s*$");
    String capturedAt = "";
    String deviceSummary = "";
    final List<DeviceActive> deviceActive = new ArrayList();
    final List<SensorInfo> sensors = new ArrayList();
    final List<FusionState> fusionStates = new ArrayList();
    final List<RecentEvents> recentEvents = new ArrayList();
    final List<ActiveSensor> activeSensors = new ArrayList();
    final List<String> serviceState = new ArrayList();
    final List<Client> clients = new ArrayList();
    final List<Client> directClients = new ArrayList();
    String directConnectionCount = "";
    final List<Registration> registrations = new ArrayList();
    final List<String> otherLines = new ArrayList();

    SensorServiceDump() {
    }

    static final class SensorInfo {
        String handle = "";
        String name = "";
        String vendor = "";
        String version = "";
        String stringType = "";
        String numericType = "";
        String permission = "";
        String flags = "";
        String reportingMode = "";
        String maxRange = "";
        String resolution = "";
        String power = "";
        String minDelay = "";
        String maxDelay = "";
        String minRate = "";
        String maxRate = "";
        String batching = "";
        String wakeUp = "";
        final List<String> extras = new ArrayList();

        SensorInfo() {
        }

        boolean isVendor() {
            if (!this.stringType.isEmpty() && !this.stringType.startsWith("android.sensor.")) {
                return true;
            }
            try {
                return Integer.parseInt(this.numericType) >= 65536;
            } catch (Exception e) {
                return false;
            }
        }

        String searchText() {
            StringBuilder sb = new StringBuilder();
            sb.append(this.handle).append(' ').append(this.name).append(' ').append(this.vendor).append(' ').append(this.version).append(' ').append(this.stringType).append(' ').append(this.numericType).append(' ').append(this.permission).append(' ').append(this.flags).append(' ').append(this.reportingMode).append(' ').append(this.wakeUp);
            Iterator<String> it = this.extras.iterator();
            while (it.hasNext()) {
                sb.append(' ').append(it.next());
            }
            return sb.toString().toLowerCase(Locale.US);
        }
    }

    static final class DeviceActive {
        String handle = "";
        String activeCount = "";
        String samplingPeriodsMs = "";
        String selectedSamplingMs = "";
        String batchingPeriodsMs = "";
        String selectedBatchingMs = "";

        DeviceActive() {
        }
    }

    static final class FusionState {
        String name = "";
        String state = "";
        String clients = "";
        String gyroRate = "";
        String quaternion = "";
        String bias = "";
        String raw = "";

        FusionState() {
        }
    }

    static final class RecentEvents {
        int seenCount;
        String sensorName = "";
        String declaredCount = "";
        String latestWallTime = "";
        String latestTimestamp = "";
        String latestValues = "";

        RecentEvents() {
        }
    }

    static final class ActiveSensor {
        String name = "";
        String handle = "";
        String connections = "";

        ActiveSensor() {
        }
    }

    static final class ClientSensor {
        String name = "";
        String handle = "";
        String status = "";
        String pendingFlushEvents = "";

        ClientSensor() {
        }
    }

    static final class Client {
        String number = "";
        String operatingMode = "";
        String name = "";
        String wakeLockRefCount = "";
        String uid = "";
        String cacheSize = "";
        String maxCacheSize = "";
        final List<ClientSensor> sensors = new ArrayList();

        Client() {
        }
    }

    static final class Registration {
        String time = "";
        String action = "";
        String handle = "";
        String pid = "";
        String uid = "";
        String packageName = "";
        String samplingPeriodUs = "";
        String batchingPeriodUs = "";

        Registration() {
        }
    }

    static SensorServiceDump parse(String str) {
        String[] strArr;
        int i;
        String str2;
        String strGroup;
        SensorServiceDump sensorServiceDump = new SensorServiceDump();
        if (str == null) {
            return sensorServiceDump;
        }
        String[] strArrSplit = str.split(StringUtils.LF, -1);
        int length = strArrSplit.length;
        String str3 = "";
        String str4 = "";
        int i2 = 0;
        boolean z = false;
        Client client = null;
        SensorInfo sensorInfo = null;
        RecentEvents recentEvents = null;
        while (i2 < length) {
            String strTrim = strArrSplit[i2].trim();
            if (strTrim.isEmpty()) {
                strArr = strArrSplit;
                i = length;
                str2 = str3;
                i2 = i2;
            } else if (strTrim.startsWith("Captured at:")) {
                sensorServiceDump.capturedAt = strTrim.substring("Captured at:".length()).trim();
                str4 = "captured";
                strArr = strArrSplit;
                i = length;
                str2 = str3;
                i2 = i2;
            } else if (strTrim.equals("Sensor Device:")) {
                strArr = strArrSplit;
                i = length;
                str2 = str3;
                i2 = i2;
                str4 = "device";
                sensorInfo = null;
            } else if (strTrim.equals("Sensor List:")) {
                strArr = strArrSplit;
                i = length;
                str2 = str3;
                i2 = i2;
                str4 = "sensors";
                sensorInfo = null;
            } else if (strTrim.equals("Fusion States:")) {
                strArr = strArrSplit;
                i = length;
                str4 = "fusion";
                str2 = str3;
                i2 = i2;
                sensorInfo = null;
            } else if (strTrim.equals("Recent Sensor events:")) {
                strArr = strArrSplit;
                i = length;
                str2 = str3;
                str4 = "recent";
                i2 = i2;
                recentEvents = null;
            } else {
                strArr = strArrSplit;
                if (strTrim.equals("Previous Registrations:")) {
                    str4 = "registrations";
                    i = length;
                    str2 = str3;
                    i2 = i2;
                    client = null;
                } else {
                    i = length;
                    if (strTrim.startsWith("Active sensors:")) {
                        String strTrim2 = strTrim.substring("Active sensors:".length()).trim();
                        if (!strTrim2.isEmpty()) {
                            sensorServiceDump.parseActive(strTrim2);
                        }
                        str4 = "active";
                        str2 = str3;
                        i2 = i2;
                    } else {
                        str2 = str3;
                        if (strTrim.startsWith("Socket Buffer size") || strTrim.startsWith("WakeLock Status:") || strTrim.startsWith("Mode :") || strTrim.startsWith("Mode:") || strTrim.startsWith("Sensor Privacy:")) {
                            sensorServiceDump.serviceState.add(strTrim);
                            str4 = "state";
                        } else {
                            i2 = i2;
                            if (Pattern.compile("^(\\d+) active connections$").matcher(strTrim).matches()) {
                                sensorServiceDump.serviceState.add(strTrim);
                                str4 = "connections";
                                z = false;
                                client = null;
                            } else {
                                Matcher matcher = Pattern.compile("^(\\d+) direct connections$").matcher(strTrim);
                                if (matcher.matches()) {
                                    sensorServiceDump.directConnectionCount = matcher.group(1);
                                    z = true;
                                    str4 = "connections";
                                    client = null;
                                } else if (strTrim.startsWith("Connection Number:")) {
                                    client = new Client();
                                    client.number = strTrim.substring("Connection Number:".length()).trim();
                                    (z ? sensorServiceDump.directClients : sensorServiceDump.clients).add(client);
                                    str4 = "connections";
                                } else if (strTrim.startsWith("Operating Mode:")) {
                                    String strTrim3 = strTrim.substring("Operating Mode:".length()).trim();
                                    if (client != null) {
                                        client.operatingMode = strTrim3;
                                    } else {
                                        sensorServiceDump.serviceState.add(strTrim);
                                    }
                                    str4 = "connections";
                                } else if ("device".equals(str4)) {
                                    Matcher matcher2 = DEVICE_ACTIVE.matcher(strTrim);
                                    if (matcher2.matches()) {
                                        DeviceActive deviceActive = new DeviceActive();
                                        deviceActive.handle = matcher2.group(1);
                                        deviceActive.activeCount = matcher2.group(2);
                                        deviceActive.samplingPeriodsMs = matcher2.group(3).trim();
                                        deviceActive.selectedSamplingMs = matcher2.group(4).trim();
                                        deviceActive.batchingPeriodsMs = matcher2.group(5).trim();
                                        deviceActive.selectedBatchingMs = matcher2.group(6).trim();
                                        sensorServiceDump.deviceActive.add(deviceActive);
                                    } else if (sensorServiceDump.deviceSummary.isEmpty()) {
                                        sensorServiceDump.deviceSummary = strTrim;
                                    } else {
                                        sensorServiceDump.addOther(str4, strTrim);
                                    }
                                } else if ("sensors".equals(str4)) {
                                    Matcher matcher3 = SENSOR_HEADER.matcher(strTrim);
                                    if (matcher3.matches()) {
                                        sensorInfo = new SensorInfo();
                                        sensorInfo.handle = matcher3.group(1);
                                        sensorInfo.name = matcher3.group(2).trim();
                                        sensorInfo.vendor = matcher3.group(3).trim();
                                        sensorInfo.version = matcher3.group(4).trim();
                                        sensorInfo.stringType = matcher3.group(5).trim();
                                        sensorInfo.numericType = matcher3.group(6).trim();
                                        sensorInfo.permission = matcher3.group(7).trim();
                                        sensorInfo.flags = matcher3.group(8).trim();
                                        sensorServiceDump.sensors.add(sensorInfo);
                                    } else if (sensorInfo != null) {
                                        sensorServiceDump.parseSensorDetail(sensorInfo, strTrim);
                                    } else {
                                        sensorServiceDump.addOther(str4, strTrim);
                                    }
                                } else if ("fusion".equals(str4)) {
                                    FusionState fusionState = new FusionState();
                                    fusionState.raw = strTrim;
                                    Matcher matcher4 = FUSION.matcher(strTrim);
                                    if (matcher4.matches()) {
                                        fusionState.name = matcher4.group(1).trim();
                                        fusionState.state = matcher4.group(2).trim();
                                        fusionState.clients = matcher4.group(3).trim();
                                        fusionState.gyroRate = matcher4.group(4).trim();
                                        fusionState.quaternion = matcher4.group(5).trim();
                                        fusionState.bias = matcher4.group(6).trim();
                                    }
                                    sensorServiceDump.fusionStates.add(fusionState);
                                } else if ("recent".equals(str4)) {
                                    Matcher matcher5 = RECENT_HEADER.matcher(strTrim);
                                    if (matcher5.matches()) {
                                        recentEvents = new RecentEvents();
                                        recentEvents.sensorName = matcher5.group(1).trim();
                                        recentEvents.declaredCount = matcher5.group(2).trim();
                                        sensorServiceDump.recentEvents.add(recentEvents);
                                    } else {
                                        Matcher matcher6 = RECENT_EVENT.matcher(strTrim);
                                        if (matcher6.matches() && recentEvents != null) {
                                            recentEvents.seenCount++;
                                            recentEvents.latestTimestamp = matcher6.group(2).trim();
                                            recentEvents.latestWallTime = matcher6.group(3).trim();
                                            recentEvents.latestValues = matcher6.group(4).trim();
                                        } else {
                                            sensorServiceDump.addOther(str4, strTrim);
                                        }
                                    }
                                } else if ("active".equals(str4)) {
                                    if (!sensorServiceDump.parseActive(strTrim)) {
                                        sensorServiceDump.addOther(str4, strTrim);
                                    }
                                } else if ("connections".equals(str4) || "state".equals(str4)) {
                                    Matcher matcher7 = CLIENT_HEADER.matcher(strTrim);
                                    if (matcher7.matches()) {
                                        if (client == null || !client.name.isEmpty()) {
                                            client = new Client();
                                            (z ? sensorServiceDump.directClients : sensorServiceDump.clients).add(client);
                                        }
                                        client.name = matcher7.group(1).trim();
                                        client.wakeLockRefCount = matcher7.group(2);
                                        client.uid = matcher7.group(3);
                                        client.cacheSize = matcher7.group(4);
                                        client.maxCacheSize = matcher7.group(5);
                                        str4 = "connections";
                                    } else {
                                        Matcher matcher8 = CLIENT_SENSOR.matcher(strTrim);
                                        if (matcher8.matches()) {
                                            if (client == null) {
                                                client = new Client();
                                                (z ? sensorServiceDump.directClients : sensorServiceDump.clients).add(client);
                                            }
                                            ClientSensor clientSensor = new ClientSensor();
                                            clientSensor.name = matcher8.group(1).trim();
                                            clientSensor.handle = matcher8.group(2);
                                            clientSensor.status = matcher8.group(3).trim();
                                            clientSensor.pendingFlushEvents = matcher8.group(4);
                                            client.sensors.add(clientSensor);
                                            str4 = "connections";
                                        } else {
                                            sensorServiceDump.addOther(str4, strTrim);
                                        }
                                    }
                                } else if ("registrations".equals(str4)) {
                                    Matcher matcher9 = REGISTRATION.matcher(strTrim);
                                    if (matcher9.matches()) {
                                        Registration registration = new Registration();
                                        registration.time = matcher9.group(1);
                                        registration.action = matcher9.group(2);
                                        registration.handle = matcher9.group(3);
                                        registration.pid = matcher9.group(4);
                                        registration.uid = matcher9.group(5);
                                        registration.packageName = matcher9.group(6);
                                        registration.samplingPeriodUs = matcher9.group(7) == null ? str2 : matcher9.group(7);
                                        if (matcher9.group(8) != null) {
                                            strGroup = matcher9.group(8);
                                        } else {
                                            strGroup = str2;
                                        }
                                        registration.batchingPeriodUs = strGroup;
                                        sensorServiceDump.registrations.add(registration);
                                    } else {
                                        sensorServiceDump.addOther(str4, strTrim);
                                    }
                                } else {
                                    sensorServiceDump.addOther(str4.isEmpty() ? ArchiveStreamFactory.DUMP : str4, strTrim);
                                }
                            }
                        }
                    }
                }
            }
            i2++;
            strArrSplit = strArr;
            str3 = str2;
            length = i;
        }
        return sensorServiceDump;
    }

    private void parseSensorDetail(SensorInfo sensorInfo, String str) {
        for (String str2 : str.split("\\|", -1)) {
            String strTrim = str2.trim();
            if (!strTrim.isEmpty()) {
                String lowerCase = strTrim.toLowerCase(Locale.US);
                if (lowerCase.equals("continuous") || lowerCase.equals("on-change") || lowerCase.equals("one-shot") || lowerCase.equals("special-trigger")) {
                    sensorInfo.reportingMode = strTrim;
                } else if (lowerCase.equals("wakeup") || lowerCase.equals("non-wakeup")) {
                    sensorInfo.wakeUp = strTrim;
                } else if (lowerCase.contains("fifo") || lowerCase.equals("no batching")) {
                    sensorInfo.batching = strTrim;
                } else {
                    Matcher matcher = KEY_VALUE.matcher(strTrim);
                    boolean z = false;
                    while (matcher.find()) {
                        z = true;
                        String strGroup = matcher.group(1);
                        String strTrim2 = matcher.group(2).trim();
                        if (strGroup.equals("maxRange") || strGroup.equals("range")) {
                            sensorInfo.maxRange = strTrim2;
                        } else if (strGroup.equals("resolution")) {
                            sensorInfo.resolution = strTrim2;
                        } else if (strGroup.equals("power")) {
                            sensorInfo.power = strTrim2;
                        } else if (strGroup.equals("minDelay")) {
                            sensorInfo.minDelay = strTrim2;
                        } else if (strGroup.equals("maxDelay")) {
                            sensorInfo.maxDelay = strTrim2;
                        } else if (strGroup.equals("minRate")) {
                            sensorInfo.minRate = strTrim2;
                        } else if (strGroup.equals("maxRate")) {
                            sensorInfo.maxRate = strTrim2;
                        }
                    }
                    if (!z) {
                        sensorInfo.extras.add(strTrim);
                    }
                }
            }
        }
    }

    private boolean parseActive(String str) {
        Matcher matcher = ACTIVE_SENSOR.matcher(str);
        boolean z = false;
        while (matcher.find()) {
            ActiveSensor activeSensor = new ActiveSensor();
            activeSensor.name = matcher.group(1).trim();
            if (activeSensor.name.startsWith(",")) {
                activeSensor.name = activeSensor.name.substring(1).trim();
            }
            activeSensor.handle = matcher.group(2);
            activeSensor.connections = matcher.group(3);
            this.activeSensors.add(activeSensor);
            z = true;
        }
        return z;
    }

    private void addOther(String str, String str2) {
        this.otherLineCount++;
        if (this.otherLines.size() < 200) {
            this.otherLines.add("[" + str + "] " + str2);
        }
    }

    Map<String, SensorInfo> sensorsByHandle() {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (SensorInfo sensorInfo : this.sensors) {
            if (!sensorInfo.handle.isEmpty()) {
                linkedHashMap.put(sensorInfo.handle.toLowerCase(Locale.US), sensorInfo);
            }
        }
        return linkedHashMap;
    }

    boolean isActive(SensorInfo sensorInfo) {
        if (sensorInfo == null || sensorInfo.handle.isEmpty()) {
            return false;
        }
        Iterator<ActiveSensor> it = this.activeSensors.iterator();
        while (it.hasNext()) {
            if (it.next().handle.equalsIgnoreCase(sensorInfo.handle)) {
                return true;
            }
        }
        return false;
    }

    DeviceActive deviceActiveFor(String str) {
        if (str == null) {
            return null;
        }
        for (DeviceActive deviceActive : this.deviceActive) {
            if (deviceActive.handle.equalsIgnoreCase(str)) {
                return deviceActive;
            }
        }
        return null;
    }

    Registration latestRegistration(String str, String str2) {
        if (str == null || str2 == null) {
            return null;
        }
        for (Registration registration : this.registrations) {
            if ("+".equals(registration.action) && registration.packageName.equals(str) && registration.handle.equalsIgnoreCase(str2)) {
                return registration;
            }
        }
        return null;
    }
}
