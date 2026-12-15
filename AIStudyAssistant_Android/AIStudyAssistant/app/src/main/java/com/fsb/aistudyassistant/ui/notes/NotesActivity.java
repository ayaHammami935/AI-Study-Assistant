package com.fsb.aistudyassistant.ui.notes;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.fsb.aistudyassistant.R;
import com.fsb.aistudyassistant.data.local.TokenManager;
import com.fsb.aistudyassistant.data.model.Note;
import com.fsb.aistudyassistant.data.network.ApiCallback;
import com.fsb.aistudyassistant.data.network.RetrofitClient;
import com.fsb.aistudyassistant.ui.auth.LoginActivity;
import com.fsb.aistudyassistant.ui.dashboard.DashboardActivity;
import com.fsb.aistudyassistant.ui.pomodoro.PomodoroActivity;
import java.util.List;

public class NotesActivity extends AppCompatActivity {
    private NoteAdapter adapter;
    private EditText etSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes);

        etSearch = findViewById(R.id.etSearch);
        RecyclerView rv = findViewById(R.id.rvNotes);
        adapter = new NoteAdapter(note -> {
            Intent i = new Intent(this, NoteEditorActivity.class);
            i.putExtra("noteId", note.id);
            startActivity(i);
        });
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.fabAddNote).setOnClickListener(v ->
                startActivity(new Intent(this, NoteEditorActivity.class)));
        ((Button) findViewById(R.id.btnDashboard)).setOnClickListener(v ->
                startActivity(new Intent(this, DashboardActivity.class)));
        ((Button) findViewById(R.id.btnPomodoro)).setOnClickListener(v ->
                startActivity(new Intent(this, PomodoroActivity.class)));
        ((Button) findViewById(R.id.btnLogout)).setOnClickListener(v -> {
            new TokenManager(this).clear();
            Intent i = new Intent(this, LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });

        etSearch.setOnEditorActionListener((tv, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) { loadNotes(); return true; }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotes();
    }

    private void loadNotes() {
        String q = etSearch.getText().toString().trim();
        RetrofitClient.getApi().getNotes(q.isEmpty() ? null : q, null)
                .enqueue(new ApiCallback<List<Note>>() {
                    @Override public void onSuccess(List<Note> body) { adapter.setItems(body); }
                    @Override public void onError(String message) {
                        Toast.makeText(NotesActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }
}
