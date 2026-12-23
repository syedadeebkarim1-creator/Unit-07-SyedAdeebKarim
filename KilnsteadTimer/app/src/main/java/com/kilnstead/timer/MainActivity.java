package com.kilnstead.timer;

import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

/**
 * Standalone P6 – Timer activity demonstrating:
 * 1. CountDownTimer for counting down to a session start time.
 * 2. Chronometer for measuring workshop duration.
 * 3. Start, Pause, Resume, and Reset controls with rotation-safe state restoration.
 */
public class MainActivity extends AppCompatActivity {

    private static final int STATE_READY = 0;
    private static final int STATE_RUNNING = 1;
    private static final int STATE_PAUSED = 2;
    private static final int STATE_FINISHED = 3;

    private static final long DEFAULT_COUNTDOWN_MILLIS = 5L * 60L * 1000L;
    private static final long TICK_INTERVAL_MILLIS = 200L;
    private static final int PROGRESS_MAX = 1000;

    private static final String KEY_COUNTDOWN_STATE = "countdown_state";
    private static final String KEY_COUNTDOWN_TOTAL = "countdown_total";
    private static final String KEY_COUNTDOWN_REMAINING = "countdown_remaining";
    private static final String KEY_COUNTDOWN_END_ELAPSED = "countdown_end_elapsed";
    private static final String KEY_COUNTDOWN_ALERT_PLAYED = "countdown_alert_played";

    private static final String KEY_CHRONO_STATE = "chrono_state";
    private static final String KEY_CHRONO_BASE = "chrono_base";
    private static final String KEY_CHRONO_PAUSED_OFFSET = "chrono_paused_offset";

    private TextView tvCountdownDisplay;
    private ProgressBar progressCountdown;
    private TextView tvCountdownStatus;
    private EditText etMinutes;
    private EditText etSeconds;
    private TextView tvCountdownError;
    private Button btnCountdownStartPause;
    private Button btnCountdownReset;
    private Button btnPreset1m;
    private Button btnPreset5m;
    private Button btnPreset15m;

    private Chronometer chronometerWorkshop;
    private TextView tvChronoStatus;
    private Button btnChronoStartPause;
    private Button btnChronoReset;

    private CountDownTimer countDownTimer;
    private int countdownState = STATE_READY;
    private long countdownTotalMillis = DEFAULT_COUNTDOWN_MILLIS;
    private long countdownRemainingMillis = DEFAULT_COUNTDOWN_MILLIS;
    private long countdownEndElapsedRealtime = 0L;
    private boolean countdownAlertPlayed = false;
    private int completionAlertCount = 0;
    private Ringtone completionRingtone;

    private int chronoState = STATE_READY;
    private long chronoBaseElapsedRealtime = 0L;
    private long chronoPausedOffsetMillis = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bindViews();
        bindClickListeners();

