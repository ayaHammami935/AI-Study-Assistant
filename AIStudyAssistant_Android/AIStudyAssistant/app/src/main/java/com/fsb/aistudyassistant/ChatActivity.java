
package com.fsb.aistudyassistant;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.fsb.aistudyassistant.data.model.ChatMessage;
import com.fsb.aistudyassistant.data.model.ChatRequest;
import com.fsb.aistudyassistant.data.model.ChatResponse;
import com.fsb.aistudyassistant.data.network.ApiCallback;
import com.fsb.aistudyassistant.data.network.RetrofitClient;

import java.util.List;

public class ChatActivity extends AppCompatActivity {

    private LinearLayout messagesContainer;
    private EditText inputMessage;
    private Button sendButton;
    private ScrollView scrollView;

    private Long noteId;
    private Long conversationId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        noteId = getIntent().getLongExtra("noteId", -1L);

        if (noteId == -1L) {
            Toast.makeText(this, "Note introuvable", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        long id = getIntent().getLongExtra("conversationId", -1L);
        conversationId = id == -1L ? null : id;

        createInterface();

        if (conversationId != null) {
            loadHistory();
        } else {
            addMessage("Gemini",
                    "Bonjour ! Je suis ton assistant d'étude. Pose-moi une question sur ton cours.");
        }
    }

    private void createInterface() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(12));

        TextView title = new TextView(this);
        title.setText("Chat avec Gemini");
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, dp(8), 0, dp(16));
        root.addView(title);

        scrollView = new ScrollView(this);

        messagesContainer = new LinearLayout(this);
        messagesContainer.setOrientation(LinearLayout.VERTICAL);
        messagesContainer.setPadding(dp(4), dp(4), dp(4), dp(12));

        scrollView.addView(messagesContainer);

        root.addView(scrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1
        ));

        LinearLayout inputLayout = new LinearLayout(this);
        inputLayout.setOrientation(LinearLayout.HORIZONTAL);
        inputLayout.setGravity(Gravity.CENTER_VERTICAL);

        inputMessage = new EditText(this);
        inputMessage.setHint("Écris ton message...");
        inputMessage.setMinLines(1);
        inputMessage.setMaxLines(4);
        inputMessage.setPadding(dp(12), dp(8), dp(12), dp(8));

        inputLayout.addView(inputMessage, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1
        ));

        sendButton = new Button(this);
        sendButton.setText("Envoyer");

        inputLayout.addView(sendButton);

        root.addView(inputLayout);

        setContentView(root);

        sendButton.setOnClickListener(v -> sendMessage());
    }

    private void sendMessage() {

        String message = inputMessage.getText().toString().trim();

        if (message.isEmpty()) {
            inputMessage.setError("Écris un message");
            return;
        }

        sendButton.setEnabled(false);

        ChatRequest request = new ChatRequest(
                noteId,
                conversationId,
                message
        );

        RetrofitClient.getApi().sendChatMessage(request)
                .enqueue(new ApiCallback<ChatResponse>() {

                    @Override
                    public void onSuccess(ChatResponse response) {

                        conversationId = response.getConversationId();

                        addMessage("Toi", message);
                        addMessage("Gemini", response.getReply());

                        inputMessage.setText("");
                        sendButton.setEnabled(true);
                    }

                    @Override
                    public void onError(String message) {

                        sendButton.setEnabled(true);

                        Toast.makeText(
                                ChatActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void loadHistory() {

        RetrofitClient.getApi()
                .getChatMessages(conversationId)
                .enqueue(new ApiCallback<List<ChatMessage>>() {

                    @Override
                    public void onSuccess(List<ChatMessage> messages) {

                        messagesContainer.removeAllViews();

                        for (ChatMessage message : messages) {

                            String sender = "USER".equalsIgnoreCase(
                                    message.getRole()
                            ) ? "Toi" : "Gemini";

                            addMessage(sender, message.getContent());
                        }

                        scrollToBottom();
                    }

                    @Override
                    public void onError(String message) {

                        Toast.makeText(
                                ChatActivity.this,
                                message,
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void addMessage(String sender, String content) {

        TextView messageView = new TextView(this);

        messageView.setText(sender + "\n" + content);
        messageView.setTextSize(16);
        messageView.setPadding(
                dp(12), dp(10), dp(12), dp(10)
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(
                dp(4), dp(6), dp(4), dp(6)
        );

        if ("Toi".equals(sender)) {
            params.gravity = Gravity.END;
        } else {
            params.gravity = Gravity.START;
        }

        messageView.setBackgroundResource(
                android.R.drawable.dialog_holo_light_frame
        );

        messagesContainer.addView(messageView, params);

        scrollToBottom();
    }

    private void scrollToBottom() {
        scrollView.post(() ->
                scrollView.fullScroll(View.FOCUS_DOWN)
        );
    }

    private int dp(int value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }
}
