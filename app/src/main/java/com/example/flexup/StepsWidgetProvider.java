package com.example.flexup;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.widget.RemoteViews;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StepsWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context,
                         AppWidgetManager appWidgetManager,
                         int[] appWidgetIds) {

        FirebaseAuth auth = FirebaseAuth.getInstance();

        // 🚫 User not logged in → show 0 safely
        if (auth.getCurrentUser() == null) {
            updateUI(appWidgetManager, appWidgetIds, context, 0, 0);
            return;
        }

        String uid = auth.getUid();
        String today = getTodayDate();

        FirebaseFirestore.getInstance()
                .collection("daily_steps")
                .document(uid)
                .collection("days")
                .document(today)
                .get()
                .addOnSuccessListener(doc -> {

                    int steps = doc.exists() && doc.getLong("steps") != null
                            ? doc.getLong("steps").intValue()
                            : 0;

                    int calories = (int) (steps * 0.04);

                    updateUI(appWidgetManager, appWidgetIds,
                            context, steps, calories);
                });
    }

    private void updateUI(AppWidgetManager manager,
                          int[] ids,
                          Context context,
                          int steps,
                          int calories) {

        for (int id : ids) {
            RemoteViews views =
                    new RemoteViews(context.getPackageName(),
                            R.layout.widget_steps);

            views.setTextViewText(
                    R.id.tvWidgetSteps,
                    "Steps: " + steps
            );

            views.setTextViewText(
                    R.id.tvWidgetCalories,
                    "Calories: " + calories
            );

            manager.updateAppWidget(id, views);
        }
    }

    private static String getTodayDate() {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        ).format(new Date());
    }
}