        if (savedInstanceState != null) {
            restoreState(savedInstanceState);
        } else {
            chronoBaseElapsedRealtime = SystemClock.elapsedRealtime();
            chronometerWorkshop.setBase(chronoBaseElapsedRealtime);
            updateCountdownUi();
            updateChronoUi();
        }
    }

    private void bindViews() {
        tvCountdownDisplay = findViewById(R.id.tvCountdownDisplay);
        progressCountdown = findViewById(R.id.progressCountdown);
        tvCountdownStatus = findViewById(R.id.tvCountdownStatus);
        etMinutes = findViewById(R.id.etMinutes);
        etSeconds = findViewById(R.id.etSeconds);
        tvCountdownError = findViewById(R.id.tvCountdownError);
        btnCountdownStartPause = findViewById(R.id.btnCountdownStartPause);
        btnCountdownReset = findViewById(R.id.btnCountdownReset);
        btnPreset1m = findViewById(R.id.btnPreset1m);
        btnPreset5m = findViewById(R.id.btnPreset5m);
        btnPreset15m = findViewById(R.id.btnPreset15m);

        chronometerWorkshop = findViewById(R.id.chronometerWorkshop);
        tvChronoStatus = findViewById(R.id.tvChronoStatus);
        btnChronoStartPause = findViewById(R.id.btnChronoStartPause);
        btnChronoReset = findViewById(R.id.btnChronoReset);
    }

    private void bindClickListeners() {
        btnPreset1m.setOnClickListener(v -> applyPresetMinutes(1));
        btnPreset5m.setOnClickListener(v -> applyPresetMinutes(5));
        btnPreset15m.setOnClickListener(v -> applyPresetMinutes(15));

        btnCountdownStartPause.setOnClickListener(v -> onCountdownStartPauseClicked());
        btnCountdownReset.setOnClickListener(v -> resetCountdown());

        btnChronoStartPause.setOnClickListener(v -> onChronoStartPauseClicked());
        btnChronoReset.setOnClickListener(v -> resetChronometer());
    }

    private void applyPresetMinutes(int minutes) {
        cancelCountDownTimer();
        etMinutes.setText(String.valueOf(minutes));
        etSeconds.setText("0");
        tvCountdownError.setVisibility(View.GONE);
        countdownTotalMillis = minutes * 60L * 1000L;
        countdownRemainingMillis = countdownTotalMillis;
        countdownAlertPlayed = false;
        countdownState = STATE_READY;
        updateCountdownUi();
    }

    private void onCountdownStartPauseClicked() {
        if (countdownState == STATE_RUNNING) {
            pauseCountdown();
        } else if (countdownState == STATE_PAUSED) {
            startCountdown(countdownRemainingMillis);
        } else {
            long parsedMillis = TimerFormatter.parseDurationMillis(
                    etMinutes.getText().toString(),
                    etSeconds.getText().toString()
            );
            if (parsedMillis <= 0L) {
                tvCountdownError.setVisibility(View.VISIBLE);
                return;
            }
            tvCountdownError.setVisibility(View.GONE);
            countdownTotalMillis = parsedMillis;
            countdownRemainingMillis = parsedMillis;
            countdownAlertPlayed = false;
            startCountdown(parsedMillis);
        }
    }

    private void startCountdown(long durationMillis) {
        cancelCountDownTimer();
        if (durationMillis <= 0L) {
            countdownRemainingMillis = 0L;
            countdownState = STATE_FINISHED;
            updateCountdownUi();
            return;
        }

        countdownRemainingMillis = durationMillis;
        countdownEndElapsedRealtime = SystemClock.elapsedRealtime() + durationMillis;
        countdownState = STATE_RUNNING;

        countDownTimer = new CountDownTimer(durationMillis, TICK_INTERVAL_MILLIS) {
            @Override
            public void onTick(long millisUntilFinished) {
                countdownRemainingMillis = millisUntilFinished;
                updateCountdownUi();
            }

            @Override
            public void onFinish() {
                countdownRemainingMillis = 0L;
                countdownState = STATE_FINISHED;
                countDownTimer = null;
                playCompletionAlertOnce();
                updateCountdownUi();
            }
        }.start();

        updateCountdownUi();
    }

    private void pauseCountdown() {
        if (countdownState != STATE_RUNNING) {
            return;
        }
        long remaining = countdownEndElapsedRealtime - SystemClock.elapsedRealtime();
        countdownRemainingMillis = Math.max(0L, remaining);
        cancelCountDownTimer();
        countdownState = countdownRemainingMillis > 0L ? STATE_PAUSED : STATE_FINISHED;
        updateCountdownUi();
    }

    private void resetCountdown() {
        cancelCountDownTimer();
        tvCountdownError.setVisibility(View.GONE);
        long parsedMillis = TimerFormatter.parseDurationMillis(
                etMinutes.getText().toString(),
                etSeconds.getText().toString()
        );
        if (parsedMillis > 0L) {
            countdownTotalMillis = parsedMillis;
        }
        countdownRemainingMillis = countdownTotalMillis;
        countdownEndElapsedRealtime = 0L;
        countdownAlertPlayed = false;
        countdownState = STATE_READY;
        stopCompletionAlert();
        updateCountdownUi();
    }

    private void playCompletionAlertOnce() {
        if (countdownAlertPlayed) {
            return;
        }
        countdownAlertPlayed = true;
        completionAlertCount++;
        try {
            stopCompletionAlert();
            Uri alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            if (alertUri != null) {
                completionRingtone = RingtoneManager.getRingtone(getApplicationContext(), alertUri);
                if (completionRingtone != null) {
                    completionRingtone.play();
                }
            }
        } catch (Exception ignored) {
            // Device/emulator may not have a default notification sound configured.
        }
    }

    private void stopCompletionAlert() {
        if (completionRingtone != null) {
            try {
                if (completionRingtone.isPlaying()) {
                    completionRingtone.stop();
                }
            } catch (Exception ignored) {
                // Safe cleanup.
            }
            completionRingtone = null;
        }
    }

    int getCompletionAlertCount() {
        return completionAlertCount;
    }

    boolean isCountdownAlertPlayed() {
        return countdownAlertPlayed;
    }

    private void cancelCountDownTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }

    private void updateCountdownUi() {
        tvCountdownDisplay.setText(TimerFormatter.formatMillis(countdownRemainingMillis));

        int progress = 0;
        if (countdownTotalMillis > 0L) {
            progress = (int) Math.min(
                    PROGRESS_MAX,
                    Math.max(0L, (countdownRemainingMillis * PROGRESS_MAX) / countdownTotalMillis)
            );
        }
        progressCountdown.setProgress(progress);

        boolean inputsEnabled = countdownState != STATE_RUNNING && countdownState != STATE_PAUSED;
        etMinutes.setEnabled(inputsEnabled);
        etSeconds.setEnabled(inputsEnabled);
        btnPreset1m.setEnabled(inputsEnabled);
        btnPreset5m.setEnabled(inputsEnabled);
        btnPreset15m.setEnabled(inputsEnabled);

        switch (countdownState) {
            case STATE_RUNNING:
                tvCountdownStatus.setText(R.string.status_running);
                btnCountdownStartPause.setText(R.string.action_pause);
                break;
            case STATE_PAUSED:
                tvCountdownStatus.setText(R.string.status_paused);
                btnCountdownStartPause.setText(R.string.action_resume);
                break;
            case STATE_FINISHED:
                tvCountdownStatus.setText(R.string.status_finished);
                btnCountdownStartPause.setText(R.string.action_start);
                break;
            case STATE_READY:
            default:
                tvCountdownStatus.setText(R.string.status_ready);
                btnCountdownStartPause.setText(R.string.action_start);
                break;
        }
    }

    private void onChronoStartPauseClicked() {
        if (chronoState == STATE_RUNNING) {
            chronoPausedOffsetMillis = Math.max(0L, SystemClock.elapsedRealtime() - chronometerWorkshop.getBase());
            chronometerWorkshop.stop();
            chronoState = STATE_PAUSED;
        } else {
            chronoBaseElapsedRealtime = SystemClock.elapsedRealtime() - chronoPausedOffsetMillis;
            chronometerWorkshop.setBase(chronoBaseElapsedRealtime);
            chronometerWorkshop.start();
            chronoState = STATE_RUNNING;
        }
        updateChronoUi();
    }

    private void resetChronometer() {
        chronometerWorkshop.stop();
        chronoPausedOffsetMillis = 0L;
        chronoBaseElapsedRealtime = SystemClock.elapsedRealtime();
        chronometerWorkshop.setBase(chronoBaseElapsedRealtime);
        chronoState = STATE_READY;
        updateChronoUi();
    }

    private void updateChronoUi() {
        switch (chronoState) {
            case STATE_RUNNING:
                tvChronoStatus.setText(R.string.status_running);
                btnChronoStartPause.setText(R.string.action_pause);
                break;
            case STATE_PAUSED:
                tvChronoStatus.setText(R.string.status_paused);
                btnChronoStartPause.setText(R.string.action_resume);
                break;
            case STATE_READY:
            default:
                tvChronoStatus.setText(R.string.status_ready);
                btnChronoStartPause.setText(R.string.action_start);
                break;
        }
    }

    private void restoreState(@NonNull Bundle savedInstanceState) {
        countdownTotalMillis = savedInstanceState.getLong(KEY_COUNTDOWN_TOTAL, DEFAULT_COUNTDOWN_MILLIS);
        countdownRemainingMillis = savedInstanceState.getLong(KEY_COUNTDOWN_REMAINING, countdownTotalMillis);
        countdownEndElapsedRealtime = savedInstanceState.getLong(KEY_COUNTDOWN_END_ELAPSED, 0L);
        countdownAlertPlayed = savedInstanceState.getBoolean(KEY_COUNTDOWN_ALERT_PLAYED, false);
        countdownState = savedInstanceState.getInt(KEY_COUNTDOWN_STATE, STATE_READY);

        if (countdownState == STATE_RUNNING) {
            long remaining = countdownEndElapsedRealtime - SystemClock.elapsedRealtime();
            if (remaining > 0L) {
                startCountdown(remaining);
            } else {
                countdownRemainingMillis = 0L;
                countdownState = STATE_FINISHED;
                // Do not play alert during activity recreation/rotation.
                countdownAlertPlayed = true;
                updateCountdownUi();
            }
        } else {
            updateCountdownUi();
        }

        chronoState = savedInstanceState.getInt(KEY_CHRONO_STATE, STATE_READY);
        chronoBaseElapsedRealtime = savedInstanceState.getLong(KEY_CHRONO_BASE, SystemClock.elapsedRealtime());
        chronoPausedOffsetMillis = savedInstanceState.getLong(KEY_CHRONO_PAUSED_OFFSET, 0L);

        if (chronoState == STATE_RUNNING) {
            chronometerWorkshop.setBase(chronoBaseElapsedRealtime);
            chronometerWorkshop.start();
        } else {
            chronometerWorkshop.setBase(SystemClock.elapsedRealtime() - chronoPausedOffsetMillis);
            chronometerWorkshop.stop();
        }
        updateChronoUi();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (countdownState == STATE_RUNNING) {
            countdownRemainingMillis = Math.max(0L, countdownEndElapsedRealtime - SystemClock.elapsedRealtime());
        }
        outState.putInt(KEY_COUNTDOWN_STATE, countdownState);
        outState.putLong(KEY_COUNTDOWN_TOTAL, countdownTotalMillis);
        outState.putLong(KEY_COUNTDOWN_REMAINING, countdownRemainingMillis);
        outState.putLong(KEY_COUNTDOWN_END_ELAPSED, countdownEndElapsedRealtime);
        outState.putBoolean(KEY_COUNTDOWN_ALERT_PLAYED, countdownAlertPlayed);

        if (chronoState == STATE_RUNNING) {
            chronoPausedOffsetMillis = Math.max(0L, SystemClock.elapsedRealtime() - chronometerWorkshop.getBase());
        }
        outState.putInt(KEY_CHRONO_STATE, chronoState);
        outState.putLong(KEY_CHRONO_BASE, chronoBaseElapsedRealtime);
        outState.putLong(KEY_CHRONO_PAUSED_OFFSET, chronoPausedOffsetMillis);
    }

    @Override
    protected void onDestroy() {
        cancelCountDownTimer();
        stopCompletionAlert();
        if (chronometerWorkshop != null) {
            chronometerWorkshop.stop();
        }
        super.onDestroy();
    }
}

