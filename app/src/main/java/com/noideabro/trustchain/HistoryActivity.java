package com.noideabro.trustchain;

import android.app.AlertDialog;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    private LinearLayout historyLayout;
    private HistoryDbHelper dbHelper;
    private String userUid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }

        userUid = FirebaseAuth.getInstance()
                .getCurrentUser().getUid();

        dbHelper = new HistoryDbHelper(this);

        createScreen();
        loadHistory();
    }

    private void createScreen() {

        ScrollView scrollView = new ScrollView(this);

        historyLayout = new LinearLayout(this);
        historyLayout.setOrientation(LinearLayout.VERTICAL);
        historyLayout.setPadding(30, 35, 30, 30);
        historyLayout.setBackgroundColor(Color.WHITE);

        scrollView.addView(historyLayout);
        setContentView(scrollView);

        TextView title = new TextView(this);
        title.setText("TRUSTCHAIN HISTORY");
        title.setTextSize(25);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.rgb(20, 45, 90));
        title.setGravity(Gravity.CENTER);

        historyLayout.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Your previous document analysis reports");
        subtitle.setTextSize(14);
        subtitle.setTextColor(Color.DKGRAY);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 12, 0, 25);

        historyLayout.addView(subtitle);

        Button refreshButton = new Button(this);
        refreshButton.setText("REFRESH HISTORY");
        refreshButton.setOnClickListener(v -> loadHistory());

        historyLayout.addView(refreshButton);
    }

    private void loadHistory() {

        historyLayout.removeViews(
                3,
                historyLayout.getChildCount() - 3
        );

        try (Cursor cursor = dbHelper.getUserHistory(userUid)) {

            if (cursor == null || cursor.getCount() == 0) {

                TextView empty = new TextView(this);
                empty.setText(
                        "No document history available yet.\n\n" +
                                "Analyse a PDF or image to save your first report."
                );
                empty.setTextSize(16);
                empty.setTextColor(Color.GRAY);
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(10, 50, 10, 50);

                historyLayout.addView(empty);
                return;
            }

            while (cursor.moveToNext()) {

                int id = cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")
                );

                String type = cursor.getString(
                        cursor.getColumnIndexOrThrow("document_type")
                );

                String title = cursor.getString(
                        cursor.getColumnIndexOrThrow("title")
                );

                String result = cursor.getString(
                        cursor.getColumnIndexOrThrow("result")
                );

                long timestamp = cursor.getLong(
                        cursor.getColumnIndexOrThrow("created_at")
                );

                String date = new SimpleDateFormat(
                        "dd MMM yyyy, hh:mm a",
                        Locale.getDefault()
                ).format(new Date(timestamp));

                Button item = new Button(this);
                item.setAllCaps(false);
                item.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);

                item.setText(
                        title + "\n" +
                                type + " | " + date + "\n" +
                                result
                );

                item.setOnClickListener(v -> showHistoryReport(id, title));

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );

                params.topMargin = 12;
                historyLayout.addView(item, params);
            }
        }
    }

    private void showHistoryReport(int id, String title) {

        String report = dbHelper.getReport(id, userUid);

        if (report == null) {
            new AlertDialog.Builder(this)
                    .setMessage("Report could not be found.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        TextView reportText = new TextView(this);
        reportText.setText(report);
        reportText.setTextSize(14);
        reportText.setTextColor(Color.BLACK);
        reportText.setPadding(25, 20, 25, 20);

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(reportText);

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(scrollView)
                .setPositiveButton("DELETE", (dialog, which) -> {

                    new AlertDialog.Builder(this)
                            .setTitle("Delete report?")
                            .setMessage(
                                    "This will permanently delete this history record."
                            )
                            .setNegativeButton("CANCEL", null)
                            .setPositiveButton("DELETE", (d, w) -> {

                                dbHelper.deleteHistory(id, userUid);
                                loadHistory();
                            })
                            .show();
                })
                .setNegativeButton("CLOSE", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}