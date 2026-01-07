package com.example.flexup;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.flexup.databinding.ActivityMainBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private ActivityMainBinding binding;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private SharedPreferences prefs;

    private SensorManager sensorManager;
    private Sensor stepSensor;

    private int todaySteps = 0;
    private int dailyTarget = 10000;
    private boolean firestoreLoaded = false;
    private boolean targetAchievedToday = false;

    // 🔒 CRITICAL FLAGS
    private boolean baseInitialized = false;

    private static final int ACTIVITY_PERMISSION_CODE = 101;
    private static final int NOTIFICATION_PERMISSION_CODE = 200;

    private static final String PREF_NAME = "step_prefs";
    private static final String PREF_TARGET = "daily_target";
    private static final String PREF_TARGET_DONE = "target_done_";

    // 🔑 STEP COUNTER KEYS
    private static final String PREF_BASE_SENSOR = "base_sensor_";
    private static final String PREF_DATE = "base_date";

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            startActivity(new Intent(this, Login.class));
            finish();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        db = FirebaseFirestore.getInstance();
        prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        dailyTarget = prefs.getInt(PREF_TARGET, 10000);
        targetAchievedToday =
                prefs.getBoolean(PREF_TARGET_DONE + getTodayDate(), false);

        setupClicks();
        loadTodaySteps();
        scheduleActiveReminder();

        // ✅ PERMISSION FLOW
        requestActivityPermission();
    }

    // ================= PERMISSIONS =================

    private void requestActivityPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACTIVITY_RECOGNITION
            ) != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.ACTIVITY_RECOGNITION},
                        ACTIVITY_PERMISSION_CODE
                );

            } else {
                setupSensor();
                requestNotificationPermission();
            }

        } else {
            setupSensor();
            requestNotificationPermission();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == ACTIVITY_PERMISSION_CODE) {

            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                setupSensor();
                requestNotificationPermission();

            } else {
                Toast.makeText(
                        this,
                        "Physical activity permission is required to count steps",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_CODE
                );
            }
        }
    }

    // ================= SENSOR =================

    private void setupSensor() {
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (stepSensor != null &&
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED) {

            sensorManager.registerListener(
                    this,
                    stepSensor,
                    SensorManager.SENSOR_DELAY_UI
            );
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    // ================= STEP LOGIC (FIXED) =================

    @Override
    public void onSensorChanged(SensorEvent event) {

        // ❌ HARD BLOCK until Firestore is ready
        if (!firestoreLoaded) return;

        int sensorValue = (int) event.values[0];

        handleBaseSensor(sensorValue);

        // ❌ HARD BLOCK until base is ready
        if (!baseInitialized) return;

        int base = prefs.getInt(
                PREF_BASE_SENSOR + getTodayDate(),
                sensorValue
        );

        int calculatedSteps = sensorValue - base;

        // 🛑 SAFETY GUARD
        if (calculatedSteps < 0 || calculatedSteps > 100000) return;

        todaySteps = calculatedSteps;

        saveToday(todaySteps);
        checkTargetAchieved();
        updateUI();
        refreshWidget();
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private void handleBaseSensor(int sensorValue) {

        String today = getTodayDate();
        String savedDate = prefs.getString(PREF_DATE, "");

        // 🔄 New day → reset base
        if (!today.equals(savedDate)) {
            prefs.edit()
                    .putInt(PREF_BASE_SENSOR + today, sensorValue)
                    .putString(PREF_DATE, today)
                    .apply();

            baseInitialized = true;
            return;
        }

        // 🆕 Same day but base missing (fresh install)
        if (!prefs.contains(PREF_BASE_SENSOR + today)) {
            prefs.edit()
                    .putInt(PREF_BASE_SENSOR + today, sensorValue)
                    .apply();
        }

        baseInitialized = true;
    }

    // ================= FIRESTORE =================

    private void loadTodaySteps() {
        db.collection("daily_steps")
                .document(auth.getUid())
                .collection("days")
                .document(getTodayDate())
                .get()
                .addOnSuccessListener(doc -> {
                    todaySteps = doc.exists() && doc.getLong("steps") != null
                            ? doc.getLong("steps").intValue()
                            : 0;
                    firestoreLoaded = true;
                    updateUI();
                });
    }

    private void saveToday(int steps) {
        Map<String, Object> data = new HashMap<>();
        data.put("steps", steps);
        data.put("calories", (int) (steps * 0.04));
        data.put("timestamp", FieldValue.serverTimestamp());

        db.collection("daily_steps")
                .document(auth.getUid())
                .collection("days")
                .document(getTodayDate())
                .set(data, SetOptions.merge());
    }

    // ================= UI =================

    private void updateUI() {

        binding.tvTarget.setText("Target: " + dailyTarget + " steps");

        binding.progressSteps.setMax(dailyTarget);
        binding.progressSteps.setProgress(Math.min(todaySteps, dailyTarget));

        binding.tvStepProgress.setText(todaySteps + " / " + dailyTarget);
        binding.tvCaloriesValue.setText(
                (int) (todaySteps * 0.04) + " kcal");

        int percent = (todaySteps * 100) / dailyTarget;

        if (percent < 30) {
            binding.tvMotivation.setText("Let’s get started 🚶‍♂️");
        } else if (percent < 70) {
            binding.tvMotivation.setText("Keep going 🔥");
        } else if (percent < 100) {
            binding.tvMotivation.setText("Almost there 🚀");
        } else {
            binding.tvMotivation.setText("You did it 🎉");
        }
    }

    // ================= TARGET =================

    private void checkTargetAchieved() {
        if (!targetAchievedToday && todaySteps >= dailyTarget) {
            targetAchievedToday = true;
            prefs.edit()
                    .putBoolean(PREF_TARGET_DONE + getTodayDate(), true)
                    .apply();

            binding.progressSteps.setIndicatorColor(Color.GREEN);
            binding.tvGoalCompleted.setVisibility(View.VISIBLE);
            vibratePhone();
        }
    }

    private void vibratePhone() {
        Vibrator v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (v == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(
                    600, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            v.vibrate(600);
        }
    }

    // ================= CLICKS =================

    private void setupClicks() {

        binding.ivLogout.setOnClickListener(v -> showLogoutDialog());
        binding.tvSetTarget.setOnClickListener(v -> showTargetDialog());

        binding.cardAddWorkout.setOnClickListener(v ->
                startActivity(new Intent(this, AddWorkoutActivity.class)));

        binding.cardProfile.setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));

        binding.cardStats.setOnClickListener(v ->
                startActivity(new Intent(this, StatsActivity.class)));

        binding.cardBMI.setOnClickListener(v ->
                startActivity(new Intent(this, BMICalculatorActivity.class)));
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (d, w) -> {
                    auth.signOut();
                    startActivity(new Intent(this, Login.class));
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showTargetDialog() {
        EditText input = new EditText(this);
        input.setHint("Enter daily steps target");
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);

        new AlertDialog.Builder(this)
                .setTitle("Set Daily Target")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    if (!input.getText().toString().isEmpty()) {
                        dailyTarget = Integer.parseInt(input.getText().toString());
                        prefs.edit()
                                .putInt(PREF_TARGET, dailyTarget)
                                .putBoolean(PREF_TARGET_DONE + getTodayDate(), false)
                                .apply();

                        targetAchievedToday = false;
                        binding.progressSteps.setIndicatorColor(
                                getResources().getColor(R.color.primary));
                        binding.tvGoalCompleted.setVisibility(View.GONE);
                        updateUI();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ================= WIDGET =================

    private void refreshWidget() {

        SharedPreferences widgetPrefs =
                getSharedPreferences("widget_prefs", MODE_PRIVATE);

        widgetPrefs.edit()
                .putInt("steps", todaySteps)
                .putInt("calories", (int) (todaySteps * 0.04))
                .apply();

        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        ComponentName widget = new ComponentName(this, StepsWidgetProvider.class);

        int[] ids = manager.getAppWidgetIds(widget);
        manager.notifyAppWidgetViewDataChanged(ids, R.id.tvWidgetSteps);
    }

    // ================= REMINDER =================

    private void scheduleActiveReminder() {

        AlarmManager alarmManager =
                (AlarmManager) getSystemService(ALARM_SERVICE);

        Intent intent = new Intent(this, ActiveReminderReceiver.class);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        long interval = 2 * 60 * 60 * 1000;
        long startTime = System.currentTimeMillis() + interval;

        if (alarmManager != null) {
            alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    startTime,
                    interval,
                    pendingIntent
            );
        }
    }

    // ================= HELPERS =================

    private String getTodayDate() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date());
    }
}
