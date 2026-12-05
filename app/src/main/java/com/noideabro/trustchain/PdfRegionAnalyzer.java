package com.noideabro.trustchain;

import android.content.Context;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.text.PDFTextStripper;
import com.tom_roush.pdfbox.text.TextPosition;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PdfRegionAnalyzer {

    public static class Region {
        public int page;
        public String text;
        public float x;
        public float y;
        public float width;
        public float height;
        public float fontSize;
        public String reason;

        public Region(int page, String text,
                      float x, float y,
                      float width, float height,
                      float fontSize) {

            this.page = page;
            this.text = text;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.fontSize = fontSize;
            this.reason = "";
        }
    }

    private static class RegionStripper extends PDFTextStripper {

        final List<Region> regions = new ArrayList<>();
        int pageNumber = 0;

        RegionStripper() throws IOException {
            super();
        }

        @Override
        protected void startPage(PDPage page) throws IOException {
            super.startPage(page);
            pageNumber++;
        }

        @Override
        protected void writeString(
                String text,
                List<TextPosition> positions
        ) throws IOException {

            if (text == null || text.trim().isEmpty()
                    || positions == null || positions.isEmpty()) {
                super.writeString(text, positions);
                return;
            }

            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;
            float fontTotal = 0;
            int fontCount = 0;

            for (TextPosition p : positions) {

                if (p == null) continue;

                float px = p.getXDirAdj();
                float py = p.getYDirAdj();
                float pw = p.getWidthDirAdj();
                float ph = p.getHeightDir();

                if (!Float.isFinite(px) ||
                        !Float.isFinite(py) ||
                        !Float.isFinite(pw) ||
                        !Float.isFinite(ph)) {
                    continue;
                }

                minX = Math.min(minX, px);
                minY = Math.min(minY, py - ph);
                maxX = Math.max(maxX, px + pw);
                maxY = Math.max(maxY, py);

                float size = p.getFontSizeInPt();

                if (Float.isFinite(size) && size > 0) {
                    fontTotal += size;
                    fontCount++;
                }
            }

            if (minX != Float.MAX_VALUE && fontCount > 0) {

                regions.add(new Region(
                        pageNumber,
                        text.trim(),
                        minX,
                        minY,
                        maxX - minX,
                        maxY - minY,
                        fontTotal / fontCount
                ));
            }

            super.writeString(text, positions);
        }
    }

    public static List<Region> analyze(
            Context context,
            byte[] pdfBytes
    ) throws IOException {

        List<Region> results = new ArrayList<>();

        if (context == null ||
                pdfBytes == null ||
                pdfBytes.length == 0) {
            return results;
        }

        PDFBoxResourceLoader.init(
                context.getApplicationContext()
        );

        try (PDDocument document = PDDocument.load(
                new ByteArrayInputStream(pdfBytes))) {

            RegionStripper stripper = new RegionStripper();

            stripper.getText(document);

            List<Region> regions = stripper.regions;

            if (regions.isEmpty()) {
                return results;
            }

            List<Float> sizes = new ArrayList<>();

            for (Region region : regions) {
                if (region.fontSize > 0 &&
                        Float.isFinite(region.fontSize)) {
                    sizes.add(region.fontSize);
                }
            }

            if (sizes.isEmpty()) {
                return results;
            }

            Collections.sort(sizes);

            int middle = sizes.size() / 2;
            float median;

            if (sizes.size() % 2 == 0) {
                median = (sizes.get(middle - 1)
                        + sizes.get(middle)) / 2f;
            } else {
                median = sizes.get(middle);
            }

            for (int i = 0; i < regions.size(); i++) {

                Region current = regions.get(i);

                float ratio = current.fontSize / median;

                if (ratio > 1.8f || ratio < 0.55f) {
                    addReason(
                            current,
                            "Unusual font size compared with document text"
                    );
                }

                if (i > 0) {

                    Region previous = regions.get(i - 1);

                    boolean samePage =
                            current.page == previous.page;

                    boolean sameLine =
                            Math.abs(current.y - previous.y) < 5;

                    float gap =
                            current.x -
                                    (previous.x + previous.width);

                    if (samePage && sameLine && gap > 30) {
                        addReason(
                                current,
                                "Unusually large gap after previous text region"
                        );
                    }
                }

                if (!current.reason.isEmpty()) {
                    results.add(current);
                }
            }
        }

        return results;
    }

    private static void addReason(
            Region region,
            String reason
    ) {
        if (region.reason.isEmpty()) {
            region.reason = reason;
        } else {
            region.reason += "; " + reason;
        }
    }
}