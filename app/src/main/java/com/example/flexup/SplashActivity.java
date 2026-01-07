package com.example.flexup;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // 🔥 Views
        ImageView logo = findViewById(R.id.imgLogo);
        TextView appName = findViewById(R.id.tvAppName);
        TextView tagline = findViewById(R.id.tvTagline);

        // 🎬 Premium animations
        logo.startAnimation(
                AnimationUtils.loadAnimation(
                        this, R.anim.splash_logo_anim
                )
        );

        appName.startAnimation(
                AnimationUtils.loadAnimation(
                        this, R.anim.splash_text_anim
                )
        );

        tagline.startAnimation(
                AnimationUtils.loadAnimation(
                        this, R.anim.splash_tagline_anim
                )
        );

        // ⏳ Splash delay + navigation
        new Handler(Looper.getMainLooper()).postDelayed(() -> {

            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                // ✅ User logged in
                startActivity(new Intent(SplashActivity.this, MainActivity.class));
            } else {
                // ❌ User not logged in
                startActivity(new Intent(SplashActivity.this, Login.class));
            }

            finish();

        }, 2000); // 2 seconds
    }
}
