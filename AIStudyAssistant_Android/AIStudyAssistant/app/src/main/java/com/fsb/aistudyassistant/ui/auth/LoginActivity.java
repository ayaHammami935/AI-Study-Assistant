package com.fsb.aistudyassistant.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.fsb.aistudyassistant.R;
import com.fsb.aistudyassistant.data.local.TokenManager;
import com.fsb.aistudyassistant.data.model.AuthResponse;
import com.fsb.aistudyassistant.data.model.LoginRequest;
import com.fsb.aistudyassistant.data.network.ApiCallback;
import com.fsb.aistudyassistant.data.network.RetrofitClient;
import com.fsb.aistudyassistant.ui.notes.NotesActivity;

public class LoginActivity extends AppCompatActivity {
    private EditText etEmail, etPassword;
    private Button btnLogin;
    private TokenManager tokens;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tokens = new TokenManager(this);

        // US15 : deja connecte -> on saute l'ecran de login
        if (tokens.getAccessToken() != null) {
            goToNotes();
            return;
        }

        setContentView(R.layout.activity_login);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        TextView tvGoRegister = findViewById(R.id.tvGoRegister);

        btnLogin.setOnClickListener(v -> login());
        tvGoRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void login() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Remplis tous les champs", Toast.LENGTH_SHORT).show();
            return;
        }
        btnLogin.setEnabled(false);
        RetrofitClient.getApi().login(new LoginRequest(email, password))
                .enqueue(new ApiCallback<AuthResponse>() {
                    @Override public void onSuccess(AuthResponse body) {
                        btnLogin.setEnabled(true);
                        if (body == null) return;
                        tokens.saveTokens(body.getAccessToken(), body.getRefreshToken());
                        goToNotes();
                    }
                    @Override public void onError(String message) {
                        btnLogin.setEnabled(true);
                        Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void goToNotes() {
        startActivity(new Intent(this, NotesActivity.class));
        finish();
    }
}
