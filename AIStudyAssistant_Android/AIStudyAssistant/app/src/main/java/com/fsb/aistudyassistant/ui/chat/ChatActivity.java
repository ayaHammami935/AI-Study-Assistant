
package com.fsb.aistudyassistant.ui.chat;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.fsb.aistudyassistant.data.model.ChatRequest;
import com.fsb.aistudyassistant.data.model.ChatResponse;
import com.fsb.aistudyassistant.data.model.Conversation;
import com.fsb.aistudyassistant.data.model.ChatMessage;
import com.fsb.aistudyassistant.data.network.RetrofitClient;
import com.fsb.aistudyassistant.data.network.ApiService;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ChatActivity extends Activity {

    private Long noteId;
    private Long conversationId;

    private ApiService apiService;

    private LinearLayout rootLayout;
    private LinearLayout messagesLayout;
    private ScrollView messagesScroll;
    private EditText messageInput;
    private Button sendButton;
    private ProgressBar progressBar;
    private TextView titleText;

    private final List<Conversation> conversations = new ArrayList<>();
    private boolean loading = false;

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        noteId = getIntent().getLongExtra("noteId", -1L);

        if (noteId == -1L) {
            Toast.makeText(this, "Note introuvable", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        apiService = RetrofitClient.getApi();

        createInterface();
        loadConversations();
    }

    private void createInterface() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Color.rgb(248, 247, 252));
        rootLayout.setPadding(dp(12), dp(12), dp(12), dp(12));

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        titleText = new TextView(this);
        titleText.setText("Chat avec Gemini");
        titleText.setTextSize(20);
        titleText.setTypeface(null, Typeface.BOLD);
        titleText.setTextColor(Color.rgb(55, 45, 75));

        header.addView(titleText,
                new LinearLayout.LayoutParams(0, dp(50), 1));

        Button historyButton = new Button(this);
        historyButton.setText("Historique");
        historyButton.setOnClickListener(v -> showConversations());
        header.addView(historyButton);

        rootLayout.addView(header);

        // New conversation
        Button newChatButton = new Button(this);
        newChatButton.setText("+ Nouvelle conversation");
        newChatButton.setOnClickListener(v -> startNewConversation());
        rootLayout.addView(newChatButton);

        // Messages area
        messagesScroll = new ScrollView(this);
        messagesScroll.setFillViewport(true);

        messagesLayout = new LinearLayout(this);
        messagesLayout.setOrientation(LinearLayout.VERTICAL);
        messagesLayout.setPadding(dp(4), dp(12), dp(4), dp(12));

        messagesScroll.addView(messagesLayout);

        rootLayout.addView(messagesScroll,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        // Loading
        progressBar = new ProgressBar(this);
        progressBar.setVisibility(View.GONE);
        rootLayout.addView(progressBar);

        // Message composer
        LinearLayout composer = new LinearLayout(this);
        composer.setOrientation(LinearLayout.HORIZONTAL);
        composer.setGravity(Gravity.CENTER_VERTICAL);

        messageInput = new EditText(this);
        messageInput.setHint("Écris ton message...");
        messageInput.setTextSize(15);
        messageInput.setMinLines(1);
        messageInput.setMaxLines(4);

        composer.addView(messageInput,
                new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        sendButton = new Button(this);
        sendButton.setText("Envoyer");
        sendButton.setOnClickListener(v -> sendMessage());
        composer.addView(sendButton);

        rootLayout.addView(composer);

        setContentView(rootLayout);

        addWelcomeMessage();
    }

    private void addWelcomeMessage() {
        addMessageBubble(
                "Bonjour ! Je suis Gemini. Pose-moi tes questions sur cette note ou sur tes documents.",
                false
        );
    }

    private void addMessageBubble(String content, boolean isUser) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(isUser ? Gravity.END : Gravity.START);
        row.setPadding(0, dp(5), 0, dp(5));

        TextView bubble = new TextView(this);
        bubble.setText(content);
        bubble.setTextSize(15);
        bubble.setTextColor(isUser ? Color.WHITE : Color.rgb(45, 45, 55));
        bubble.setPadding(dp(14), dp(11), dp(14), dp(11));
        bubble.setBackgroundColor(
                isUser ? Color.rgb(117, 86, 170) : Color.WHITE
        );

        LinearLayout.LayoutParams bubbleParams =
                new LinearLayout.LayoutParams(
                        (int) (getResources().getDisplayMetrics().widthPixels * 0.78),
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        row.addView(bubble, bubbleParams);
        messagesLayout.addView(row);

        messagesScroll.post(() ->
                messagesScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void sendMessage() {
        if (loading) return;

        String message = messageInput.getText().toString().trim();

        if (message.isEmpty()) {
            messageInput.setError("Écris un message");
            return;
        }

        setLoading(true);

        ChatRequest request = new ChatRequest(
                noteId,
                conversationId,
                message
        );

        apiService.sendChatMessage(request).enqueue(
                new Callback<ChatResponse>() {
                    @Override
                    public void onResponse(
                            Call<ChatResponse> call,
                            Response<ChatResponse> response) {

                        setLoading(false);

                        if (!response.isSuccessful() || response.body() == null) {
                            showError("Impossible d'envoyer le message.");
                            return;
                        }

                        ChatResponse result = response.body();

                        conversationId = result.getConversationId();

                        messageInput.setText("");

                        ((InputMethodManager) getSystemService(
                                Context.INPUT_METHOD_SERVICE))
                                .hideSoftInputFromWindow(
                                        messageInput.getWindowToken(), 0);

                        addMessageBubble(message, true);
                        addMessageBubble(result.getReply(), false);

                        loadConversations();
                    }

                    @Override
                    public void onFailure(Call<ChatResponse> call, Throwable t) {
                        setLoading(false);
                        showError("Erreur réseau : " + t.getMessage());
                    }
                }
        );
    }

    private void loadConversations() {
        apiService.getConversations(noteId).enqueue(
                new Callback<List<Conversation>>() {
                    @Override
                    public void onResponse(
                            Call<List<Conversation>> call,
                            Response<List<Conversation>> response) {

                        if (response.isSuccessful() && response.body() != null) {
                            conversations.clear();
                            conversations.addAll(response.body());
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<Conversation>> call, Throwable t) {
                        showError("Impossible de charger l'historique.");
                    }
                }
        );
    }

    private void showConversations() {
        if (conversations.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("Historique")
                    .setMessage("Aucune conversation enregistrée.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        ListView listView = new ListView(this);
        List<String> titles = new ArrayList<>();

        for (Conversation conversation : conversations) {
            String title = conversation.getTitle();
            titles.add(title == null || title.trim().isEmpty()
                    ? "Conversation sans titre" : title);
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                titles
        );

        listView.setAdapter(adapter);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Mes conversations")
                .setView(listView)
                .setNegativeButton("Fermer", null)
                .create();

        listView.setOnItemClickListener((parent, view, position, id) -> {
            Conversation selected = conversations.get(position);
            dialog.dismiss();
            openConversation(selected.getId());
        });

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            Conversation selected = conversations.get(position);
            showDeleteConfirmation(selected);
            dialog.dismiss();
            return true;
        });

        dialog.show();
    }

    private void openConversation(Long id) {
        if (id == null) return;

        conversationId = id;
        messagesLayout.removeAllViews();
        setLoading(true);

        apiService.getChatMessages(id).enqueue(
                new Callback<List<ChatMessage>>() {
                    @Override
                    public void onResponse(
                            Call<List<ChatMessage>> call,
                            Response<List<ChatMessage>> response) {

                        setLoading(false);

                        if (!response.isSuccessful() || response.body() == null) {
                            showError("Impossible d'ouvrir cette conversation.");
                            return;
                        }

                        for (ChatMessage message : response.body()) {
                            boolean isUser = "USER".equalsIgnoreCase(message.getRole());
                            addMessageBubble(message.getContent(), isUser);
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<ChatMessage>> call, Throwable t) {
                        setLoading(false);
                        showError("Erreur lors du chargement des messages.");
                    }
                }
        );
    }

    private void startNewConversation() {
        conversationId = null;
        messagesLayout.removeAllViews();
        addWelcomeMessage();
        messageInput.setText("");
        titleText.setText("Nouvelle conversation");
    }

    private void showDeleteConfirmation(Conversation conversation) {
        new AlertDialog.Builder(this)
                .setTitle("Supprimer la conversation")
                .setMessage("Voulez-vous vraiment supprimer cette conversation ?")
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Supprimer", (dialog, which) ->
                        deleteConversation(conversation.getId()))
                .show();
    }

    private void deleteConversation(Long id) {
        apiService.deleteConversation(id).enqueue(
                new Callback<Void>() {
                    @Override
                    public void onResponse(
                            Call<Void> call, Response<Void> response) {

                        if (response.isSuccessful()) {
                            if (id.equals(conversationId)) {
                                startNewConversation();
                            }

                            loadConversations();
                            Toast.makeText(
                                    ChatActivity.this,
                                    "Conversation supprimée",
                                    Toast.LENGTH_SHORT
                            ).show();
                        } else {
                            showError("Impossible de supprimer la conversation.");
                        }
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        showError("Erreur réseau lors de la suppression.");
                    }
                }
        );
    }

    private void setLoading(boolean value) {
        loading = value;
        progressBar.setVisibility(value ? View.VISIBLE : View.GONE);
        sendButton.setEnabled(!value);
        messageInput.setEnabled(!value);
    }

    private void showError(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
