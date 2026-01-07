package com.example.flexup;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.flexup.databinding.ActivityLoginBinding;
import com.google.firebase.auth.FirebaseAuth;

public class Login extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();

        // 🔥 App name animation (splash effect)
        binding.tvAppName.startAnimation(
                android.view.animation.AnimationUtils.loadAnimation(
                        this, R.anim.fade_slide_down
                )
        );

        // ✅ SPLASH LOGIC (Login is launcher)
        new Handler(Looper.getMainLooper()).postDelayed(() -> {

            if (auth.getCurrentUser() != null) {
                // User already logged in → go directly to MainActivity
                startActivity(new Intent(Login.this, MainActivity.class));
                finish();
            }

            // else → stay on login screen

        }, 2000); // 2 seconds splash delay

        binding.btnLogin.setOnClickListener(v -> loginUser());

        binding.tvCreateAccount.setOnClickListener(v ->
                startActivity(new Intent(Login.this, Register.class))
        );
    }

    private void loginUser() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    binding.progressBar.setVisibility(View.GONE);

                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Login Successful", Toast.LENGTH_SHORT).show();

                        startActivity(new Intent(Login.this, MainActivity.class));
                        finish(); // prevent going back to login

                    } else {
                        Toast.makeText(
                                this,
                                task.getException() != null
                                        ? task.getException().getMessage()
                                        : "Login failed",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}
