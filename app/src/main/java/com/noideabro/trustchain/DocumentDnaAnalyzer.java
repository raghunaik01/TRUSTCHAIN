package com.noideabro.trustchain;

import android.content.Context;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.PDResources;
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation;
import com.tom_roush.pdfbox.pdmodel.graphics.PDXObject;
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import com.tom_roush.pdfbox.text.TextPosition;
import com.tom_roush.pdfbox.cos.COSName;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class DocumentDnaAnalyzer {

    private static class TextRun {
        float x, y, width, fontSize;

        TextRun(TextPosition position) {
            x = position.getXDirAdj();
            y = position.getYDirAdj();
            width = position.getWidthDirAdj();
            fontSize = position.getFontSizeInPt();
        }
    }

    private static class LayoutAnalyzer extends PDFTextStripper {

        final List<TextRun> runs = new ArrayList<>();

        LayoutAnalyzer() throws IOException {
            super();
        }

        @Override
        protected void writeString(
                String text,
                List<TextPosition> positions
        ) throws IOException {

            if (positions != null && text != null
                    && !text.trim().isEmpty()) {

                for (TextPosition position : positions) {
                    if (position != null) {
                        runs.add(new TextRun(position));
                    }
                }
            }

            super.writeString(text, positions);
        }
    }

    public static String inspectPdf(
            Context context,
            byte[] pdfBytes
    ) {

        if (context == null) {
            return "ERROR: Application context missing.";
        }

        if (pdfBytes == null || pdfBytes.length == 0) {
            return "ERROR: Empty document.";
        }

        StringBuilder report = new StringBuilder();
        PDDocument document = null;

        try {
            PDFBoxResourceLoader.init(
                    context.getApplicationContext());

            document = PDDocument.load(
                    new ByteArrayInputStream(pdfBytes));

            report.append("TRUSTCHAIN DOCUMENT DNA REPORT\n");
            report.append("==============================\n\n");

            report.append("1. PDF STRUCTURE\n");
            report.append("------------------------------\n");
            report.append("PDF parsing: Successful\n");
            report.append("File size: ")
                    .append(pdfBytes.length / 1024)
                    .append(" KB\n");
            report.append("Pages: ")
                    .append(document.getNumberOfPages())
                    .append("\n");
            report.append("Encrypted: ")
                    .append(document.isEncrypted() ? "Yes" : "No")
                    .append("\n\n");

            int imageCount = 0;
            int annotationCount = 0;
            Set<String> fonts = new HashSet<>();

            for (PDPage page : document.getPages()) {

                PDResources resources = page.getResources();

                if (resources != null) {
                    for (COSName fontName : resources.getFontNames()) {
                        fonts.add(fontName.getName());
                    }

                    for (COSName name : resources.getXObjectNames()) {
                        try {
                            PDXObject object = resources.getXObject(name);

                            if (object instanceof PDImageXObject) {
                                imageCount++;
                            }
                        } catch (Exception ignored) {
                            // Record unavailable objects separately in future.
                        }
                    }
                }

                try {
                    annotationCount += page.getAnnotations().size();
                } catch (Exception ignored) {
                    // Annotation inspection may fail for malformed entries.
                }
            }

            report.append("2. DOCUMENT ELEMENTS\n");
            report.append("------------------------------\n");
            report.append("Font resource names: ")
                    .append(fonts.size()).append("\n");
            report.append("Image objects: ")
                    .append(imageCount).append("\n");
            report.append("Annotations: ")
                    .append(annotationCount).append("\n\n");

            LayoutAnalyzer analyzer = new LayoutAnalyzer();
            String extractedText = analyzer.getText(document);

            report.append("3. TEXT ANALYSIS\n");
            report.append("------------------------------\n");
            report.append("Extracted characters: ")
                    .append(extractedText.length()).append("\n");
            report.append("Text positions: ")
                    .append(analyzer.runs.size()).append("\n");
            report.append("Text available: ")
                    .append(extractedText.trim().isEmpty() ? "No" : "Yes")
                    .append("\n\n");

            report.append("4. FONT SIZE ANALYSIS\n");
            report.append("------------------------------\n");

            List<Float> sizes = new ArrayList<>();

            for (TextRun run : analyzer.runs) {
                if (Float.isFinite(run.fontSize) && run.fontSize > 0) {
                    sizes.add(run.fontSize);
                }
            }

            if (sizes.isEmpty()) {
                report.append("No measurable font sizes found.\n");
            } else {
                Collections.sort(sizes);

                int middle = sizes.size() / 2;
                float median;

                if (sizes.size() % 2 == 0) {
                    median = (sizes.get(middle - 1)
                            + sizes.get(middle)) / 2f;
                } else {
                    median = sizes.get(middle);
                }

                int unusualSizes = 0;

                for (TextRun run : analyzer.runs) {
                    if (run.fontSize <= 0 || !Float.isFinite(run.fontSize)) {
                        continue;
                    }

                    float ratio = run.fontSize / median;

                    if (ratio > 1.8f || ratio < 0.55f) {
                        unusualSizes++;
                    }
                }

                report.append("Median font size: ")
                        .append(String.format(Locale.US, "%.2f", median))
                        .append(" pt\n");

                report.append("Unusual text positions by font size: ")
                        .append(unusualSizes).append("\n");
            }

            report.append("\n5. TEXT POSITION ANALYSIS\n");
            report.append("------------------------------\n");

            int negativePositions = 0;
            int largeGaps = 0;

            for (int i = 0; i < analyzer.runs.size(); i++) {
                TextRun current = analyzer.runs.get(i);

                if (!Float.isFinite(current.x)
                        || !Float.isFinite(current.y)
                        || !Float.isFinite(current.width)) {
                    continue;
                }

                if (current.x < -2 || current.y < -2) {
                    negativePositions++;
                }

                if (i > 0) {
                    TextRun previous = analyzer.runs.get(i - 1);

                    boolean sameLine =
                            Math.abs(current.y - previous.y) < 3;

                    float gap =
                            current.x - (previous.x + previous.width);

                    if (sameLine && gap > 30) {
                        largeGaps++;
                    }
                }
            }

            report.append("Negative-position observations: ")
                    .append(negativePositions).append("\n");
            report.append("Large-gap observations: ")
                    .append(largeGaps).append("\n");

            report.append(
                    "These are preliminary observations, not proof of tampering.\n");

            PDDocumentInformation info =
                    document.getDocumentInformation();

            report.append("\n6. DOCUMENT METADATA\n");
            report.append("------------------------------\n");
            report.append("Title: ")
                    .append(valueOrUnknown(info.getTitle())).append("\n");
            report.append("Author: ")
                    .append(valueOrUnknown(info.getAuthor())).append("\n");
            report.append("Creator: ")
                    .append(valueOrUnknown(info.getCreator())).append("\n");
            report.append("Producer: ")
                    .append(valueOrUnknown(info.getProducer())).append("\n");
            report.append("Creation date: ")
                    .append(info.getCreationDate() == null
                            ? "Not available"
                            : info.getCreationDate().getTime()).append("\n");
            report.append("Modification date: ")
                    .append(info.getModificationDate() == null
                            ? "Not available"
                            : info.getModificationDate().getTime()).append("\n");

            report.append("\n7. PRELIMINARY ASSESSMENT\n");
            report.append("------------------------------\n");
            report.append("PDF structural inspection completed.\n");
            report.append("Metadata may be missing or modified.\n");
            report.append("Font and layout variations may be legitimate.\n");
            report.append("AUTHENTICITY STATUS: UNVERIFIED\n");

        } catch (Exception e) {
            report.append("\nANALYSIS ERROR\n");
            report.append("------------------------------\n");
            report.append("Unable to analyse this PDF safely.\n");
            report.append("Details: ")
                    .append(e.getMessage() == null
                            ? "Unknown PDF processing error."
                            : e.getMessage());
        } finally {
            if (document != null) {
                try {
                    document.close();
                } catch (Exception ignored) {
                }
            }
        }

        return report.toString();
    }

    private static String valueOrUnknown(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "Not available";
        }
        return value;
    }
}