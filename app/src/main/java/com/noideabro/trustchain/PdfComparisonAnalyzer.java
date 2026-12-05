package com.noideabro.trustchain;

import android.content.Context;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PdfComparisonAnalyzer {

    private static final int MAX_FILE_SIZE = 15 * 1024 * 1024;
    private static final int MAX_REPORT_LINES = 30;

    private static final Pattern FIELD_PATTERN = Pattern.compile(
            "(?i)^\\s*(bank account(?: number)?|" +
                    "account number|account no\\.?|a/c no\\.?|" +
                    "invoice number|invoice no\\.?|" +
                    "total amount|amount|total|" +
                    "date|customer name|name)\\s*" +
                    "(?::|\\-|\\s)\\s*(.*?)\\s*$"
    );

    private static final Pattern LABEL_ONLY_PATTERN = Pattern.compile(
            "(?i)^\\s*(bank account(?: number)?|" +
                    "account number|account no\\.?|a/c no\\.?|" +
                    "invoice number|invoice no\\.?|" +
                    "total amount|amount|total|" +
                    "date|customer name|name)\\s*[:\\-]?\\s*$"
    );

    public static String comparePdfs(
            Context context,
            byte[] originalBytes,
            byte[] receivedBytes
    ) throws Exception {

        if (context == null ||
                originalBytes == null ||
                receivedBytes == null ||
                originalBytes.length == 0 ||
                receivedBytes.length == 0) {

            throw new Exception("Invalid PDF files.");
        }

        if (originalBytes.length > MAX_FILE_SIZE ||
                receivedBytes.length > MAX_FILE_SIZE) {

            throw new Exception("Each PDF must be 15 MB or smaller.");
        }

        PDFBoxResourceLoader.init(
                context.getApplicationContext()
        );

        String originalText = extractText(originalBytes);
        String receivedText = extractText(receivedBytes);

        if (originalText.trim().isEmpty() ||
                receivedText.trim().isEmpty()) {

            return buildIncompleteReport(
                    originalText,
                    receivedText
            );
        }

        List<String> originalLines = getLines(originalText);
        List<String> receivedLines = getLines(receivedText);

        Map<String, Integer> originalCounts =
                countLines(originalLines);

        Map<String, Integer> receivedCounts =
                countLines(receivedLines);

        List<String> removed = new ArrayList<>();
        List<String> added = new ArrayList<>();

        compareLines(originalLines, originalCounts,
                receivedCounts, removed);

        compareLines(receivedLines, receivedCounts,
                originalCounts, added);

        Map<String, List<String>> originalFields =
                extractFields(originalLines);

        Map<String, List<String>> receivedFields =
                extractFields(receivedLines);

        StringBuilder report = new StringBuilder();

        report.append("TRUSTCHAIN DOCUMENT COMPARISON\n");
        report.append("==============================\n\n");

        report.append("ORIGINAL PDF SIZE: ")
                .append(originalBytes.length / 1024)
                .append(" KB\n");

        report.append("RECEIVED PDF SIZE: ")
                .append(receivedBytes.length / 1024)
                .append(" KB\n\n");

        report.append("1. TEXT EXTRACTION\n");
        report.append("------------------------------\n");

        report.append("Original characters: ")
                .append(originalText.length()).append("\n");

        report.append("Received characters: ")
                .append(receivedText.length()).append("\n");

        report.append("Original extracted lines: ")
                .append(originalLines.size()).append("\n");

        report.append("Received extracted lines: ")
                .append(receivedLines.size()).append("\n\n");

        report.append("2. TEXT DIFFERENCES\n");
        report.append("------------------------------\n");

        report.append("Removed lines: ")
                .append(removed.size()).append("\n");

        report.append("Added lines: ")
                .append(added.size()).append("\n\n");

        appendLines(report, "REMOVED TEXT", removed);
        appendLines(report, "ADDED TEXT", added);

        report.append("3. IMPORTANT FIELD COMPARISON\n");
        report.append("------------------------------\n");

        int changedFields = 0;

        Set<String> allKeys = new LinkedHashSet<>();
        allKeys.addAll(originalFields.keySet());
        allKeys.addAll(receivedFields.keySet());

        for (String key : allKeys) {

            List<String> oldValues = originalFields.get(key);
            List<String> newValues = receivedFields.get(key);

            if (oldValues == null) {

                report.append(key).append(": NEW FIELD\n");
                report.append("Received: ")
                        .append(newValues).append("\n\n");

                changedFields++;
                continue;
            }

            if (newValues == null) {

                report.append(key).append(": MISSING FIELD\n");
                report.append("Original: ")
                        .append(oldValues).append("\n\n");

                changedFields++;
                continue;
            }

            if (!normaliseValues(oldValues)
                    .equals(normaliseValues(newValues))) {

                report.append(key).append(": CHANGED\n");

                report.append("Original: ")
                        .append(oldValues).append("\n");

                report.append("Received: ")
                        .append(newValues).append("\n\n");

                changedFields++;
            }
        }

        if (changedFields == 0) {
            report.append(
                    "No changes found in recognised labelled fields.\n\n"
            );
        }

        report.append("4. COMPARISON SUMMARY\n");
        report.append("------------------------------\n");

        report.append("Changed, missing or new fields: ")
                .append(changedFields).append("\n");

        report.append("Removed text lines: ")
                .append(removed.size()).append("\n");

        report.append("Added text lines: ")
                .append(added.size()).append("\n\n");

        if (changedFields > 0) {

            report.append(
                    "RESULT: IMPORTANT FIELD DIFFERENCES DETECTED\n"
            );

        } else if (!removed.isEmpty() || !added.isEmpty()) {

            report.append(
                    "RESULT: TEXT DIFFERENCES DETECTED\n"
            );

        } else {

            report.append(
                    "RESULT: NO EXTRACTED TEXT DIFFERENCES DETECTED\n"
            );
        }

        report.append("\n5. VERIFICATION LIMITATIONS\n");
        report.append("------------------------------\n");

        report.append(
                "Comparison is based on extracted PDF text.\n"
        );

        report.append(
                "Separate-line labels and values are supported.\n"
        );

        report.append(
                "Image-only PDFs may require OCR.\n"
        );

        report.append(
                "Visual alterations and digital signatures are not verified.\n"
        );

        report.append(
                "A difference does not prove forgery.\n"
        );

        report.append(
                "AUTHENTICITY STATUS: UNVERIFIED\n"
        );

        return report.toString();
    }

    private static String extractText(byte[] bytes)
            throws Exception {

        try (PDDocument document = PDDocument.load(
                new ByteArrayInputStream(bytes))) {

            PDFTextStripper stripper = new PDFTextStripper();

            return stripper.getText(document);
        }
    }

    private static List<String> getLines(String text) {

        List<String> result = new ArrayList<>();

        for (String line : text.split("\\R")) {

            String clean = line.trim();

            if (!clean.isEmpty()) {
                result.add(clean);
            }
        }

        return result;
    }

    private static Map<String, Integer> countLines(
            List<String> lines) {

        Map<String, Integer> counts = new LinkedHashMap<>();

        for (String line : lines) {

            String key = normalize(line);

            counts.put(
                    key,
                    counts.containsKey(key)
                            ? counts.get(key) + 1
                            : 1
            );
        }

        return counts;
    }

    private static void compareLines(
            List<String> displayLines,
            Map<String, Integer> first,
            Map<String, Integer> second,
            List<String> output) {

        Map<String, Integer> used = new LinkedHashMap<>();

        for (String line : displayLines) {

            String key = normalize(line);

            int alreadyUsed = used.containsKey(key)
                    ? used.get(key) : 0;

            int available = first.containsKey(key)
                    ? first.get(key) : 0;

            int otherCount = second.containsKey(key)
                    ? second.get(key) : 0;

            if (alreadyUsed < Math.max(0, available - otherCount)) {
                output.add(line);
            }

            used.put(key, alreadyUsed + 1);
        }
    }

    private static Map<String, List<String>> extractFields(
            List<String> lines) {

        Map<String, List<String>> fields = new LinkedHashMap<>();

        for (int i = 0; i < lines.size(); i++) {

            String line = lines.get(i);

            Matcher inlineMatcher = FIELD_PATTERN.matcher(line);

            if (inlineMatcher.matches()) {

                String key = canonicalKey(inlineMatcher.group(1));
                String value = inlineMatcher.group(2).trim();

                if (!value.isEmpty()) {
                    addField(fields, key, value);
                } else if (i + 1 < lines.size()) {

                    String next = lines.get(i + 1).trim();

                    if (!isLabel(next)) {
                        addField(fields, key, next);
                        i++;
                    }
                }

                continue;
            }

            Matcher labelMatcher =
                    LABEL_ONLY_PATTERN.matcher(line);

            if (labelMatcher.matches() && i + 1 < lines.size()) {

                String key = canonicalKey(labelMatcher.group(1));
                String next = lines.get(i + 1).trim();

                if (!next.isEmpty() && !isLabel(next)) {
                    addField(fields, key, next);
                    i++;
                }
            }
        }

        return fields;
    }

    private static boolean isLabel(String text) {

        return LABEL_ONLY_PATTERN.matcher(text).matches()
                || FIELD_PATTERN.matcher(text).matches();
    }

    private static String canonicalKey(String label) {

        String key = label.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");

        if (key.equals("bankaccount") ||
                key.equals("accountnumber") ||
                key.equals("accountno") ||
                key.equals("acno")) {
            return "bank account";
        }

        if (key.equals("invoiceno")) {
            return "invoice number";
        }

        if (key.equals("total")) {
            return "total amount";
        }

        if (key.equals("customername")) {
            return "customer name";
        }

        return key;
    }

    private static void addField(
            Map<String, List<String>> fields,
            String key,
            String value) {

        if (!fields.containsKey(key)) {
            fields.put(key, new ArrayList<String>());
        }

        fields.get(key).add(value);
    }

    private static String normalize(String text) {

        return text.toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static String normaliseValues(List<String> values) {

        StringBuilder result = new StringBuilder();

        for (String value : values) {
            result.append(normalize(value)).append("|");
        }

        return result.toString();
    }

    private static void appendLines(
            StringBuilder report,
            String title,
            List<String> lines) {

        report.append(title).append("\n");

        int limit = Math.min(lines.size(), MAX_REPORT_LINES);

        for (int i = 0; i < limit; i++) {

            report.append("- ")
                    .append(lines.get(i))
                    .append("\n");
        }

        if (lines.size() > limit) {

            report.append("...and ")
                    .append(lines.size() - limit)
                    .append(" more lines.\n");
        }

        report.append("\n");
    }

    private static String buildIncompleteReport(
            String original,
            String received) {

        StringBuilder report = new StringBuilder();

        report.append("TRUSTCHAIN COMPARISON\n\n");
        report.append("TEXT EXTRACTION INCOMPLETE\n\n");

        report.append("Original text available: ")
                .append(original.trim().isEmpty() ? "No" : "Yes")
                .append("\n");

        report.append("Received text available: ")
                .append(received.trim().isEmpty() ? "No" : "Yes")
                .append("\n\n");

        report.append(
                "One or both documents may be scanned PDFs.\n"
        );

        report.append(
                "OCR is required before reliable text comparison.\n"
        );

        report.append(
                "AUTHENTICITY STATUS: UNVERIFIED\n"
        );

        return report.toString();
    }
}