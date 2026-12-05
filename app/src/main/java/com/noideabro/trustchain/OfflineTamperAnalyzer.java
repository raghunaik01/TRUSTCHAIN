package com.noideabro.trustchain;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OfflineTamperAnalyzer {

    private static int readCount(String report, String label) {
        if (report == null) return 0;

        Pattern pattern = Pattern.compile(
                "(?im)^\\s*" + Pattern.quote(label) +
                        "\\s*:\\s*(\\d+)\\s*$"
        );

        Matcher matcher = pattern.matcher(report);

        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }

        return 0;
    }

    public static String analyze(String extractedText,
                                 String technicalReport) {

        StringBuilder report = new StringBuilder();

        report.append("TRUSTCHAIN OFFLINE ANALYSIS\n");
        report.append("===========================\n\n");

        if (extractedText == null ||
                extractedText.trim().isEmpty()) {

            report.append("RESULT: UNABLE TO DETERMINE\n");
            report.append("Reason: No readable text available.\n");
            return report.toString();
        }

        String text = extractedText.trim();

        report.append("1. TEXT ANALYSIS\n");
        report.append("Readable characters: ")
                .append(text.length()).append("\n");

        String[] lines = text.split("\\r?\\n");
        Set<String> uniqueLines = new HashSet<>();

        int repeatedLines = 0;

        for (String line : lines) {
            String cleaned =
                    line.trim().toLowerCase(Locale.ROOT);

            if (cleaned.length() > 15 &&
                    !uniqueLines.add(cleaned)) {
                repeatedLines++;
            }
        }

        report.append("Repeated long lines: ")
                .append(repeatedLines).append("\n");

        report.append("\n2. TECHNICAL EVIDENCE\n");

        int unusualFontPositions = readCount(
                technicalReport,
                "Unusual text positions by font size"
        );

        int largeGaps = readCount(
                technicalReport,
                "Large-gap observations"
        );

        int negativePositions = readCount(
                technicalReport,
                "Negative-position observations"
        );

        report.append("Unusual font-position observations: ")
                .append(unusualFontPositions).append("\n");

        report.append("Large-gap observations: ")
                .append(largeGaps).append("\n");

        report.append("Negative-position observations: ")
                .append(negativePositions).append("\n");

        report.append("\n3. REVIEW FINDINGS\n");

        int indicators = 0;

        if (repeatedLines > 2) {
            indicators++;
            report.append(
                    "- Repeated text detected. Review repeated lines.\n"
            );
        }

        if (unusualFontPositions > 0) {
            indicators++;
            report.append(
                    "- Unusual font-position patterns detected. "
                            + "Inspect affected text regions.\n"
            );
        }

        if (largeGaps > 0) {
            indicators++;
            report.append(
                    "- Large text-position gaps detected. "
                            + "Inspect affected layout regions.\n"
            );
        }

        if (negativePositions > 0) {
            indicators++;
            report.append(
                    "- Negative text positions detected. "
                            + "Inspect PDF text placement.\n"
            );
        }

        if (indicators == 0) {
            report.append("No suspicious indicators found by these checks.\n");
        }

        report.append("\n4. ANALYSIS SUMMARY\n");

        report.append("Indicator categories found: ")
                .append(indicators).append("\n");

        if (indicators > 0) {
            report.append(
                    "STATUS: REVIEW REQUIRED\n"
            );
            report.append(
                    "Suspicious formatting indicators require "
                            + "manual inspection. They are not proof of fraud.\n"
            );
        } else {
            report.append(
                    "STATUS: NO TAMPERING INDICATORS FOUND\n"
            );
            report.append(
                    "This does not establish that the document is original.\n"
            );
        }

        report.append("\nVERIFICATION: UNVERIFIED\n");

        report.append("\nIMPORTANT NOTICE\n");
        report.append(
                "This is preliminary rule-based analysis, not a "
                        + "validated AI forgery detector. Formatting anomalies "
                        + "can have legitimate causes. Issuer verification or "
                        + "a trusted original is needed to establish authenticity.\n"
        );

        return report.toString();
    }
}