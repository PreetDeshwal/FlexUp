package com.example.flexup;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class StatsActivity extends AppCompatActivity {

    private BarChart barChart;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);

        // Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        barChart = findViewById(R.id.barChart);
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        setupChart();
        loadWeeklySteps();
    }

    private void setupChart() {
        barChart.getDescription().setEnabled(false);
        barChart.setDrawGridBackground(false);
        barChart.setFitBars(true);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);

        barChart.getAxisRight().setEnabled(false);
    }

    private void loadWeeklySteps() {

        ArrayList<BarEntry> entries = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();

        for (int i = 6; i >= 0; i--) {

            Calendar day = (Calendar) calendar.clone();
            day.add(Calendar.DAY_OF_YEAR, -i);

            String date = new SimpleDateFormat(
                    "yyyy-MM-dd", Locale.getDefault()).format(day.getTime());

            int index = 6 - i;

            db.collection("daily_steps")
                    .document(auth.getCurrentUser().getUid())
                    .collection("days")
                    .document(date)
                    .get()
                    .addOnSuccessListener(doc -> {

                        int steps = 0;
                        if (doc.exists() && doc.getLong("steps") != null) {
                            steps = doc.getLong("steps").intValue();
                        }

                        entries.add(new BarEntry(index, steps));

                        if (entries.size() == 7) {
                            BarDataSet dataSet = new BarDataSet(entries, "Steps");
                            dataSet.setColor(getColor(R.color.primary));
                            dataSet.setValueTextSize(12f);

                            BarData barData = new BarData(dataSet);
                            barChart.setData(barData);
                            barChart.invalidate();
                        }
                    });
        }
    }
}
