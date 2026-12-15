package com.fsb.aistudyassistant.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.fsb.aistudyassistant.R;
import com.fsb.aistudyassistant.data.local.TokenManager;
import com.fsb.aistudyassistant.data.model.AuthResponse;
import com.fsb.aistudyassistant.data.model.RegisterRequest;
import com.fsb.aistudyassistant.data.network.ApiCallback;
import com.fsb.aistudyassistant.data.network.RetrofitClient;
import com.fsb.aistudyassistant.ui.notes.NotesActivity;

public class RegisterActivity extends AppCompatActivity {
    private EditText etFirstName, etLastName, etEmail, etPassword;
    private Button btnRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);
        btnRegister.setOnClickListener(v -> register());
    }

    private void register() {
        String fn = etFirstName.getText().toString().trim();
        String ln = etLastName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String pw = etPassword.getText().toString();
        if (fn.isEmpty() || ln.isEmpty() || email.isEmpty() || pw.length() < 8) {
            Toast.makeText(this, "Remplis tout (mot de passe : 8 caracteres min)", Toast.LENGTH_SHORT).show();
            return;
        }
        btnRegister.setEnabled(false);
        RetrofitClient.getApi().register(new RegisterRequest(fn, ln, email, pw))
                .enqueue(new ApiCallback<AuthResponse>() {
                    @Override public void onSuccess(AuthResponse body) {
                        btnRegister.setEnabled(true);
                        if (body == null) return;
                        new TokenManager(RegisterActivity.this)
                                .saveTokens(body.getAccessToken(), body.getRefreshToken());
                        Intent i = new Intent(RegisterActivity.this, NotesActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                    }
                    @Override public void onError(String message) {
                        btnRegister.setEnabled(true);
                        Toast.makeText(RegisterActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }
}
