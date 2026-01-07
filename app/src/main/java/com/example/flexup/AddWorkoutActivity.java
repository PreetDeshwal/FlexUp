package com.example.flexup;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.flexup.databinding.ActivityAddWorkoutBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AddWorkoutActivity extends AppCompatActivity {

    private ActivityAddWorkoutBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private WorkoutAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityAddWorkoutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Toolbar back arrow
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        adapter = new WorkoutAdapter();

        binding.recyclerWorkouts.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerWorkouts.setAdapter(adapter);

        binding.btnAddTask.setOnClickListener(v -> addWorkout());

        attachSwipeToDelete();
        loadTodayWorkouts();
    }

    private void addWorkout() {
        String text = binding.etWorkout.getText().toString().trim();

        if (text.isEmpty()) {
            Toast.makeText(this, "Enter workout name", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("title", text);
        data.put("done", false);
        data.put("timestamp", System.currentTimeMillis());

        db.collection("workouts")
                .document(auth.getUid())
                .collection("days")
                .document(getTodayDate())
                .collection("tasks")
                .add(data)
                .addOnSuccessListener(d -> binding.etWorkout.setText(""));
    }

    private void loadTodayWorkouts() {
        db.collection("workouts")
                .document(auth.getUid())
                .collection("days")
                .document(getTodayDate())
                .collection("tasks")
                .addSnapshotListener((value, error) -> {
                    if (value == null) return;

                    if (value.isEmpty()) {
                        binding.cardEmptyState.setVisibility(View.VISIBLE);
                        binding.recyclerWorkouts.setVisibility(View.GONE);
                    } else {
                        binding.cardEmptyState.setVisibility(View.GONE);
                        binding.recyclerWorkouts.setVisibility(View.VISIBLE);
                        adapter.submitList(value.getDocuments());
                    }
                });
    }

    private void attachSwipeToDelete() {
        ItemTouchHelper.SimpleCallback callback =
                new ItemTouchHelper.SimpleCallback(0,
                        ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {

                    @Override
                    public boolean onMove(
                            RecyclerView recyclerView,
                            RecyclerView.ViewHolder viewHolder,
                            RecyclerView.ViewHolder target) {
                        return false;
                    }

                    @Override
                    public void onSwiped(
                            RecyclerView.ViewHolder viewHolder,
                            int direction) {

                        int position = viewHolder.getAdapterPosition();
                        DocumentSnapshot doc =
                                adapter.getCurrentList().get(position);

                        doc.getReference().delete();
                    }
                };

        new ItemTouchHelper(callback).attachToRecyclerView(binding.recyclerWorkouts);
    }

    private String getTodayDate() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(new Date());
    }
}
