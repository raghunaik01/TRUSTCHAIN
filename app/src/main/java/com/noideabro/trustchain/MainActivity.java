package com.noideabro.trustchain;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private static final int PDF_PICK_REQUEST = 100;
    private static final int IMAGE_PICK_REQUEST = 200;
    private static final int ORIGINAL_PDF_REQUEST = 300;
    private static final int RECEIVED_PDF_REQUEST = 301;

    private static final int NAVY = Color.rgb(16, 42, 67);
    private static final int TEAL = Color.rgb(20, 184, 166);
    private static final int BACKGROUND = Color.rgb(242, 247, 252);
    private static final int TEXT_DARK = Color.rgb(30, 48, 65);
    private static final int TEXT_MUTED = Color.rgb(103, 122, 140);

    private FirebaseAuth firebaseAuth;
    private HistoryDbHelper historyDbHelper;

    private LinearLayout mainLayout;
    private LinearLayout comparisonCard;

    private byte[] originalPdfBytes;
    private byte[] receivedPdfBytes;

    private Button compareButton;
    private TextView comparisonStatus;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // FIREBASE INITIALIZATION
        FirebaseApp.initializeApp(this);

        // FIREBASE APP CHECK DEBUG SETUP
        FirebaseAppCheck firebaseAppCheck =
                FirebaseAppCheck.getInstance();

        firebaseAppCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
        );

        // EXISTING AUTHENTICATION
        firebaseAuth = FirebaseAuth.getInstance();

        if (firebaseAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login first",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        historyDbHelper = new HistoryDbHelper(this);
        createDashboard();
    }

    // ---------------- DASHBOARD UI ----------------

    private void createDashboard() {

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(BACKGROUND);

        mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setPadding(dp(20), dp(25), dp(20), dp(30));

        scrollView.addView(mainLayout);
        setContentView(scrollView);

        createHeader();
        createHeroCard();

        createSectionTitle(
                "SECURITY TOOLS",
                "Analyse and inspect your documents"
        );

        createAnalysisCards();
        createComparisonSection();
        createHistorySection();
        createFooter();
    }

    private void createHeader() {

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.setLayoutParams(
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        TextView title = makeText(
                "TRUSTCHAIN", 25, Color.WHITE, true
        );

        TextView subtitle = makeText(
                "DOCUMENT TRUST & VERIFICATION",
                10, Color.rgb(190, 211, 226), true
        );

        brand.addView(title);
        brand.addView(subtitle);

        TextView shield = makeText("◆", 27, TEAL, true);
        shield.setGravity(Gravity.CENTER);

        header.addView(brand);
        header.addView(shield);

        header.setPadding(dp(18), dp(18), dp(18), dp(18));
        header.setBackground(rounded(NAVY, 20, 0));

        mainLayout.addView(header);
        addSpace(18);
    }

    private void createHeroCard() {

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(20), dp(20), dp(20), dp(20));
        hero.setBackground(rounded(NAVY, 22, 0));

        TextView label = makeText(
                "YOUR DOCUMENT SECURITY CENTER",
                11, TEAL, true
        );

        TextView heading = makeText(
                "Check before\nyou trust.",
                27, Color.WHITE, true
        );

        TextView description = makeText(
                "Inspect PDFs, read image text and compare documents to identify important changes.",
                14, Color.rgb(207, 222, 234), false
        );

        Button analyse = makeButton(
                "＋   ANALYSE A PDF", TEAL, Color.WHITE
        );

        analyse.setOnClickListener(v ->
                openPdfPicker(PDF_PICK_REQUEST)
        );

        hero.addView(label);
        addSpaceTo(hero, 12);
        hero.addView(heading);
        addSpaceTo(hero, 8);
        hero.addView(description);
        addSpaceTo(hero, 18);
        hero.addView(analyse);

        mainLayout.addView(hero);
        addSpace(25);
    }

    private void createSectionTitle(
            String heading,
            String description
    ) {

        TextView title = makeText(heading, 18, NAVY, true);
        TextView subtitle = makeText(
                description, 12, TEXT_MUTED, false
        );

        mainLayout.addView(title);
        addSpaceTo(mainLayout, 4);
        mainLayout.addView(subtitle);
        addSpace(14);
    }

    private void createAnalysisCards() {

        addToolCard(
                "▧",
                "Image OCR",
                "Extract readable text from images",
                "OPEN IMAGE SCANNER",
                () -> openImagePicker()
        );

        addToolCard(
                "⇄",
                "PDF Comparison",
                "Compare original and received documents",
                "COMPARE DOCUMENTS",
                () -> scrollToComparison()
        );

        addToolCard(
                "⌕",
                "Document History",
                "View your previous analysis reports",
                "VIEW HISTORY",
                () -> openHistory()
        );
    }

    private void addToolCard(
            String symbol,
            String heading,
            String description,
            String actionText,
            Runnable action
    ) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(17), dp(16), dp(17), dp(16));

        card.setBackground(rounded(
                Color.WHITE, 18,
                Color.rgb(225, 234, 242)
        ));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView icon = makeText(symbol, 27, TEAL, true);
        TextView title = makeText(heading, 16, NAVY, true);

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        titleBox.setPadding(dp(13), 0, 0, 0);
        titleBox.addView(title);

        top.addView(icon);
        top.addView(titleBox);

        TextView desc = makeText(
                description, 13, TEXT_MUTED, false
        );

        Button button = makeButton(
                actionText, NAVY, Color.WHITE
        );

        button.setOnClickListener(v -> action.run());

        card.addView(top);
        addSpaceTo(card, 9);
        card.addView(desc);
        addSpaceTo(card, 13);
        card.addView(button);

        mainLayout.addView(card);
        addSpace(13);
    }

    // ---------------- PDF COMPARISON ----------------

    private void createComparisonSection() {

        comparisonCard = new LinearLayout(this);
        comparisonCard.setOrientation(LinearLayout.VERTICAL);
        comparisonCard.setPadding(dp(17), dp(17), dp(17), dp(17));

        comparisonCard.setBackground(rounded(
                Color.WHITE, 18,
                Color.rgb(225, 234, 242)
        ));

        TextView title = makeText(
                "DOCUMENT COMPARISON", 17, NAVY, true
        );

        TextView desc = makeText(
                "Upload a trusted original and the received PDF to inspect differences.",
                13, TEXT_MUTED, false
        );

        Button originalButton = makeButton(
                "1. UPLOAD ORIGINAL PDF", BACKGROUND, NAVY
        );

        originalButton.setOnClickListener(v ->
                openPdfPicker(ORIGINAL_PDF_REQUEST)
        );

        Button receivedButton = makeButton(
                "2. UPLOAD RECEIVED PDF", BACKGROUND, NAVY
        );

        receivedButton.setOnClickListener(v ->
                openPdfPicker(RECEIVED_PDF_REQUEST)
        );

        comparisonStatus = makeText(
                "Please upload both PDF documents.",
                13, TEXT_MUTED, false
        );

        comparisonStatus.setPadding(
                dp(3), dp(10), dp(3), dp(10)
        );

        compareButton = makeButton(
                "3. COMPARE DOCUMENTS", TEAL, Color.WHITE
        );

        compareButton.setEnabled(false);
        compareButton.setAlpha(0.55f);

        compareButton.setOnClickListener(v ->
                compareSelectedPdfs()
        );

        comparisonCard.addView(title);
        addSpaceTo(comparisonCard, 8);
        comparisonCard.addView(desc);
        addSpaceTo(comparisonCard, 15);
        comparisonCard.addView(originalButton);
        addSpaceTo(comparisonCard, 9);
        comparisonCard.addView(receivedButton);
        addSpaceTo(comparisonCard, 8);
        comparisonCard.addView(comparisonStatus);
        comparisonCard.addView(compareButton);

        mainLayout.addView(comparisonCard);
        addSpace(22);
    }

    private void scrollToComparison() {

        comparisonCard.setFocusable(true);
        comparisonCard.setFocusableInTouchMode(true);
        comparisonCard.requestFocus();

        Toast.makeText(
                this,
                "Upload both documents below",
                Toast.LENGTH_SHORT
        ).show();
    }

    // ---------------- HISTORY ----------------

    private void createHistorySection() {

        Button historyButton = makeButton(
                "▤   OPEN DOCUMENT HISTORY",
                NAVY,
                Color.WHITE
        );

        historyButton.setOnClickListener(v -> openHistory());

        mainLayout.addView(historyButton);
        addSpace(12);
    }

    private void openHistory() {

        startActivity(new Intent(
                MainActivity.this,
                HistoryActivity.class
        ));
    }

    // ---------------- FOOTER ----------------

    private void createFooter() {

        TextView notice = makeText(
                "TRUST NOTICE\nWithout a trusted original or independent verification, authenticity remains UNVERIFIED.",
                12, TEXT_MUTED, false
        );

        notice.setGravity(Gravity.CENTER);
        notice.setPadding(dp(8), dp(14), dp(8), dp(14));

        mainLayout.addView(notice);

        Button aboutButton = makeButton(
                "ABOUT TRUSTCHAIN", BACKGROUND, NAVY
        );

        aboutButton.setOnClickListener(v -> showAbout());

        Button logoutButton = makeButton(
                "LOG OUT",
                Color.rgb(255, 235, 235),
                Color.rgb(180, 50, 50)
        );

        logoutButton.setOnClickListener(v -> logout());

        mainLayout.addView(aboutButton);
        addSpace(8);
        mainLayout.addView(logoutButton);
    }

    // ---------------- UI HELPERS ----------------

    private TextView makeText(
            String text,
            int size,
            int color,
            boolean bold
    ) {

        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);

        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        return view;
    }

    private Button makeButton(
            String text,
            int backgroundColor,
            int textColor
    ) {

        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(13);
        button.setTextColor(textColor);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setMinHeight(dp(48));
        button.setBackground(rounded(backgroundColor, 12, 0));

        return button;
    }

    private GradientDrawable rounded(
            int color,
            int radius,
            int strokeColor
    ) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        if (strokeColor != 0) {
            drawable.setStroke(dp(1), strokeColor);
        }

        return drawable;
    }

    private void addSpace(int height) {

        View space = new View(this);

        mainLayout.addView(
                space,
                new LinearLayout.LayoutParams(1, dp(height))
        );
    }

    private void addSpaceTo(
            LinearLayout layout,
            int height
    ) {

        View space = new View(this);

        layout.addView(
                space,
                new LinearLayout.LayoutParams(1, dp(height))
        );
    }

    private int dp(int value) {

        return (int) (
                value *
                        getResources().getDisplayMetrics().density
        );
    }

    // ---------------- HISTORY SAVE ----------------

    private void saveHistoryRecord(
            String documentType,
            String title,
            String result,
            String report
    ) {

        try {

            if (firebaseAuth.getCurrentUser() == null) {
                return;
            }

            historyDbHelper.saveHistory(
                    firebaseAuth.getCurrentUser().getUid(),
                    documentType,
                    title,
                    result,
                    report
            );

        } catch (Exception e) {

            android.util.Log.e(
                    "TRUSTCHAIN_HISTORY",
                    "Could not save history",
                    e
            );
        }
    }

    private String getReportResult(String report) {

        if (report.contains(
                "IMPORTANT FIELD DIFFERENCES DETECTED")) {

            return "IMPORTANT FIELD DIFFERENCES DETECTED";
        }

        if (report.contains("TEXT DIFFERENCES DETECTED")) {
            return "TEXT DIFFERENCES DETECTED";
        }

        if (report.contains(
                "NO EXTRACTED TEXT DIFFERENCES DETECTED")) {

            return "NO EXTRACTED TEXT DIFFERENCES DETECTED";
        }

        if (report.contains(
                "AUTHENTICITY STATUS: UNVERIFIED")) {

            return "ANALYSIS COMPLETED - UNVERIFIED";
        }

        return "ANALYSIS COMPLETED";
    }

    // ---------------- FILE PICKERS ----------------

    private void openPdfPicker(int requestCode) {

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("application/pdf");
        intent.addCategory(Intent.CATEGORY_OPENABLE);

        startActivityForResult(intent, requestCode);
    }

    private void openImagePicker() {

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);

        startActivityForResult(intent, IMAGE_PICK_REQUEST);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != Activity.RESULT_OK ||
                data == null ||
                data.getData() == null) {
            return;
        }

        Uri uri = data.getData();

        if (requestCode == PDF_PICK_REQUEST) {

            analysePdf(uri);

        } else if (requestCode == IMAGE_PICK_REQUEST) {

            analyseImage(uri);

        } else if (requestCode == ORIGINAL_PDF_REQUEST) {

            loadComparisonPdf(uri, true);

        } else if (requestCode == RECEIVED_PDF_REQUEST) {

            loadComparisonPdf(uri, false);
        }
    }

    // ---------------- PDF READING ----------------

    private byte[] readPdfBytes(Uri uri) throws Exception {

        try (
                InputStream input =
                        getContentResolver().openInputStream(uri);

                ByteArrayOutputStream output =
                        new ByteArrayOutputStream()
        ) {

            if (input == null) {
                throw new Exception("Cannot open selected PDF.");
            }

            byte[] buffer = new byte[8192];
            int count;
            int total = 0;

            while ((count = input.read(buffer)) != -1) {

                total += count;

                if (total > 15 * 1024 * 1024) {

                    throw new Exception(
                            "PDF is too large. Maximum size is 15 MB."
                    );
                }

                output.write(buffer, 0, count);
            }

            return output.toByteArray();
        }
    }

    // ---------------- PDF TEXT EXTRACTION ----------------

    private String extractPdfText(byte[] pdfBytes) throws Exception {

        PDFBoxResourceLoader.init(getApplicationContext());

        try (
                PDDocument document =
                        PDDocument.load(
                                new ByteArrayInputStream(pdfBytes)
                        )
        ) {

            PDFTextStripper stripper = new PDFTextStripper();

            return stripper.getText(document);
        }
    }

    // ---------------- PDF ANALYSIS ----------------

    private void analysePdf(Uri uri) {

        Toast.makeText(
                this,
                "Analysing PDF...",
                Toast.LENGTH_SHORT
        ).show();

        executor.execute(() -> {

            try {

                byte[] bytes = readPdfBytes(uri);

                String hash = Sha256Util.calculateHash(bytes);

                String report =
                        DocumentDnaAnalyzer.inspectPdf(
                                getApplicationContext(),
                                bytes
                        );

                String extractedText = extractPdfText(bytes);

                java.util.List<PdfRegionAnalyzer.Region> regions =
                        PdfRegionAnalyzer.analyze(
                                getApplicationContext(),
                                bytes
                        );

                StringBuilder regionReport =
                        new StringBuilder();

                regionReport.append(
                        "\n\n10. PDF TEXT REGION REVIEW\n"
                );

                regionReport.append(
                        "--------------------------------\n"
                );

                if (regions.isEmpty()) {

                    regionReport.append(
                            "No regions were flagged by the current heuristics.\n"
                    );

                } else {

                    for (PdfRegionAnalyzer.Region region : regions) {

                        regionReport.append("\nPage: ")
                                .append(region.page);

                        regionReport.append("\nText: ")
                                .append(region.text);

                        regionReport.append("\nPosition: X=")
                                .append(region.x)
                                .append(", Y=")
                                .append(region.y);

                        regionReport.append("\nFont size: ")
                                .append(region.fontSize);

                        regionReport.append("\nReason: ")
                                .append(region.reason)
                                .append("\n");
                    }
                }

                regionReport.append(
                        "\nNote: These are heuristic flags, not proof of forgery."
                );

                String detectedType =
                        DocumentTypeDetector.detect(extractedText);

                String aiDetectionReport =
                        "\n\n8. DOCUMENT TYPE DETECTION\n" +
                                "--------------------------------\n" +
                                "Detected Document: " + detectedType + "\n" +
                                "Method: Text-based keyword detection\n" +
                                "Authenticity: NOT VERIFIED\n";

                String offlineReport =
                        OfflineTamperAnalyzer.analyze(
                                extractedText,
                                report
                        );

                final String finalReport =
                        report +
                                aiDetectionReport +
                                "\n\n9. SHA-256 FILE INTEGRITY\n" +
                                "--------------------------------\n" +
                                "Algorithm: SHA-256\n\n" +
                                "File fingerprint:\n" +
                                hash +
                                "\n\nThis fingerprint identifies the exact file contents." +
                                "\n\n" +
                                offlineReport +
                                regionReport.toString();

                saveHistoryRecord(
                        "PDF - " + detectedType,
                        "PDF Analysis Report",
                        getReportResult(finalReport),
                        finalReport
                );

                runOnUiThread(() ->
                        showReport(
                                "PDF Analysis Report",
                                finalReport
                        )
                );

            } catch (Exception e) {

                runOnUiThread(() ->
                        showError(
                                "PDF Analysis Failed",
                                e.getMessage()
                        )
                );
            }
        });
    }

    // ---------------- IMAGE OCR ----------------

    private void analyseImage(Uri uri) {

        Toast.makeText(
                this,
                "Analysing image...",
                Toast.LENGTH_SHORT
        ).show();

        executor.execute(() -> {

            try {

                String hash = Sha256Util.calculateHash(
                        getApplicationContext(),
                        uri
                );

                runOnUiThread(() -> {

                    ImageOcrAnalyzer.readImage(
                            MainActivity.this,
                            uri,
                            new ImageOcrAnalyzer.OcrCallback() {

                                @Override
                                public void onSuccess(String extractedText) {

                                    String detectedType =
                                            DocumentTypeDetector.detect(
                                                    extractedText
                                            );

                                    String report =
                                            "1. DOCUMENT TYPE DETECTION\n" +
                                                    "--------------------------------\n" +
                                                    "Detected Document: " +
                                                    detectedType + "\n" +
                                                    "Method: Text-based keyword detection\n" +
                                                    "Authenticity: NOT VERIFIED\n\n" +
                                                    "2. EXTRACTED TEXT\n" +
                                                    "--------------------------------\n" +
                                                    extractedText +
                                                    "\n\n3. SHA-256 FILE INTEGRITY\n" +
                                                    "--------------------------------\n" +
                                                    "Algorithm: SHA-256\n\n" +
                                                    "File fingerprint:\n" +
                                                    hash;

                                    executor.execute(() ->
                                            saveHistoryRecord(
                                                    "IMAGE - " + detectedType,
                                                    "Image OCR Report",
                                                    "OCR COMPLETED",
                                                    report
                                            )
                                    );

                                    showReport(
                                            "Image Analysis Report",
                                            report
                                    );
                                }

                                @Override
                                public void onError(String error) {

                                    showError(
                                            "Image OCR Failed",
                                            error
                                    );
                                }
                            }
                    );
                });

            } catch (Exception e) {

                runOnUiThread(() ->
                        showError(
                                "Image Analysis Failed",
                                e.getMessage()
                        )
                );
            }
        });
    }

    // ---------------- COMPARISON FILES ----------------

    private void loadComparisonPdf(
            Uri uri,
            boolean isOriginal
    ) {

        compareButton.setEnabled(false);
        compareButton.setAlpha(0.55f);
        comparisonStatus.setText("Loading PDF...");

        executor.execute(() -> {

            try {

                byte[] bytes = readPdfBytes(uri);

                runOnUiThread(() -> {

                    if (isOriginal) {
                        originalPdfBytes = bytes;
                    } else {
                        receivedPdfBytes = bytes;
                    }

                    boolean ready =
                            originalPdfBytes != null &&
                                    receivedPdfBytes != null;

                    if (ready) {

                        comparisonStatus.setText(
                                "Both PDFs uploaded. Ready to compare."
                        );

                        compareButton.setEnabled(true);
                        compareButton.setAlpha(1f);

                    } else if (isOriginal) {

                        comparisonStatus.setText(
                                "Original PDF uploaded. Upload received PDF."
                        );

                    } else {

                        comparisonStatus.setText(
                                "Received PDF uploaded. Upload original PDF."
                        );
                    }
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    showError(
                            "PDF Loading Failed",
                            e.getMessage()
                    );

                    boolean ready =
                            originalPdfBytes != null &&
                                    receivedPdfBytes != null;

                    compareButton.setEnabled(ready);
                    compareButton.setAlpha(ready ? 1f : 0.55f);
                });
            }
        });
    }

    // ---------------- COMPARE PDFS ----------------

    private void compareSelectedPdfs() {

        if (originalPdfBytes == null ||
                receivedPdfBytes == null) {

            showError(
                    "Missing Documents",
                    "Please upload both PDF files."
            );

            return;
        }

        compareButton.setEnabled(false);

        executor.execute(() -> {

            try {

                String report =
                        PdfComparisonAnalyzer.comparePdfs(
                                getApplicationContext(),
                                originalPdfBytes,
                                receivedPdfBytes
                        );

                saveHistoryRecord(
                        "PDF COMPARISON",
                        "PDF Comparison Report",
                        getReportResult(report),
                        report
                );

                runOnUiThread(() -> {

                    compareButton.setEnabled(true);

                    showReport(
                            "TRUSTCHAIN Comparison Report",
                            report
                    );
                });

            } catch (Exception e) {

                runOnUiThread(() -> {

                    compareButton.setEnabled(true);

                    showError(
                            "Comparison Failed",
                            e.getMessage()
                    );
                });
            }
        });
    }

    // ---------------- REPORT + GEMINI AI REVIEW ----------------

    private void showReport(
            String title,
            String report
    ) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        ScrollView scroll = new ScrollView(this);

        TextView text = makeText(
                report,
                14,
                TEXT_DARK,
                false
        );

        text.setPadding(
                dp(20),
                dp(18),
                dp(20),
                dp(18)
        );

        scroll.addView(text);

        AlertDialog.Builder builder =
                new AlertDialog.Builder(this)
                        .setTitle(title)
                        .setView(scroll)
                        .setPositiveButton("CLOSE", null)
                        .setNeutralButton(
                                "EXPORT PDF",
                                (dialog, which) ->
                                        exportReport(title, report)
                        );

        if (!title.contains("GEMINI AI REVIEW")) {

            builder.setNegativeButton(
                    "AI REVIEW",
                    (dialog, which) ->
                            confirmGeminiReview(report)
            );
        }

        builder.show();
    }

    // ---------------- GEMINI CONSENT ----------------

    private void confirmGeminiReview(String report) {

        new AlertDialog.Builder(this)
                .setTitle("Gemini AI Review")
                .setMessage(
                        "TRUSTCHAIN will send the text analysis report " +
                                "to Gemini AI for an additional explanation.\n\n" +
                                "The report may contain extracted personal information. " +
                                "Do not continue if you do not want that information " +
                                "sent to the AI service.\n\n" +
                                "Automated AI review is not proof that a document is fake or genuine."
                )
                .setNegativeButton("CANCEL", null)
                .setPositiveButton(
                        "CONTINUE",
                        (dialog, which) ->
                                runGeminiReview(report)
                )
                .show();
    }

    // ---------------- GEMINI AI REVIEW ----------------

    private void runGeminiReview(String report) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        Toast.makeText(
                this,
                "Gemini AI is reviewing the report...",
                Toast.LENGTH_LONG
        ).show();

        try {

            GeminiDocumentAnalyzer analyzer =
                    new GeminiDocumentAnalyzer();

            analyzer.analyzeDocument(
                    report,
                    executor,
                    new GeminiDocumentAnalyzer.AnalysisCallback() {

                        @Override
                        public void onSuccess(String result) {

                            runOnUiThread(() -> {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                if (result == null ||
                                        result.trim().isEmpty()) {

                                    showError(
                                            "Gemini AI Review",
                                            "Gemini returned an empty response."
                                    );

                                    return;
                                }

                                showReport(
                                        "GEMINI AI REVIEW",
                                        result
                                );
                            });
                        }

                        @Override
                        public void onError(String error) {

                            runOnUiThread(() -> {

                                if (isFinishing() || isDestroyed()) {
                                    return;
                                }

                                showError(
                                        "Gemini AI Review Failed",
                                        error == null
                                                ? "Please check your internet connection and Firebase AI configuration."
                                                : error
                                );
                            });
                        }
                    }
            );

        } catch (Exception e) {

            showError(
                    "Gemini AI Error",
                    e.getMessage()
            );
        }
    }

    // ---------------- PDF EXPORT ----------------

    private void exportReport(
            String title,
            String report
    ) {

        Toast.makeText(
                this,
                "Generating evidence report...",
                Toast.LENGTH_SHORT
        ).show();

        executor.execute(() -> {

            try {

                Uri uri = EvidenceReportGenerator.generate(
                        getApplicationContext(),
                        title,
                        report
                );

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    Intent share = new Intent(Intent.ACTION_SEND);

                    share.setType("application/pdf");
                    share.putExtra(Intent.EXTRA_STREAM, uri);

                    share.addFlags(
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                    );

                    startActivity(Intent.createChooser(
                            share,
                            "Share TRUSTCHAIN Evidence Report"
                    ));
                });

            } catch (Exception e) {

                runOnUiThread(() ->
                        showError(
                                "PDF Export Failed",
                                e.getMessage()
                        )
                );
            }
        });
    }

    // ---------------- ERROR + ABOUT ----------------

    private void showError(
            String title,
            String message
    ) {

        if (isFinishing() || isDestroyed()) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(
                        message == null
                                ? "An unexpected error occurred."
                                : message
                )
                .setPositiveButton("OK", null)
                .show();
    }

    private void showAbout() {

        new AlertDialog.Builder(this)
                .setTitle("About TRUSTCHAIN")
                .setMessage(
                        "TRUSTCHAIN helps users inspect PDFs and images " +
                                "for suspicious document changes.\n\n" +
                                "It analyses available technical indicators, " +
                                "extracts text and compares documents.\n\n" +
                                "Gemini AI can provide an additional explanation " +
                                "of the analysis report.\n\n" +
                                "SHA-256 identifies exact file contents.\n\n" +
                                "Without a trusted original or independent " +
                                "verification, a document cannot be declared genuine."
                )
                .setPositiveButton("OK", null)
                .show();
    }

    // ---------------- LOGOUT ----------------

    private void logout() {

        firebaseAuth.signOut();

        Intent intent = new Intent(
                MainActivity.this,
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {

        super.onDestroy();

        executor.shutdown();

        if (historyDbHelper != null) {
            historyDbHelper.close();
        }
    }
}