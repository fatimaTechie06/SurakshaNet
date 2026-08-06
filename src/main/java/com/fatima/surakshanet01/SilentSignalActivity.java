package com.fatima.surakshanet01;

import android.content.Context;
import android.hardware.camera2.*;
import android.os.*;
import android.text.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import android.view.View;

import java.util.HashMap;
import java.util.Map;

public class SilentSignalActivity extends AppCompatActivity {

    private EditText etMorseText;
    private TextView tvMorsePreview, tvSignalStatus;
    private Button   btnFlash, btnVibrate, btnStop;

    private Vibrator vibrator;
    private CameraManager cameraManager;
    private String cameraId;

    private Thread  signalThread;
    private volatile boolean signalling = false;

    // Morse code map
    private static final Map<Character, String> MORSE = new HashMap<>();
    static {
        String[] letters = {
                ".-","-...","-.-.","-..",".","..-.","--.",
                "....","..",".---","-.-",".-..","--","-.",
                "---",".--.","--.-",".-.","...","-","..-",
                "...-",".--","-..-","-.--","--.."
        };
        for (int i = 0; i < 26; i++)
            MORSE.put((char)('A' + i), letters[i]);

        String[] digits = {
                "-----",".----","..---","...--","....-",
                ".....","-....","--...","---..","----."
        };
        for (int i = 0; i < 10; i++)
            MORSE.put((char)('0' + i), digits[i]);
    }

    // Morse timing (ms)
    private static final int DOT   = 100;
    private static final int DASH  = 300;
    private static final int SPACE = 100;  // between symbols
    private static final int LGAP  = 300;  // between letters
    private static final int WGAP  = 700;  // between words

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_silent_signal);

        etMorseText    = findViewById(R.id.etMorseText);
        tvMorsePreview = findViewById(R.id.tvMorsePreview);
        tvSignalStatus = findViewById(R.id.tvSignalStatus);
        btnFlash       = findViewById(R.id.btnFlashMorse);
        btnVibrate     = findViewById(R.id.btnVibrateMorse);
        btnStop        = findViewById(R.id.btnStopSignal);

        vibrator      = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        try {
            cameraId = cameraManager.getCameraIdList()[0];
        } catch (Exception e) {
            cameraId = null;
        }

        // Live morse preview
        etMorseText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
                tvMorsePreview.setText(toMorseString(s.toString()));
            }
        });

        btnFlash.setOnClickListener(v -> {
            String text = etMorseText.getText().toString().trim().toUpperCase();
            if (text.isEmpty()) {
                Toast.makeText(this, "Enter a message first",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (cameraId == null) {
                Toast.makeText(this, "No flashlight available",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            startFlashMorse(text);
        });

        btnVibrate.setOnClickListener(v -> {
            String text = etMorseText.getText().toString().trim().toUpperCase();
            if (text.isEmpty()) {
                Toast.makeText(this, "Enter a message first",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            startVibrateMorse(text);
        });

        btnStop.setOnClickListener(v -> stopSignal());
    }

    // ── Morse conversion ──────────────────────────────────────────────────

    private String toMorseString(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toUpperCase().toCharArray()) {
            if (c == ' ') {
                sb.append("  ");
            } else {
                String code = MORSE.get(c);
                if (code != null) sb.append(code).append(" ");
            }
        }
        return sb.toString().trim();
    }

    private long[] toMorsePattern(String text) {
        // Build vibration pattern from text
        java.util.List<Long> pattern = new java.util.ArrayList<>();
        pattern.add(0L); // initial off delay

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == ' ') {
                // Word gap — add to last silence or new silence
                if (!pattern.isEmpty()) {
                    int last = pattern.size() - 1;
                    pattern.set(last, pattern.get(last) + WGAP);
                }
                continue;
            }

            String code = MORSE.get(c);
            if (code == null) continue;

            for (int j = 0; j < code.length(); j++) {
                // ON duration
                pattern.add(code.charAt(j) == '.' ? (long) DOT : (long) DASH);
                // OFF duration (symbol space or letter space)
                if (j < code.length() - 1) {
                    pattern.add((long) SPACE);
                } else if (i < text.length() - 1) {
                    pattern.add((long) LGAP);
                }
            }
        }

        long[] arr = new long[pattern.size()];
        for (int i = 0; i < pattern.size(); i++) arr[i] = pattern.get(i);
        return arr;
    }

    // ── Flash Morse ───────────────────────────────────────────────────────

    private void startFlashMorse(String text) {
        stopSignal();
        signalling = true;
        setSignallingUI(true, "Flashing: " + text);

        signalThread = new Thread(() -> {
            try {
                for (int i = 0; i < text.length() && signalling; i++) {
                    char c = text.charAt(i);
                    if (c == ' ') {
                        Thread.sleep(WGAP);
                        continue;
                    }
                    String code = MORSE.get(c);
                    if (code == null) continue;

                    for (int j = 0; j < code.length() && signalling; j++) {
                        flashOn();
                        Thread.sleep(code.charAt(j) == '.' ? DOT : DASH);
                        flashOff();
                        if (j < code.length() - 1) Thread.sleep(SPACE);
                    }
                    if (i < text.length() - 1) Thread.sleep(LGAP);
                }
            } catch (InterruptedException ignored) {
            } finally {
                flashOff();
                runOnUiThread(() -> {
                    signalling = false;
                    setSignallingUI(false, "Done");
                });
            }
        });
        signalThread.start();
    }

    private void flashOn() {
        try {
            if (cameraId != null)
                cameraManager.setTorchMode(cameraId, true);
        } catch (Exception ignored) {}
    }

    private void flashOff() {
        try {
            if (cameraId != null)
                cameraManager.setTorchMode(cameraId, false);
        } catch (Exception ignored) {}
    }

    // ── Vibrate Morse ─────────────────────────────────────────────────────

    private void startVibrateMorse(String text) {
        stopSignal();
        signalling = true;
        setSignallingUI(true, "Vibrating: " + text);

        long[] pattern = toMorsePattern(text);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1));
        } else {
            vibrator.vibrate(pattern, -1);
        }

        // Auto-stop after pattern completes
        long totalMs = 0;
        for (long t : pattern) totalMs += t;
        final long delay = totalMs + 500;

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (signalling) setSignallingUI(false, "Done");
            signalling = false;
        }, delay);
    }

    // ── Stop ──────────────────────────────────────────────────────────────

    private void stopSignal() {
        signalling = false;
        if (signalThread != null) {
            signalThread.interrupt();
            signalThread = null;
        }
        flashOff();
        if (vibrator != null) vibrator.cancel();
        setSignallingUI(false, "Ready");
    }

    private void setSignallingUI(boolean active, String status) {
        runOnUiThread(() -> {
            tvSignalStatus.setText(status);
            tvSignalStatus.setTextColor(active
                    ? getColor(R.color.accent_green)
                    : getColor(R.color.text_secondary));
            btnStop.setVisibility(active ? View.VISIBLE : View.GONE);
            btnFlash.setEnabled(!active);
            btnVibrate.setEnabled(!active);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopSignal();
    }
}
