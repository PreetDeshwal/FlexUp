package com.example.flexup;

import android.app.AlertDialog;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WorkoutAdapter extends RecyclerView.Adapter<WorkoutAdapter.WorkoutViewHolder> {

    private List<DocumentSnapshot> list;

    public void submitList(List<DocumentSnapshot> newList) {
        this.list = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public WorkoutViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_workout, parent, false);
        return new WorkoutViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull WorkoutViewHolder holder, int position) {
        DocumentSnapshot doc = list.get(position);

        String title = doc.getString("title");
        Boolean done = doc.getBoolean("done");
        Long time = doc.getLong("timestamp");

        // Title
        holder.tvTitle.setText(title != null ? title : "");

        // Time
        if (time != null) {
            String formatted = new SimpleDateFormat("hh:mm a", Locale.getDefault())
                    .format(new Date(time));
            holder.tvTime.setText("Added at " + formatted);
        } else {
            holder.tvTime.setText("");
        }

        // Checkbox state (avoid flicker)
        holder.cbDone.setOnCheckedChangeListener(null);
        holder.cbDone.setChecked(done != null && done);

        // UI when done
        if (done != null && done) {
            holder.tvTitle.setAlpha(0.5f);
            holder.tvTitle.setPaintFlags(
                    holder.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG
            );
        } else {
            holder.tvTitle.setAlpha(1f);
            holder.tvTitle.setPaintFlags(
                    holder.tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG)
            );
        }

        // ✅ UPDATE FIRESTORE WHEN CHECKED
        holder.cbDone.setOnCheckedChangeListener((buttonView, isChecked) -> {
            doc.getReference().update("done", isChecked);
        });

        // 🗑 LONG PRESS TO DELETE
        holder.itemView.setOnLongClickListener(v -> {
            new AlertDialog.Builder(v.getContext())
                    .setTitle("Delete Workout")
                    .setMessage("Do you want to delete this workout?")
                    .setPositiveButton("Delete", (d, w) ->
                            doc.getReference().delete())
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return list == null ? 0 : list.size();
    }

    static class WorkoutViewHolder extends RecyclerView.ViewHolder {

        TextView tvTitle, tvTime;
        CheckBox cbDone;

        WorkoutViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvWorkoutTitle);
            tvTime = itemView.findViewById(R.id.tvTime);
            cbDone = itemView.findViewById(R.id.cbDone);
        }
    }
    public List<DocumentSnapshot> getCurrentList() {
        return list;
    }

}
