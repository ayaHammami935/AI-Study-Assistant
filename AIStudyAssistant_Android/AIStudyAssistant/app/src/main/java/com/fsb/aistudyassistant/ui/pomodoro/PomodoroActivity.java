package com.fsb.aistudyassistant.ui.pomodoro;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.fsb.aistudyassistant.R;
import com.fsb.aistudyassistant.data.model.PomodoroSessionRequest;
import com.fsb.aistudyassistant.data.network.ApiCallback;
import com.fsb.aistudyassistant.data.network.RetrofitClient;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PomodoroActivity extends AppCompatActivity {
    private static final int BREAK_MINUTES = 5;
    private TextView tvTimer;
    private EditText etWorkMinutes;
    private Button btnStartPause;
    private CountDownTimer timer;
    private long remainingMs = 0;
    private boolean running = false;
    private int workMinutes = 25;
    private Date startTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pomodoro);

        tvTimer = findViewById(R.id.tvTimer);
        etWorkMinutes = findViewById(R.id.etWorkMinutes);
        btnStartPause = findViewById(R.id.btnStartPause);
        Button btnReset = findViewById(R.id.btnReset);

        remainingMs = workMinutes * 60_000L;
        updateText();

        btnStartPause.setOnClickListener(v -> { if (running) pause(); else start(); });
        btnReset.setOnClickListener(v -> reset());
    }

    private void start() {
        if (remainingMs <= 0 || startTime == null) {
            try { workMinutes = Integer.parseInt(etWorkMinutes.getText().toString().trim()); }
            catch (NumberFormatException e) { workMinutes = 25; }
            if (workMinutes < 1) workMinutes = 25;
            if (remainingMs <= 0) remainingMs = workMinutes * 60_000L;
        }
        if (startTime == null) startTime = new Date();
        running = true;
        btnStartPause.setText("Pause");
        timer = new CountDownTimer(remainingMs, 1000) {
            @Override public void onTick(long ms) { remainingMs = ms; updateText(); }
            @Override public void onFinish() {
                remainingMs = 0; running = false; updateText();
                btnStartPause.setText("Demarrer");
                saveSession();
                Toast.makeText(PomodoroActivity.this, "Session terminee, pause de " + BREAK_MINUTES + " min", Toast.LENGTH_LONG).show();
                startTime = null;
            }
        }.start();
    }

    private void pause() {
        if (timer != null) timer.cancel();
        running = false;
        btnStartPause.setText("Reprendre");
    }

    private void reset() {
        if (timer != null) timer.cancel();
        running = false;
        startTime = null;
        try { workMinutes = Integer.parseInt(etWorkMinutes.getText().toString().trim()); }
        catch (NumberFormatException e) { workMinutes = 25; }
        if (workMinutes < 1) workMinutes = 25;
        remainingMs = workMinutes * 60_000L;
        btnStartPause.setText("Demarrer");
        updateText();
    }

    private void updateText() {
        long totalSec = remainingMs / 1000;
        tvTimer.setText(String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60));
    }

    private void saveSession() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        PomodoroSessionRequest req = new PomodoroSessionRequest(workMinutes, BREAK_MINUTES, true,
                f.format(startTime), f.format(new Date()));
        RetrofitClient.getApi().saveSession(req).enqueue(new ApiCallback<Void>() {
            @Override public void onSuccess(Void body) { }
            @Override public void onError(String message) {
                Toast.makeText(PomodoroActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
    }
}
