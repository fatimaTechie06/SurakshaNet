package com.fatima.surakshanet01;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SOSActivity extends AppCompatActivity {

    private static final String TAG = "SOSActivity";

    public static final String EXTRA_SENDER    = "sos_sender";
    public static final String EXTRA_TIMESTAMP = "sos_timestamp";
    public static final String EXTRA_HOPS      = "sos_hops";
    public static final String EXTRA_IS_SELF   = "sos_is_self";

    private MediaPlayer   mediaPlayer;
    private Vibrator      vibrator;
    private AnimatorSet   pulseAnimator;
    private final Handler repeatHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Show over lock screen, keep screen on
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                        | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);

        setContentView(R.layout.activity_sos);

        // Disable back button to force explicit dismissal
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Do nothing
            }
        });

        // Read extras
        String sender    = getIntent().getStringExtra(EXTRA_SENDER);
        long   timestamp = getIntent().getLongExtra(EXTRA_TIMESTAMP,
                System.currentTimeMillis());
        int    hops      = getIntent().getIntExtra(EXTRA_HOPS, 0);
        boolean isSelf   = getIntent().getBooleanExtra(EXTRA_IS_SELF, false);

        if (sender == null) sender = "Unknown";

        // Bind views
        TextView tvSender = findViewById(R.id.tvSOSSender);
        TextView tvTime   = findViewById(R.id.tvSOSTime);
        TextView tvHops   = findViewById(R.id.tvSOSHops);
        TextView tvTitle  = findViewById(R.id.tvSOSTitle);
        View     pulse    = findViewById(R.id.viewPulse);
        Button   btnDismiss = findViewById(R.id.btnDismiss);

        // Populate
        tvSender.setText(isSelf ? "Sent by YOU" : "From: " + sender);
        tvTime.setText(new SimpleDateFormat("HH:mm:ss dd MMM",
                Locale.getDefault()).format(new Date(timestamp)));
        tvHops.setText(isSelf ? "Broadcasting to all peers"
                : "received via " + hops + " hop(s)");
        if (isSelf) tvTitle.setText("SOS SENT");

        // Pulse animation
        startPulse(pulse);

        // Alarm sound
        startAlarm();

        // Vibration pattern: SOS in Morse (... --- ...)
        startVibration();

        // Dismiss
        btnDismiss.setOnClickListener(v -> dismiss());
    }

    // ── Pulse animation ───────────────────────────────────────────────────

    private void startPulse(View view) {
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, "scaleX", 1f, 1.6f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, "scaleY", 1f, 1.6f, 1f);
        ObjectAnimator alpha  = ObjectAnimator.ofFloat(view, "alpha",  0.8f, 0.2f, 0.8f);

        pulseAnimator = new AnimatorSet();
        pulseAnimator.playTogether(scaleX, scaleY, alpha);
        pulseAnimator.setDuration(1200);
        pulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());

        // Loop using repeatHandler
        Runnable pulseLoop = new Runnable() {
            @Override public void run() {
                if (!isDestroyed()) {
                    pulseAnimator.start();
                    repeatHandler.postDelayed(this, 1300);
                }
            }
        };
        repeatHandler.post(pulseLoop);
    }

    // ── Alarm sound ───────────────────────────────────────────────────────

    private void startAlarm() {
        try {
            // Try custom sound in res/raw first
            int resId = getResources().getIdentifier(
                    "sos_alarm", "raw", getPackageName());

            Uri soundUri;
            if (resId != 0) {
                soundUri = Uri.parse("android.resource://"
                        + getPackageName() + "/" + resId);
            } else {
                // Fall back to system alarm ringtone
                soundUri = RingtoneManager.getDefaultUri(
                        RingtoneManager.TYPE_ALARM);
                if (soundUri == null) {
                    soundUri = RingtoneManager.getDefaultUri(
                            RingtoneManager.TYPE_NOTIFICATION);
                }
            }

            mediaPlayer = new MediaPlayer();
            mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            mediaPlayer.setDataSource(this, soundUri);
            mediaPlayer.setLooping(true);
            mediaPlayer.prepare();
            mediaPlayer.start();
            Log.d(TAG, "Alarm started");

        } catch (Exception e) {
            Log.e(TAG, "Alarm failed: " + e.getMessage());
        }
    }

    // ── Vibration ─────────────────────────────────────────────────────────

    private void startVibration() {
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator == null || !vibrator.hasVibrator()) return;

        // SOS Morse: ... --- ...
        long dot  = 100, dash = 300, g = 100, lg = 300, pause = 600;
        long[] pattern = {
                0,
                dot, g, dot, g, dot, lg,
                dash, g, dash, g, dash, lg,
                dot, g, dot, g, dot,
                pause
        };

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
        } else {
            vibrator.vibrate(pattern, 0);
        }
    }

    // ── Dismiss ───────────────────────────────────────────────────────────

    private void dismiss() {
        stopAlarm();
        stopVibration();
        if (pulseAnimator != null) pulseAnimator.cancel();
        repeatHandler.removeCallbacksAndMessages(null);
        finish();
    }

    private void stopAlarm() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) mediaPlayer.stop();
                mediaPlayer.release();
            } catch (Exception ignored) {}
            mediaPlayer = null;
        }
    }

    private void stopVibration() {
        if (vibrator != null) {
            vibrator.cancel();
            vibrator = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAlarm();
        stopVibration();
        if (pulseAnimator != null) pulseAnimator.cancel();
        repeatHandler.removeCallbacksAndMessages(null);
    }
}
