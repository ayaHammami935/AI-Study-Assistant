package com.fsb.aistudyassistant.ui.dashboard;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.fsb.aistudyassistant.R;
import com.fsb.aistudyassistant.data.model.StatsResponse;
import com.fsb.aistudyassistant.data.network.ApiCallback;
import com.fsb.aistudyassistant.data.network.RetrofitClient;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        final TextView tvNotes = findViewById(R.id.tvTotalNotes);
        final TextView tvQuizzes = findViewById(R.id.tvTotalQuizzes);
        final TextView tvAvg = findViewById(R.id.tvAverageScore);
        final TextView tvPomo = findViewById(R.id.tvTotalPomodoros);
        final TextView tvMinutes = findViewById(R.id.tvStudyMinutes);
        final TextView tvMastered = findViewById(R.id.tvFlashcardsMastered);

        RetrofitClient.getApi().getStats().enqueue(new ApiCallback<StatsResponse>() {
            @Override public void onSuccess(StatsResponse s) {
                if (s == null) return;
                tvNotes.setText(String.valueOf(s.totalNotes));
                tvQuizzes.setText(String.valueOf(s.totalQuizzes));
                tvAvg.setText(String.format(Locale.US, "%.0f %%", s.averageScore));
                tvPomo.setText(String.valueOf(s.totalPomodoros));
                tvMinutes.setText(s.totalStudyMinutes + " min");
                tvMastered.setText(String.valueOf(s.totalFlashcardsMastered));
            }
            @Override public void onError(String message) {
                Toast.makeText(DashboardActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
