package com.example.flexup;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class BMICalculatorActivity extends AppCompatActivity {

    private TextView tvBMI, tvResult, tvTips;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bmicalculator);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        tvBMI = findViewById(R.id.tvBMI);
        tvResult = findViewById(R.id.tvResult);
        tvTips = findViewById(R.id.tvTips);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        loadUserData();
    }

    private void loadUserData() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("users")
                .document(auth.getCurrentUser().getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;

                    String h = doc.getString("height");
                    String w = doc.getString("weight");

                    if (h == null || w == null) {
                        Toast.makeText(this,
                                "Please complete profile to calculate BMI",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    float heightCm = Float.parseFloat(h);
                    float weightKg = Float.parseFloat(w);
                    calculateBMI(heightCm, weightKg);
                });
    }

    private void calculateBMI(float heightCm, float weightKg) {
        float heightM = heightCm / 100;
        float bmi = weightKg / (heightM * heightM);

        tvBMI.setText(String.format("%.2f", bmi));

        if (bmi < 18.5) {
            tvResult.setText("UNDERWEIGHT");
            tvResult.setTextColor(getColor(R.color.warning));
            tvTips.setText(
                    "• Increase calorie intake\n" +
                            "• Include strength training\n" +
                            "• Eat balanced meals"
            );
        } else if (bmi < 24.9) {
            tvResult.setText("NORMAL BMI");
            tvResult.setTextColor(getColor(R.color.success));
            tvTips.setText(
                    "• Maintain your routine\n" +
                            "• Stay active daily\n" +
                            "• Keep a balanced diet"
            );
        } else if (bmi < 29.9) {
            tvResult.setText("OVERWEIGHT");
            tvResult.setTextColor(getColor(R.color.warning));
            tvTips.setText(
                    "• Increase physical activity\n" +
                            "• Reduce sugar intake\n" +
                            "• Focus on cardio workouts"
            );
        } else {
            tvResult.setText("OBESE");
            tvResult.setTextColor(getColor(R.color.danger));
            tvTips.setText(
                    "• Consult a healthcare professional\n" +
                            "• Follow a structured plan\n" +
                            "• Adopt healthy eating habits"
            );
        }
    }
}
