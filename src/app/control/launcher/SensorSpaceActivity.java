/* M1 provenance: exact-patch-java. Verbatim from patches/src/SensorSpaceActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 3D sensor space (3.161, Tim: "better sensor interface
 * that shows the data from all sensors in a
 * 3dimensional space and newest events are forefront
 * while the past events move back").
 *
 * Entry: Deep view -> "Sensor space (3D)" button.
 * All available sensors registered (throttled redraw,
 * unregistered on pause — battery note in UI).
 * Canvas 3D: axes + device orientation cube (rotation
 * vector / gravity), accel/gyro/mag vector trails.
 * Event stream depth: newest events drawn large/bright
 * at front, older events scale down, fade, and move
 * back/up with age. Pause/freeze, tap event for
 * details, per-sensor toggles, record/export log.
 * Microphone level (3.184, Tim): OFF by default,
 * permission-gated AudioRecord, LEVEL ONLY -- audio
 * is never recorded, saved, or transmitted; samples
 * are reduced to RMS/peak in memory and discarded.
 * Sensitivity slider 25-1000%.
 */
public final class SensorSpaceActivity extends Activity
        implements SensorEventListener {

    static final long EVENT_LIFE_MS = 12000L;
    static final int MAX_EVENTS = 120;

    static final class Event {
        final String sensor;
        final int type;
        final float[] values;
        final long atMs;
        final int accuracy;

        Event(String sensor, int type, float[] values,
              long atMs, int accuracy) {
            this.sensor = sensor;
            this.type = type;
            this.values = values;
            this.atMs = atMs;
            this.accuracy = accuracy;
        }
    }

    // --------------------------------------------------
    // Pure 3D/depth math (harness-tested)
    // --------------------------------------------------

    /** Perspective projection: returns {x, y, scale}. */
    public static float[] project(float x, float y, float z,
                                  float cx, float cy,
                                  float focal) {
        float depth = Math.max(0.2f, 1.0f + z);
        float scale = focal / depth;
        return new float[]{cx + x * scale, cy - y * scale,
                scale};
    }

    /** 0 = newest/front, 1 = oldest/back. */
    public static float depthFraction(long ageMs) {
        if (ageMs <= 0) return 0.0f;
        return Math.min(1.0f, ageMs / (float) EVENT_LIFE_MS);
    }

    public static float eventScale(long ageMs) {
        return 1.0f - 0.75f * depthFraction(ageMs);
    }

    public static int eventAlpha(long ageMs) {
        return Math.max(30, (int) (255
                * (1.0f - 0.85f * depthFraction(ageMs))));
    }

    /** Rotate a point by yaw/pitch (radians). */
    public static float[] rotate(float x, float y, float z,
                                 float yaw, float pitch) {
        float cy = (float) Math.cos(yaw);
        float sy = (float) Math.sin(yaw);
        float cp = (float) Math.cos(pitch);
        float sp = (float) Math.sin(pitch);
        float x1 = x * cy + z * sy;
        float z1 = -x * sy + z * cy;
        float y2 = y * cp - z1 * sp;
        float z2 = y * sp + z1 * cp;
        return new float[]{x1, y2, z2};
    }

    /** RMS of PCM16 samples, 0..1. Pure. */
    public static float micRms(short[] samples,
                               int count) {
        if (samples == null || count <= 0) return 0f;
        double sum = 0;
        int n = Math.min(count, samples.length);
        for (int i = 0; i < n; i++) {
            double v = samples[i] / 32768.0;
            sum += v * v;
        }
        return (float) Math.sqrt(sum / n);
    }

    /** dBFS from RMS 0..1 (floor -90). Pure. */
    public static float micDbfs(float rms) {
        if (!(rms > 0f)) return -90f;
        return Math.max(-90f, (float) (20.0
                * Math.log10(Math.min(1f, rms))));
    }

    /**
     * Display level 0..1 with sensitivity 25-1000%
     * (1000% = 10x amplitude, +20 dB). Pure.
     */
    public static float micDisplayLevel(float rms,
            int sensitivityPct) {
        int pct = Math.max(25,
                Math.min(1000, sensitivityPct));
        float v = rms * (pct / 100f) * 4f;
        return Math.max(0f, Math.min(1f, v));
    }

    public static String sensorLabel(int type) {
        switch (type) {
            case Sensor.TYPE_ACCELEROMETER: return "accel";
            case Sensor.TYPE_GYROSCOPE: return "gyro";
            case Sensor.TYPE_MAGNETIC_FIELD: return "magnet";
            case Sensor.TYPE_LIGHT: return "light";
            case Sensor.TYPE_PROXIMITY: return "proximity";
            case Sensor.TYPE_PRESSURE: return "pressure";
            case Sensor.TYPE_RELATIVE_HUMIDITY: return "humidity";
            case Sensor.TYPE_AMBIENT_TEMPERATURE: return "temp";
            case Sensor.TYPE_STEP_COUNTER: return "steps";
            case Sensor.TYPE_STEP_DETECTOR: return "step";
            case Sensor.TYPE_ROTATION_VECTOR: return "rotation";
            case Sensor.TYPE_GRAVITY: return "gravity";
            case Sensor.TYPE_LINEAR_ACCELERATION:
                return "linear-accel";
            case Sensor.TYPE_HEART_RATE: return "heart";
            case Sensor.TYPE_GAME_ROTATION_VECTOR:
                return "game-rotation";
            case Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR:
                return "geo-rotation";
            default: return "type-" + type;
        }
    }

    private SensorManager manager;
    private final List<Event> events = new ArrayList<>();
    private final Map<Integer, float[]> latest = new HashMap<>();
    private final Set<Integer> enabled = new HashSet<>();
    private final List<Sensor> sensors = new ArrayList<>();
    private boolean paused;
    private boolean recording;
    private final StringBuilder recordLog = new StringBuilder();
    private SpaceView spaceView;
    private TextView detailView;
    private TextView valuesView;
    private long lastDrawMs;
    // Microphone level (3.184): off by default
    private boolean micEnabled;
    private int micSensitivityPct = 100;
    private volatile float micRms;
    private volatile float micPeak;
    private volatile boolean micRunning;
    private Thread micThread;
    private AudioRecord micRecord;
    private TextView micLabel;
    private final float[] micWave = new float[96];
    private int micWaveHead;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        manager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (manager != null) {
            sensors.addAll(manager.getSensorList(Sensor.TYPE_ALL));
        }
        for (Sensor sensor : sensors) {
            enabled.add(sensor.getType());
        }
        ScrollView scroll = new ScrollView(this);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (14 * getResources()
                .getDisplayMetrics().density);
        column.setPadding(pad, pad, pad, pad);
        scroll.addView(column);
        setContentView(scroll);

        TextView title = new TextView(this);
        title.setText("Sensor space (3D) — " + sensors.size()
                + " sensors. Newest events front, past "
                + "events recede. Sensors unregister when "
                + "paused (battery).");
        title.setTextSize(17.0f);
        column.addView(title);

        spaceView = new SpaceView();
        spaceView.setMinimumHeight((int) (420 * getResources()
                .getDisplayMetrics().density));
        column.addView(spaceView);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        final Button pauseButton = new Button(this);
        pauseButton.setText("Pause/freeze");
        pauseButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                paused = !paused;
                pauseButton.setText(paused ? "Resume"
                        : "Pause/freeze");
                if (paused) {
                    unregister();
                } else {
                    register();
                }
            }
        });
        row.addView(pauseButton);
        final Button recordButton = new Button(this);
        recordButton.setText("Record");
        recordButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                recording = !recording;
                recordButton.setText(recording
                        ? "Stop+export" : "Record");
                if (!recording) exportLog();
            }
        });
        row.addView(recordButton);
        column.addView(row);

        final CheckBox micBox = new CheckBox(this);
        micBox.setText("Microphone level (off by "
                + "default; level only, no audio "
                + "recorded/saved/transmitted)");
        micBox.setChecked(false);
        column.addView(micBox);
        micLabel = new TextView(this);
        micLabel.setText("Mic sensitivity: 100%");
        column.addView(micLabel);
        final SeekBar micSlider = new SeekBar(this);
        micSlider.setMax(1000 - 25);
        micSlider.setProgress(100 - 25);
        micSlider.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(
                            SeekBar bar, int progress,
                            boolean fromUser) {
                        micSensitivityPct = 25 + progress;
                        micLabel.setText(
                                "Mic sensitivity: "
                                        + micSensitivityPct
                                        + "%");
                    }
                    @Override
                    public void onStartTrackingTouch(
                            SeekBar bar) {}
                    @Override
                    public void onStopTrackingTouch(
                            SeekBar bar) {}
                });
        column.addView(micSlider);
        micBox.setOnCheckedChangeListener(
                (b, checked) -> {
                    micEnabled = checked;
                    if (checked) startMic();
                    else stopMic();
                });

        detailView = new TextView(this);
        detailView.setText("Tap an event in the stream "
                + "for details.");
        column.addView(detailView);
        valuesView = new TextView(this);
        column.addView(valuesView);

        TextView togglesTitle = new TextView(this);
        togglesTitle.setText("Sensors (toggle)");
        togglesTitle.setTextSize(16.0f);
        column.addView(togglesTitle);
        Set<Integer> seenTypes = new HashSet<>();
        for (final Sensor sensor : sensors) {
            if (!seenTypes.add(sensor.getType())) continue;
            CheckBox box = new CheckBox(this);
            box.setText(sensorLabel(sensor.getType()) + " — "
                    + sensor.getName());
            box.setChecked(true);
            box.setOnCheckedChangeListener(
                    new android.widget.CompoundButton
                            .OnCheckedChangeListener() {
                        @Override
                        public void onCheckedChanged(
                                android.widget.CompoundButton b,
                                boolean checked) {
                            if (checked) {
                                enabled.add(sensor.getType());
                            } else {
                                enabled.remove(sensor.getType());
                            }
                            if (!paused) {
                                unregister();
                                register();
                            }
                        }
                    });
            column.addView(box);
        }
    }

    private void startMic() {
        try {
            if (checkSelfPermission(
                    Manifest.permission.RECORD_AUDIO)
                    != PackageManager
                            .PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                        Manifest.permission.RECORD_AUDIO},
                        184);
                detailView.setText("Microphone "
                        + "permission needed for level "
                        + "only; grant it, then toggle "
                        + "mic on again.");
                micEnabled = false;
                return;
            }
            stopMic();
            int rate = 44100;
            int minBuf = AudioRecord.getMinBufferSize(
                    rate, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT);
            if (minBuf <= 0) {
                detailView.setText(
                        "Microphone unavailable.");
                return;
            }
            micRecord = new AudioRecord(
                    MediaRecorder.AudioSource.MIC, rate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    Math.max(minBuf, 4096));
            if (micRecord.getState()
                    != AudioRecord.STATE_INITIALIZED) {
                detailView.setText(
                        "Microphone failed to open.");
                micRecord.release();
                micRecord = null;
                return;
            }
            micRunning = true;
            micRecord.startRecording();
            micThread = new Thread(() -> {
                short[] buf = new short[1024];
                while (micRunning
                        && micRecord != null) {
                    int n = micRecord.read(buf, 0,
                            buf.length);
                    if (n <= 0) continue;
                    float rms = micRms(buf, n);
                    float peak = 0f;
                    for (int i = 0; i < n; i++) {
                        peak = Math.max(peak,
                                Math.abs(buf[i])
                                        / 32768f);
                    }
                    // Level only: samples discarded.
                    micRms = rms;
                    micPeak = peak;
                    synchronized (micWave) {
                        micWave[micWaveHead
                                % micWave.length] =
                                micDisplayLevel(rms,
                                        micSensitivityPct);
                        micWaveHead++;
                    }
                    runOnUiThread(() -> {
                        spaceView.invalidate();
                        updateValues();
                    });
                    try {
                        Thread.sleep(50L);
                    } catch (InterruptedException e) {
                        break;
                    }
                }
            }, "mic-level");
            micThread.start();
        } catch (Throwable t) {
            detailView.setText("Microphone failed: "
                    + t);
        }
    }

    private void stopMic() {
        micRunning = false;
        try {
            if (micRecord != null) {
                try { micRecord.stop(); }
                catch (Throwable ignored) {}
                micRecord.release();
                micRecord = null;
            }
        } catch (Throwable ignored) {}
        micRms = 0f;
        micPeak = 0f;
    }

    private void register() {
        if (manager == null) return;
        for (Sensor sensor : sensors) {
            if (enabled.contains(sensor.getType())) {
                manager.registerListener(this, sensor,
                        SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    private void unregister() {
        if (manager != null) manager.unregisterListener(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!paused) register();
    }

    @Override
    protected void onPause() {
        unregister();
        stopMic();
        super.onPause();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (paused) return;
        float[] values = event.values.clone();
        latest.put(event.sensor.getType(), values);
        Event record = new Event(
                sensorLabel(event.sensor.getType()),
                event.sensor.getType(), values,
                System.currentTimeMillis(), event.accuracy);
        synchronized (events) {
            events.add(0, record);
            while (events.size() > MAX_EVENTS) {
                events.remove(events.size() - 1);
            }
        }
        if (recording) {
            recordLog.append(record.atMs).append(' ')
                    .append(record.sensor).append(' ')
                    .append(Arrays.toString(values)).append('\n');
        }
        long now = System.currentTimeMillis();
        if (now - lastDrawMs >= 50) {
            lastDrawMs = now;
            spaceView.invalidate();
            updateValues();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void updateValues() {
        StringBuilder sb = new StringBuilder();
        sb.append(RingZoom.statusLine()).append('\n');
        if (micEnabled) {
            sb.append(String.format(
                    java.util.Locale.US,
                    "mic level %.1f dBFS peak %.1f "
                            + "sens %d%% (level only)\n",
                    micDbfs(micRms), micDbfs(micPeak),
                    micSensitivityPct));
        }
        for (Map.Entry<Integer, float[]> entry
                : latest.entrySet()) {
            sb.append(sensorLabel(entry.getKey())).append(": ")
                    .append(Arrays.toString(entry.getValue()))
                    .append('\n');
        }
        valuesView.setText(sb.toString());
    }

    private void exportLog() {
        try {
            File file = new File(getFilesDir(),
                    "sensor-space-log.txt");
            FileWriter writer = new FileWriter(file);
            writer.write(recordLog.toString());
            writer.close();
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT,
                    recordLog.toString());
            startActivity(Intent.createChooser(share,
                    "Export sensor log"));
            detailView.setText("Recorded log exported; also "
                    + "saved to " + file.getAbsolutePath());
        } catch (Throwable t) {
            detailView.setText("Export failed: " + t);
        }
    }

    private final class SpaceView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final List<float[]> hitPoints = new ArrayList<>();
        private final List<Event> hitEvents = new ArrayList<>();

        SpaceView() {
            super(SensorSpaceActivity.this);
            setBackgroundColor(Color.rgb(10, 12, 24));
        }

        @Override
        public boolean onTouchEvent(MotionEvent motion) {
            if (motion.getAction() == MotionEvent.ACTION_DOWN) {
                float best = 80.0f;
                Event bestEvent = null;
                for (int i = 0; i < hitPoints.size(); i++) {
                    float dx = hitPoints.get(i)[0] - motion.getX();
                    float dy = hitPoints.get(i)[1] - motion.getY();
                    float dist = (float) Math.sqrt(dx * dx + dy * dy);
                    if (dist < best) {
                        best = dist;
                        bestEvent = hitEvents.get(i);
                    }
                }
                if (bestEvent != null) {
                    detailView.setText(bestEvent.sensor
                            + " type=" + bestEvent.type
                            + " accuracy=" + bestEvent.accuracy
                            + " age=" + (System.currentTimeMillis()
                                    - bestEvent.atMs) + "ms\n"
                            + Arrays.toString(bestEvent.values));
                    return true;
                }
            }
            return super.onTouchEvent(motion);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2.0f;
            float cy = getHeight() * 0.42f;
            float focal = Math.min(getWidth(), getHeight())
                    * 0.55f;
            float yaw = 0.6f;
            float pitch = 0.45f;
            float[] rotation = latest.get(
                    Sensor.TYPE_ROTATION_VECTOR);
            if (rotation != null && rotation.length >= 3) {
                yaw += rotation[2] * 2.0f;
                pitch += rotation[0] * 1.5f;
            }
            drawAxes(canvas, cx, cy, focal, yaw, pitch);
            drawCube(canvas, cx, cy, focal, yaw, pitch);
            drawVector(canvas, cx, cy, focal, yaw, pitch,
                    Sensor.TYPE_ACCELEROMETER, 9.8f,
                    Color.rgb(255, 90, 90), "accel");
            drawVector(canvas, cx, cy, focal, yaw, pitch,
                    Sensor.TYPE_GYROSCOPE, 3.0f,
                    Color.rgb(90, 255, 140), "gyro");
            drawVector(canvas, cx, cy, focal, yaw, pitch,
                    Sensor.TYPE_MAGNETIC_FIELD, 50.0f,
                    Color.rgb(90, 160, 255), "magnet");
            drawEventDepth(canvas);
            if (micEnabled) drawMic(canvas, cx, cy);
        }

        private void drawMic(Canvas canvas, float cx,
                             float cy) {
            float level = micDisplayLevel(micRms,
                    micSensitivityPct);
            // Level orb in the 3D space.
            paint.setAlpha(255);
            paint.setColor(Color.rgb(255, 200, 60));
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(cx, cy,
                    18f + level * 90f, paint);
            paint.setColor(Color.WHITE);
            paint.setTextSize(30f);
            canvas.drawText(String.format(
                    java.util.Locale.US,
                    "mic %.0f dBFS", micDbfs(micRms)),
                    cx - 70f, cy - 110f, paint);
            // Waveform strip (level history).
            float baseY = getHeight() * 0.94f;
            float w = getWidth();
            paint.setColor(Color.rgb(255, 200, 60));
            paint.setStrokeWidth(3f);
            synchronized (micWave) {
                for (int i = 1; i < micWave.length;
                        i++) {
                    int a = (micWaveHead + i - 1)
                            % micWave.length;
                    int b = (micWaveHead + i)
                            % micWave.length;
                    canvas.drawLine(
                            w * (i - 1)
                                    / micWave.length,
                            baseY - micWave[a] * 90f,
                            w * i / micWave.length,
                            baseY - micWave[b] * 90f,
                            paint);
                }
            }
        }

        private float[] projectRotated(float x, float y, float z,
                                       float cx, float cy,
                                       float focal, float yaw,
                                       float pitch) {
            float[] rotated = rotate(x, y, z, yaw, pitch);
            return project(rotated[0], rotated[1], rotated[2],
                    cx, cy, focal);
        }

        private void line(Canvas canvas, float[] a, float[] b,
                          int color, float width) {
            paint.setColor(color);
            paint.setStrokeWidth(width);
            canvas.drawLine(a[0], a[1], b[0], b[1], paint);
        }

        private void drawAxes(Canvas canvas, float cx, float cy,
                              float focal, float yaw,
                              float pitch) {
            float[] origin = projectRotated(0, 0, 0, cx, cy,
                    focal, yaw, pitch);
            line(canvas, origin, projectRotated(1, 0, 0, cx, cy,
                    focal, yaw, pitch), Color.RED, 3);
            line(canvas, origin, projectRotated(0, 1, 0, cx, cy,
                    focal, yaw, pitch), Color.GREEN, 3);
            line(canvas, origin, projectRotated(0, 0, 1, cx, cy,
                    focal, yaw, pitch), Color.CYAN, 3);
            paint.setColor(Color.WHITE);
            paint.setTextSize(28);
            canvas.drawText("X", projectRotated(1.1f, 0, 0, cx,
                    cy, focal, yaw, pitch)[0],
                    projectRotated(1.1f, 0, 0, cx, cy, focal,
                            yaw, pitch)[1], paint);
            canvas.drawText("Y", projectRotated(0, 1.1f, 0, cx,
                    cy, focal, yaw, pitch)[0],
                    projectRotated(0, 1.1f, 0, cx, cy, focal,
                            yaw, pitch)[1], paint);
            canvas.drawText("Z", projectRotated(0, 0, 1.1f, cx,
                    cy, focal, yaw, pitch)[0],
                    projectRotated(0, 0, 1.1f, cx, cy, focal,
                            yaw, pitch)[1], paint);
        }

        private void drawCube(Canvas canvas, float cx, float cy,
                              float focal, float yaw,
                              float pitch) {
            float s = 0.45f;
            float[][] corners = {
                    {-s, -s, -s}, {s, -s, -s}, {s, s, -s},
                    {-s, s, -s}, {-s, -s, s}, {s, -s, s},
                    {s, s, s}, {-s, s, s}};
            int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0},
                    {4, 5}, {5, 6}, {6, 7}, {7, 4},
                    {0, 4}, {1, 5}, {2, 6}, {3, 7}};
            float[][] projected = new float[8][];
            for (int i = 0; i < 8; i++) {
                projected[i] = projectRotated(corners[i][0],
                        corners[i][1], corners[i][2], cx, cy,
                        focal, yaw, pitch);
            }
            for (int[] edge : edges) {
                line(canvas, projected[edge[0]],
                        projected[edge[1]],
                        Color.rgb(220, 220, 255), 2);
            }
        }

        private void drawVector(Canvas canvas, float cx,
                                float cy, float focal,
                                float yaw, float pitch, int type,
                                float normalize, int color,
                                String label) {
            float[] values = latest.get(type);
            if (values == null || values.length < 3) return;
            float[] origin = projectRotated(0, 0, 0, cx, cy,
                    focal, yaw, pitch);
            float[] tip = projectRotated(
                    values[0] / normalize,
                    values[1] / normalize,
                    values[2] / normalize,
                    cx, cy, focal, yaw, pitch);
            line(canvas, origin, tip, color, 5);
            paint.setColor(color);
            paint.setTextSize(26);
            canvas.drawText(label, tip[0] + 8, tip[1], paint);
            canvas.drawCircle(tip[0], tip[1], 8, paint);
        }

        private void drawEventDepth(Canvas canvas) {
            hitPoints.clear();
            hitEvents.clear();
            long now = System.currentTimeMillis();
            List<Event> snapshot;
            synchronized (events) {
                snapshot = new ArrayList<>(events);
            }
            // Oldest first so newest draw on top/front.
            for (int i = snapshot.size() - 1; i >= 0; i--) {
                Event event = snapshot.get(i);
                long age = now - event.atMs;
                if (age > EVENT_LIFE_MS) continue;
                float depth = depthFraction(age);
                float scale = eventScale(age);
                float x = getWidth() * (0.5f
                        + ((event.type % 7) - 3) * 0.11f);
                float y = getHeight() * (0.78f - depth * 0.30f)
                        - (i % 5) * 6.0f;
                float radius = 34.0f * scale + 6.0f;
                paint.setAlpha(eventAlpha(age));
                paint.setColor(Color.HSVToColor(
                        new float[]{(event.type * 47) % 360,
                                0.75f, 1.0f}));
                canvas.drawCircle(x, y, radius, paint);
                paint.setColor(Color.WHITE);
                paint.setAlpha(eventAlpha(age));
                paint.setTextSize(Math.max(16.0f, 30.0f * scale));
                String text = event.sensor + " "
                        + (event.values.length > 0
                                ? String.format("%.2f",
                                        event.values[0]) : "");
                canvas.drawText(text, x - radius, y, paint);
                hitPoints.add(new float[]{x, y});
                hitEvents.add(event);
            }
            paint.setAlpha(255);
        }
    }
}
