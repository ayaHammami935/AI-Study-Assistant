package com.fsb.aistudyassistant.ui.notes;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.view.View;

import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.AutoCompleteTextView;
import android.widget.Toast;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.fsb.aistudyassistant.R;
import com.fsb.aistudyassistant.data.model.*;
import com.fsb.aistudyassistant.data.network.ApiCallback;
import com.fsb.aistudyassistant.data.network.RetrofitClient;
import com.fsb.aistudyassistant.ui.flashcards.FlashcardsActivity;
import com.fsb.aistudyassistant.ui.quiz.QuizActivity;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import com.fsb.aistudyassistant.ui.chat.ChatActivity;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;


public class NoteEditorActivity extends AppCompatActivity {

    private static final int REQUEST_PICK_ATTACHMENT = 1001;

    private AutoCompleteTextView spinnerSubject;
    private ArrayAdapter<String> subjectAdapter;

    private EditText etTitle, etContent;

    private Button btnSave, btnDelete;
    private Button btnSummary, btnQuiz, btnFlashcards;
    private Button btnAddAttachment, btnChatGemini;

    private LinearLayout layoutAttachments;

    private Long noteId = null;

    private final List<Subject> subjects = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_editor);

        spinnerSubject = findViewById(R.id.spinnerSubject);
        etTitle = findViewById(R.id.etTitle);
        etContent = findViewById(R.id.etContent);

        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);
        btnSummary = findViewById(R.id.btnSummary);
        btnQuiz = findViewById(R.id.btnQuiz);
        btnFlashcards = findViewById(R.id.btnFlashcards);

        btnAddAttachment = findViewById(R.id.btnAddAttachment);
        btnChatGemini = findViewById(R.id.btnChatGemini);
        btnChatGemini.setOnClickListener(v -> openGeminiChat());
        layoutAttachments = findViewById(R.id.layoutAttachments);

        if (getIntent().hasExtra("noteId")) {
            long id = getIntent().getLongExtra("noteId", -1L);

            if (id != -1L) {
                noteId = id;
            }
        }

        if (noteId == null) {
            btnDelete.setVisibility(View.GONE);

            btnSummary.setEnabled(false);
            btnQuiz.setEnabled(false);
            btnFlashcards.setEnabled(false);

            btnAddAttachment.setEnabled(false);
            btnChatGemini.setEnabled(false);

        } else {
            // Chat Gemini sera activé après son implémentation.
            btnChatGemini.setEnabled(true);
        }

        loadSubjects();

        btnSave.setOnClickListener(v -> saveNote());
        btnDelete.setOnClickListener(v -> deleteNote());

        btnSummary.setOnClickListener(v -> summarizeNote());
        btnQuiz.setOnClickListener(v -> generateQuiz());
        btnFlashcards.setOnClickListener(v -> generateFlashcards());

        btnAddAttachment.setOnClickListener(v -> openFilePicker());
    }

    // ---------------- LOAD SUBJECTS ----------------

    private void loadSubjects() {

        RetrofitClient.getApi().getSubjects()
                .enqueue(new ApiCallback<List<Subject>>() {

                    @Override
                    public void onSuccess(List<Subject> list) {

                        subjects.clear();

                        if (list != null) {
                            subjects.addAll(list);
                        }

                        List<String> names = new ArrayList<>();

                        for (Subject s : subjects) {
                            names.add(s.name);
                        }

                        subjectAdapter = new ArrayAdapter<>(
                                NoteEditorActivity.this,
                                android.R.layout.simple_dropdown_item_1line,
                                names
                        );

                        spinnerSubject.setAdapter(subjectAdapter);
                        spinnerSubject.setThreshold(1);

                        if (noteId != null) {
                            loadNote();
                        }
                    }

                    @Override
                    public void onError(String message) {

                        Toast.makeText(
                                NoteEditorActivity.this,
                                message,
                                Toast.LENGTH_SHORT
                        ).show();

                        if (noteId != null) {
                            loadNote();
                        }
                    }
                });
    }

    // ---------------- LOAD NOTE ----------------

    private void loadNote() {

        if (noteId == null) return;

        RetrofitClient.getApi().getNote(noteId)
                .enqueue(new ApiCallback<Note>() {

                    @Override
                    public void onSuccess(Note note) {

                        if (note == null) return;

                        etTitle.setText(note.title);
                        etContent.setText(note.content);

                        if (note.subjectName != null) {
                            spinnerSubject.setText(note.subjectName, false);
                        }

                        loadAttachments();
                    }

                    @Override
                    public void onError(String message) {

                        Toast.makeText(
                                NoteEditorActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // ---------------- SAVE NOTE ----------------

    private void saveNote() {

        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();
        String subjectName = spinnerSubject.getText().toString().trim();

        if (title.isEmpty()) {

            Toast.makeText(
                    this,
                    "Le titre ne peut pas etre vide",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        btnSave.setEnabled(false);

        if (subjectName.isEmpty()) {
            saveNoteWithSubject(title, content, null);
            return;
        }

        // Vérifier si la matière existe déjà
        for (Subject subject : subjects) {

            if (subject.name != null &&
                    subject.name.trim().equalsIgnoreCase(subjectName)) {

                saveNoteWithSubject(title, content, subject.id);
                return;
            }
        }

        // Créer une nouvelle matière
        SubjectRequest request =
                new SubjectRequest(subjectName, "#2E75B6");

        RetrofitClient.getApi().createSubject(request)
                .enqueue(new ApiCallback<Subject>() {

                    @Override
                    public void onSuccess(Subject newSubject) {

                        if (newSubject == null || newSubject.id == null) {

                            btnSave.setEnabled(true);

                            Toast.makeText(
                                    NoteEditorActivity.this,
                                    "Erreur lors de la création de la matière",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        subjects.add(newSubject);

                        if (subjectAdapter != null) {
                            subjectAdapter.add(newSubject.name);
                            subjectAdapter.notifyDataSetChanged();
                        }

                        saveNoteWithSubject(
                                title,
                                content,
                                newSubject.id
                        );
                    }

                    @Override
                    public void onError(String message) {

                        btnSave.setEnabled(true);

                        Toast.makeText(
                                NoteEditorActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void saveNoteWithSubject(
            String title,
            String content,
            Long subjectId) {

        NoteRequest req = new NoteRequest(title, content, subjectId);

        if (noteId == null) {

            RetrofitClient.getApi().createNote(req)
                    .enqueue(new ApiCallback<Note>() {

                        @Override
                        public void onSuccess(Note body) {

                            btnSave.setEnabled(true);

                            if (body == null || body.id == null) {

                                Toast.makeText(
                                        NoteEditorActivity.this,
                                        "Erreur: impossible de récupérer la note",
                                        Toast.LENGTH_LONG
                                ).show();

                                return;
                            }

                            noteId = body.id;

                            btnDelete.setVisibility(View.VISIBLE);

                            btnSummary.setEnabled(true);
                            btnQuiz.setEnabled(true);
                            btnFlashcards.setEnabled(true);

                            btnAddAttachment.setEnabled(true);

                            // Chat Gemini sera activé après son implémentation.
                            btnChatGemini.setEnabled(false);

                            Toast.makeText(
                                    NoteEditorActivity.this,
                                    "Note créée",
                                    Toast.LENGTH_SHORT
                            ).show();

                            loadAttachments();
                        }

                        @Override
                        public void onError(String message) {

                            btnSave.setEnabled(true);

                            Toast.makeText(
                                    NoteEditorActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });

        } else {

            RetrofitClient.getApi().updateNote(noteId, req)
                    .enqueue(new ApiCallback<Note>() {

                        @Override
                        public void onSuccess(Note body) {

                            btnSave.setEnabled(true);

                            Toast.makeText(
                                    NoteEditorActivity.this,
                                    "Note mise à jour",
                                    Toast.LENGTH_SHORT
                            ).show();

                            // On reste dans la page pour gérer les pièces jointes.
                        }

                        @Override
                        public void onError(String message) {

                            btnSave.setEnabled(true);

                            Toast.makeText(
                                    NoteEditorActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });
        }
    }

    // ---------------- DELETE NOTE ----------------

    private void deleteNote() {

        if (noteId == null) return;

        new AlertDialog.Builder(this)
                .setTitle("Supprimer la note")
                .setMessage("Voulez-vous vraiment supprimer cette note ?")
                .setPositiveButton("Oui", (dialog, which) -> {

                    btnDelete.setEnabled(false);

                    RetrofitClient.getApi().deleteNote(noteId)
                            .enqueue(new ApiCallback<Void>() {

                                @Override
                                public void onSuccess(Void body) {

                                    Toast.makeText(
                                            NoteEditorActivity.this,
                                            "Note supprimée",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    finish();
                                }

                                @Override
                                public void onError(String message) {

                                    btnDelete.setEnabled(true);

                                    Toast.makeText(
                                            NoteEditorActivity.this,
                                            message,
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            });

                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    // ---------------- AI SUMMARY ----------------

    private void summarizeNote() {

        if (noteId == null) return;

        btnSummary.setEnabled(false);

        RetrofitClient.getApi()
                .summarize(new SummarizeRequest(noteId, "standard"))
                .enqueue(new ApiCallback<SummaryResponse>() {

                    @Override
                    public void onSuccess(SummaryResponse res) {

                        btnSummary.setEnabled(true);

                        if (res == null || res.content == null) return;

                        new AlertDialog.Builder(NoteEditorActivity.this)
                                .setTitle("Résumé IA")
                                .setMessage(res.content)
                                .setPositiveButton("Fermer", null)
                                .show();
                    }

                    @Override
                    public void onError(String message) {

                        btnSummary.setEnabled(true);

                        Toast.makeText(
                                NoteEditorActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // ---------------- AI QUIZ ----------------

    private void generateQuiz() {

        if (noteId == null) return;

        btnQuiz.setEnabled(false);

        RetrofitClient.getApi()
                .generateQuiz(new QuizRequest(noteId, 5))
                .enqueue(new ApiCallback<Quiz>() {

                    @Override
                    public void onSuccess(Quiz quiz) {

                        btnQuiz.setEnabled(true);

                        if (quiz == null) return;

                        Intent i = new Intent(
                                NoteEditorActivity.this,
                                QuizActivity.class
                        );

                        i.putExtra("quiz", new Gson().toJson(quiz));
                        startActivity(i);
                    }

                    @Override
                    public void onError(String message) {

                        btnQuiz.setEnabled(true);

                        Toast.makeText(
                                NoteEditorActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // ---------------- AI FLASHCARDS ----------------

    private void generateFlashcards() {

        if (noteId == null) return;

        btnFlashcards.setEnabled(false);

        RetrofitClient.getApi()
                .generateFlashcards(new FlashcardRequest(noteId, 5))
                .enqueue(new ApiCallback<FlashcardDeck>() {

                    @Override
                    public void onSuccess(FlashcardDeck deck) {

                        btnFlashcards.setEnabled(true);

                        if (deck == null) return;

                        Intent i = new Intent(
                                NoteEditorActivity.this,
                                FlashcardsActivity.class
                        );

                        i.putExtra("deck", new Gson().toJson(deck));
                        startActivity(i);
                    }

                    @Override
                    public void onError(String message) {

                        btnFlashcards.setEnabled(true);

                        Toast.makeText(
                                NoteEditorActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // ---------------- FILE PICKER ----------------

    private void openFilePicker() {

        if (noteId == null) {

            Toast.makeText(
                    this,
                    "Enregistre la note avant d'ajouter des fichiers",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");

        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/pdf",
                "image/jpeg",
                "image/png"
        });

        startActivityForResult(intent, REQUEST_PICK_ATTACHMENT);
    }

    // ---------------- FILE PICKER RESULT ----------------

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_PICK_ATTACHMENT
                && resultCode == RESULT_OK
                && data != null
                && data.getData() != null) {

            Uri uri = data.getData();
            uploadSelectedFile(uri);
        }
    }

    // ---------------- UPLOAD ATTACHMENT ----------------

    private void uploadSelectedFile(Uri uri) {

        try {

            String mimeType = getContentResolver().getType(uri);

            if (mimeType == null ||
                    !(mimeType.equals("application/pdf")
                            || mimeType.equals("image/jpeg")
                            || mimeType.equals("image/png"))) {

                Toast.makeText(
                        this,
                        "Format non supporté",
                        Toast.LENGTH_SHORT
                ).show();

                return;
            }

            String fileName = getFileName(uri);

            if (fileName == null) {
                fileName = "attachment";
            }

            byte[] fileBytes;

            try (InputStream inputStream =
                         getContentResolver().openInputStream(uri);
                 ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {

                if (inputStream == null) {

                    Toast.makeText(
                            this,
                            "Impossible de lire le fichier",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                byte[] bytes = new byte[8192];
                int count;

                while ((count = inputStream.read(bytes)) != -1) {

                    buffer.write(bytes, 0, count);

                    if (buffer.size() > 10 * 1024 * 1024) {

                        Toast.makeText(
                                this,
                                "Le fichier dépasse 10 MB",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }
                }

                fileBytes = buffer.toByteArray();
            }

            RequestBody requestBody = RequestBody.create(
                    MediaType.parse(mimeType),
                    fileBytes
            );

            MultipartBody.Part part =
                    MultipartBody.Part.createFormData(
                            "file",
                            fileName,
                            requestBody
                    );

            btnAddAttachment.setEnabled(false);

            RetrofitClient.getApi()
                    .uploadAttachment(noteId, part)
                    .enqueue(new ApiCallback<Attachment>() {

                        @Override
                        public void onSuccess(Attachment body) {

                            btnAddAttachment.setEnabled(true);

                            Toast.makeText(
                                    NoteEditorActivity.this,
                                    "Fichier ajouté avec succès",
                                    Toast.LENGTH_SHORT
                            ).show();

                            loadAttachments();
                        }

                        @Override
                        public void onError(String message) {

                            btnAddAttachment.setEnabled(true);

                            Toast.makeText(
                                    NoteEditorActivity.this,
                                    message,
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    });

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Erreur: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // ---------------- GET FILE NAME ----------------

    private String getFileName(Uri uri) {

        String result = null;

        try (Cursor cursor = getContentResolver()
                .query(uri, null, null, null, null)) {

            if (cursor != null && cursor.moveToFirst()) {

                int index = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME
                );

                if (index >= 0) {
                    result = cursor.getString(index);
                }
            }

        } catch (Exception e) {
            return null;
        }

        return result;
    }

    // ---------------- LOAD ATTACHMENTS ----------------

    private void loadAttachments() {

        if (noteId == null) return;

        RetrofitClient.getApi()
                .getAttachments(noteId)
                .enqueue(new ApiCallback<List<Attachment>>() {

                    @Override
                    public void onSuccess(List<Attachment> attachments) {

                        layoutAttachments.removeAllViews();

                        if (attachments == null || attachments.isEmpty()) {

                            TextView empty = new TextView(
                                    NoteEditorActivity.this
                            );

                            empty.setText("Aucun fichier ajouté");

                            layoutAttachments.addView(empty);

                            return;
                        }

                        for (Attachment attachment : attachments) {

                            addAttachmentRow(attachment);
                        }
                    }

                    @Override
                    public void onError(String message) {

                        Toast.makeText(
                                NoteEditorActivity.this,
                                message,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    // ---------------- ATTACHMENT ROW ----------------

    private void addAttachmentRow(Attachment attachment) {

        LinearLayout row = new LinearLayout(this);

        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(8, 8, 8, 8);

        TextView name = new TextView(this);

        name.setText("📎 " + attachment.fileName);
        name.setTextSize(14);

        name.setLayoutParams(new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1
        ));

        Button delete = new Button(this);

        delete.setText("Supprimer");

        delete.setOnClickListener(
                v -> deleteAttachment(attachment.id)
        );

        row.addView(name);
        row.addView(delete);

        layoutAttachments.addView(row);
    }

    // ---------------- DELETE ATTACHMENT ----------------

    private void deleteAttachment(Long attachmentId) {

        new AlertDialog.Builder(this)
                .setTitle("Supprimer le fichier")
                .setMessage("Voulez-vous supprimer ce fichier ?")
                .setPositiveButton("Oui", (dialog, which) -> {

                    RetrofitClient.getApi()
                            .deleteAttachment(attachmentId)
                            .enqueue(new ApiCallback<Void>() {

                                @Override
                                public void onSuccess(Void body) {

                                    Toast.makeText(
                                            NoteEditorActivity.this,
                                            "Fichier supprimé",
                                            Toast.LENGTH_SHORT
                                    ).show();

                                    loadAttachments();
                                }

                                @Override
                                public void onError(String message) {

                                    Toast.makeText(
                                            NoteEditorActivity.this,
                                            message,
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            });

                })
                .setNegativeButton("Annuler", null)
                .show();
    }
    private void openGeminiChat() {
        if (noteId == null) {
            Toast.makeText(this,
                    "Enregistre la note avant d'ouvrir le chat",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(
                NoteEditorActivity.this,
                ChatActivity.class
        );

        intent.putExtra("noteId", noteId);
        startActivity(intent);
    }
}
