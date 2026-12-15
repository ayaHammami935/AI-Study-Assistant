package com.fsb.aistudyassistant.ui.quiz;

import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.fsb.aistudyassistant.R;
import com.fsb.aistudyassistant.data.model.*;
import com.fsb.aistudyassistant.data.network.ApiCallback;
import com.fsb.aistudyassistant.data.network.RetrofitClient;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.List;

public class QuizActivity extends AppCompatActivity {
    private Quiz quiz;
    private int index = 0;
    private final List<QuizAttemptRequest.Item> answers = new ArrayList<>();
    private TextView tvProgress, tvQuestion;
    private RadioGroup rgOptions;
    private RadioButton rbA, rbB, rbC, rbD;
    private Button btnNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);

        quiz = new Gson().fromJson(getIntent().getStringExtra("quiz"), Quiz.class);
        if (quiz == null || quiz.questions == null || quiz.questions.isEmpty()) {
            Toast.makeText(this, "Quiz vide", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        tvProgress = findViewById(R.id.tvQuizProgress);
        tvQuestion = findViewById(R.id.tvQuestion);
        rgOptions = findViewById(R.id.rgOptions);
        rbA = findViewById(R.id.rbA); rbB = findViewById(R.id.rbB);
        rbC = findViewById(R.id.rbC); rbD = findViewById(R.id.rbD);
        btnNext = findViewById(R.id.btnNext);

        btnNext.setOnClickListener(v -> next());
        showQuestion();
    }

    private void showQuestion() {
        QuizQuestion q = quiz.questions.get(index);
        tvProgress.setText("Question " + (index + 1) + " / " + quiz.questions.size());
        tvQuestion.setText(q.questionText);
        rbA.setText("A. " + q.optionA);
        rbB.setText("B. " + q.optionB);
        rbC.setText("C. " + q.optionC);
        rbD.setText("D. " + q.optionD);
        rgOptions.clearCheck();
        btnNext.setText(index == quiz.questions.size() - 1 ? "Terminer" : "Suivant");
    }

    private void next() {
        int id = rgOptions.getCheckedRadioButtonId();
        if (id == -1) { Toast.makeText(this, "Choisis une reponse", Toast.LENGTH_SHORT).show(); return; }
        String letter = id == R.id.rbA ? "A" : id == R.id.rbB ? "B" : id == R.id.rbC ? "C" : "D";
        answers.add(new QuizAttemptRequest.Item(quiz.questions.get(index).id, letter));

        if (index < quiz.questions.size() - 1) {
            index++;
            showQuestion();
        } else {
            submit();
        }
    }

    private void submit() {
        btnNext.setEnabled(false);
        RetrofitClient.getApi().submitAttempt(quiz.id, new QuizAttemptRequest(answers))
                .enqueue(new ApiCallback<QuizAttemptResult>() {
                    @Override public void onSuccess(QuizAttemptResult r) {
                        if (r == null) return;
                        StringBuilder sb = new StringBuilder();
                        sb.append("Score : ").append(r.score).append(" / ").append(r.total).append("\n\n");
                        if (r.answers != null) {
                            int n = 1;
                            for (QuizAttemptResult.AnswerResult a : r.answers) {
                                sb.append(n++).append(". ")
                                  .append(a.correct ? "Correct" : "Faux (bonne reponse : " + a.correctAnswer + ")");
                                if (a.explanation != null && !a.correct) sb.append("\n   ").append(a.explanation);
                                sb.append("\n");
                            }
                        }
                        new AlertDialog.Builder(QuizActivity.this)
                                .setTitle("Resultat").setMessage(sb.toString())
                                .setCancelable(false)
                                .setPositiveButton("Fermer", (d, w) -> finish()).show();
                    }
                    @Override public void onError(String message) {
                        btnNext.setEnabled(true);
                        Toast.makeText(QuizActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }
}
