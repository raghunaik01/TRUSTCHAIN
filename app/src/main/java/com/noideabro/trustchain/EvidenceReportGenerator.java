package com.noideabro.trustchain;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class EvidenceReportGenerator {

    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;
    private static final int MARGIN = 45;
    private static final int BOTTOM_LIMIT = 770;

    public static Uri generate(
            Context context,
            String reportTitle,
            String reportText
    ) throws Exception {

        PdfDocument document = new PdfDocument();

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(0xFF12273D);
        titlePaint.setTextSize(23);
        titlePaint.setTypeface(Typeface.DEFAULT_BOLD);

        Paint headingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        headingPaint.setColor(0xFF14BEAC);
        headingPaint.setTextSize(12);
        headingPaint.setTypeface(Typeface.DEFAULT_BOLD);

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(0xFF263238);
        textPaint.setTextSize(11);

        Paint footerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        footerPaint.setColor(0xFF777777);
        footerPaint.setTextSize(9);

        PageWriter writer = new PageWriter(
                document,
                titlePaint,
                headingPaint,
                textPaint,
                footerPaint
        );

        try {
            String date = new SimpleDateFormat(
                    "dd MMM yyyy, hh:mm a",
                    Locale.getDefault()
            ).format(new Date());

            writer.startPage();

            writer.drawTextLine(
                    reportTitle == null
                            ? "Document Analysis"
                            : reportTitle,
                    titlePaint,
                    30
            );

            writer.drawTextLine(
                    "Generated: " + date,
                    footerPaint,
                    25
            );

            writer.drawTextLine(
                    "AUTHENTICITY STATUS: UNVERIFIED",
                    headingPaint,
                    30
            );

            String[] lines = (
                    reportText == null ? "" : reportText
            ).split("\\n");

            for (String line : lines) {
                writer.drawWrappedLine(line, textPaint);
            }

            writer.finish();

            String filename = "TRUSTCHAIN_Report_"
                    + System.currentTimeMillis() + ".pdf";

            Uri resultUri;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                ContentValues values = new ContentValues();

                values.put(
                        MediaStore.MediaColumns.DISPLAY_NAME,
                        filename
                );

                values.put(
                        MediaStore.MediaColumns.MIME_TYPE,
                        "application/pdf"
                );

                values.put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS
                                + "/TRUSTCHAIN"
                );

                resultUri = context.getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        values
                );

                if (resultUri == null) {
                    throw new Exception(
                            "Could not create report file."
                    );
                }

                try (OutputStream output =
                             context.getContentResolver()
                                     .openOutputStream(resultUri)) {

                    if (output == null) {
                        throw new Exception(
                                "Cannot write PDF report."
                        );
                    }

                    document.writeTo(output);

                } catch (Exception e) {

                    context.getContentResolver().delete(
                            resultUri,
                            null,
                            null
                    );

                    throw e;
                }

            } else {

                File directory = context.getExternalFilesDir(
                        Environment.DIRECTORY_DOCUMENTS
                );

                if (directory == null) {
                    throw new Exception(
                            "Storage unavailable."
                    );
                }

                if (!directory.exists() && !directory.mkdirs()) {
                    throw new Exception(
                            "Cannot create report folder."
                    );
                }

                File file = new File(directory, filename);

                try (FileOutputStream output =
                             new FileOutputStream(file)) {

                    document.writeTo(output);
                }

                resultUri = Uri.fromFile(file);
            }

            return resultUri;

        } finally {
            document.close();
        }
    }

    private static class PageWriter {

        private final PdfDocument document;
        private final Paint titlePaint;
        private final Paint headingPaint;
        private final Paint textPaint;
        private final Paint footerPaint;

        private PdfDocument.Page page;
        private Canvas canvas;

        private int pageNumber = 0;
        private int y = 0;

        PageWriter(
                PdfDocument document,
                Paint titlePaint,
                Paint headingPaint,
                Paint textPaint,
                Paint footerPaint
        ) {
            this.document = document;
            this.titlePaint = titlePaint;
            this.headingPaint = headingPaint;
            this.textPaint = textPaint;
            this.footerPaint = footerPaint;
        }

        void startPage() {

            pageNumber++;

            PdfDocument.PageInfo info =
                    new PdfDocument.PageInfo.Builder(
                            PAGE_WIDTH,
                            PAGE_HEIGHT,
                            pageNumber
                    ).create();

            page = document.startPage(info);
            canvas = page.getCanvas();

            y = 65;

            canvas.drawText(
                    "TRUSTCHAIN",
                    MARGIN,
                    38,
                    titlePaint
            );

            canvas.drawText(
                    "DOCUMENT EVIDENCE REPORT",
                    MARGIN,
                    y,
                    headingPaint
            );

            y += 30;
        }

        void drawTextLine(
                String text,
                Paint paint,
                int spacing
        ) {
            ensureSpace(20);

            canvas.drawText(
                    text == null ? "" : text,
                    MARGIN,
                    y,
                    paint
            );

            y += spacing;
        }

        void drawWrappedLine(
                String original,
                Paint paint
        ) {

            if (original == null || original.trim().isEmpty()) {
                y += 10;
                return;
            }

            String remaining = original.trim();

            while (!remaining.isEmpty()) {

                ensureSpace(20);

                int end = 0;

                while (end < remaining.length()) {

                    String candidate =
                            remaining.substring(0, end + 1);

                    if (paint.measureText(candidate)
                            > PAGE_WIDTH - (2 * MARGIN)) {
                        break;
                    }

                    end++;
                }

                if (end == 0) {
                    end = 1;
                }

                if (end < remaining.length()) {

                    int space = remaining.lastIndexOf(
                            ' ',
                            end - 1
                    );

                    if (space > 0) {
                        end = space;
                    }
                }

                String part = remaining.substring(0, end).trim();

                canvas.drawText(
                        part,
                        MARGIN,
                        y,
                        paint
                );

                remaining = remaining.substring(end).trim();
                y += 17;
            }
        }

        private void ensureSpace(int required) {

            if (y + required > BOTTOM_LIMIT) {
                finishCurrentPage();
                startPage();
            }
        }

        private void finishCurrentPage() {

            canvas.drawText(
                    "TRUSTCHAIN | Analysis evidence | Page "
                            + pageNumber,
                    MARGIN,
                    PAGE_HEIGHT - 30,
                    footerPaint
            );

            canvas.drawText(
                    "Authenticity is not guaranteed by this report.",
                    MARGIN,
                    PAGE_HEIGHT - 15,
                    footerPaint
            );

            document.finishPage(page);
            page = null;
            canvas = null;
        }

        void finish() {

            if (page != null) {
                finishCurrentPage();
            }
        }
    }
}