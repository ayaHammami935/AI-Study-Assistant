package com.fsb.aistudyassistant.ui.flashcards;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.fsb.aistudyassistant.R;
import com.fsb.aistudyassistant.data.model.Flashcard;
import com.fsb.aistudyassistant.data.model.FlashcardDeck;
import com.fsb.aistudyassistant.data.model.MasteredRequest;
import com.fsb.aistudyassistant.data.network.ApiCallback;
import com.fsb.aistudyassistant.data.network.RetrofitClient;
import com.google.gson.Gson;

public class FlashcardsActivity extends AppCompatActivity {
    private FlashcardDeck deck;
    private int index = 0;
    private boolean showingAnswer = false;
    private TextView tvProgress, tvCardSide, tvCardText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_flashcards);

        deck = new Gson().fromJson(getIntent().getStringExtra("deck"), FlashcardDeck.class);
        if (deck == null || deck.cards == null || deck.cards.isEmpty()) {
            Toast.makeText(this, "Aucune flashcard", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        tvProgress = findViewById(R.id.tvCardProgress);
        tvCardSide = findViewById(R.id.tvCardSide);
        tvCardText = findViewById(R.id.tvCardText);

        findViewById(R.id.cardFlash).setOnClickListener(v -> { showingAnswer = !showingAnswer; render(); });
        ((Button) findViewById(R.id.btnReview)).setOnClickListener(v -> next());
        ((Button) findViewById(R.id.btnKnown)).setOnClickListener(v -> {
            Flashcard c = deck.cards.get(index);
            c.mastered = true;
            RetrofitClient.getApi().markMastered(c.id, new MasteredRequest(true))
                    .enqueue(new ApiCallback<Flashcard>() {
                        @Override public void onSuccess(Flashcard body) { }
                    });
            next();
        });
        render();
    }

    private void render() {
        Flashcard c = deck.cards.get(index);
        tvProgress.setText((index + 1) + " / " + deck.cards.size());
        tvCardSide.setText(showingAnswer ? "REPONSE" : "QUESTION");
        tvCardText.setText(showingAnswer ? c.answer : c.question);
    }

    private void next() {
        if (index < deck.cards.size() - 1) {
            index++;
            showingAnswer = false;
            render();
        } else {
            Toast.makeText(this, "Revision terminee", Toast.LENGTH_LONG).show();
            finish();
        }
    }
}
