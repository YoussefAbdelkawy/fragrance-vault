package com.joecode.fragrancevault;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

public class EmailAuthActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private TextInputEditText etEmail, etPassword;
    private TextInputLayout tilEmail, tilPassword;
    private boolean isLoginMode = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_email_auth);

        mAuth = FirebaseAuth.getInstance();

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        MaterialButton btnSubmit = findViewById(R.id.btnSubmit);
        TextView tvToggle = findViewById(R.id.tvToggle);
        TextView tvTitle = findViewById(R.id.tvTitle);
        TextView tvPasswordHint = findViewById(R.id.tvPasswordHint);

        // Real-time password validation
        etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String password = s.toString();
                if (password.isEmpty()) {
                    tilPassword.setError(null);
                    tvPasswordHint.setText("Min 6 characters");
                    tvPasswordHint.setTextColor(0xFF666666);
                } else if (password.length() < 6) {
                    tilPassword.setError("Password too short — min 6 characters");
                    tvPasswordHint.setText("Min 6 characters");
                    tvPasswordHint.setTextColor(0xFFE53935);
                } else {
                    tilPassword.setError(null);
                    tvPasswordHint.setText("✓ Password looks good");
                    tvPasswordHint.setTextColor(0xFF4CAF50);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Real-time email validation
        etEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String email = s.toString();
                if (!email.isEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    tilEmail.setError("Enter a valid email address");
                } else {
                    tilEmail.setError(null);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnSubmit.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (email.isEmpty()) {
                tilEmail.setError("Email is required");
                return;
            }
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                tilEmail.setError("Enter a valid email address");
                return;
            }
            if (password.isEmpty()) {
                tilPassword.setError("Password is required");
                return;
            }
            if (password.length() < 6) {
                tilPassword.setError("Password too short — min 6 characters");
                return;
            }

            if (isLoginMode) {
                mAuth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                goToMain();
                            } else {
                                tilPassword.setError("Incorrect email or password");
                            }
                        });
            } else {
                mAuth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                goToMain();
                            } else {
                                String error = task.getException() != null
                                        ? task.getException().getMessage()
                                        : "Sign up failed";
                                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
                            }
                        });
            }
        });

        tvToggle.setOnClickListener(v -> {
            isLoginMode = !isLoginMode;
            if (isLoginMode) {
                tvTitle.setText("Sign In");
                btnSubmit.setText("Sign In");
                tvToggle.setText("Don't have an account? Sign Up");
            } else {
                tvTitle.setText("Create Account");
                btnSubmit.setText("Create Account");
                tvToggle.setText("Already have an account? Sign In");
            }
            tilEmail.setError(null);
            tilPassword.setError(null);
        });
    }

    private void goToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finishAffinity();
    }
}