package com.noideabro.trustchain;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class MarksCardVerificationActivity extends AppCompatActivity {

    private static final int PICK_MARKS_CARD = 101;
    private static final long MAX_FILE_SIZE = 15L * 1024L * 1024L;

    private Uri selectedFileUri;

    private Button btnSelectMarksCard;
    private Button btnInspectMarksCard;
    private TextView txtSelectedFile;

    private String selectedFileName = "";
    private String selectedMimeType = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_marks_card_verification);

        btnSelectMarksCard = findViewById(R.id.btnSelectMarksCard);
        btnInspectMarksCard = findViewById(R.id.btnInspectMarksCard);
        txtSelectedFile = findViewById(R.id.txtSelectedFile);

        btnSelectMarksCard.setOnClickListener(v -> openFilePicker());

        btnInspectMarksCard.setOnClickListener(v -> inspectSelectedFile());
    }

    private void openFilePicker() {

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");

        intent.putExtra(
                Intent.EXTRA_MIME_TYPES,
                new String[]{
                        "application/pdf",
                        "image/jpeg",
                        "image/png"
                }
        );

        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        try {
            startActivityForResult(intent, PICK_MARKS_CARD);
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Unable to open document picker",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            @Nullable Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != PICK_MARKS_CARD || resultCode != RESULT_OK
                || data == null || data.getData() == null) {
            return;
        }

        Uri fileUri = data.getData();

        String mimeType = getContentResolver().getType(fileUri);

        if (!isSupportedFile(mimeType)) {
            Toast.makeText(
                    this,
                    "Please select a PDF, JPG or PNG file",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        long fileSize = getFileSize(fileUri);

        if (fileSize > MAX_FILE_SIZE) {
            Toast.makeText(
                    this,
                    "File size must be 15 MB or less",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        try {
            int permissionFlags = data.getFlags()
                    & Intent.FLAG_GRANT_READ_URI_PERMISSION;

            if (permissionFlags != 0) {
                getContentResolver().takePersistableUriPermission(
                        fileUri,
                        permissionFlags
                );
            }
        } catch (SecurityException ignored) {
            // Temporary read access may still be available.
        }

        selectedFileUri = fileUri;
        selectedMimeType = mimeType;
        selectedFileName = getFileName(fileUri);

        txtSelectedFile.setText(
                "Selected: " + selectedFileName
        );

        Toast.makeText(
                this,
                "Marks card selected successfully",
                Toast.LENGTH_SHORT
        ).show();
    }

    private boolean isSupportedFile(String mimeType) {

        return "application/pdf".equalsIgnoreCase(mimeType)
                || "image/jpeg".equalsIgnoreCase(mimeType)
                || "image/png".equalsIgnoreCase(mimeType);
    }

    private String getFileName(Uri uri) {

        String fileName = "Marks card";

        try (Cursor cursor = getContentResolver().query(
                uri,
                null,
                null,
                null,
                null
        )) {

            if (cursor != null &&
                    cursor.moveToFirst()) {

                int nameIndex = cursor.getColumnIndex(
                        OpenableColumns.DISPLAY_NAME
                );

                if (nameIndex >= 0) {
                    fileName = cursor.getString(nameIndex);
                }
            }

        } catch (Exception ignored) {
        }

        return fileName;
    }

    private long getFileSize(Uri uri) {

        try (Cursor cursor = getContentResolver().query(
                uri,
                null,
                null,
                null,
                null
        )) {

            if (cursor != null && cursor.moveToFirst()) {

                int sizeIndex = cursor.getColumnIndex(
                        OpenableColumns.SIZE
                );

                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    return cursor.getLong(sizeIndex);
                }
            }

        } catch (Exception ignored) {
        }

        return -1;
    }

    private void inspectSelectedFile() {

        if (selectedFileUri == null) {

            Toast.makeText(
                    this,
                    "Please select a marks card first",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Toast.makeText(
                this,
                "File ready for marks card analysis",
                Toast.LENGTH_LONG
        ).show();

        // Actual PDF extraction and OCR will be connected
        // in the next development step.
    }
}