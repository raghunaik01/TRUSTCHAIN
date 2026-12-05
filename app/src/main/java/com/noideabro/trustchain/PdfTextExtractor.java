package com.noideabro.trustchain;

import android.content.Context;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

import java.io.ByteArrayInputStream;

public class PdfTextExtractor {

    public static String extractText(
            Context context,
            byte[] pdfBytes
    ) throws Exception {

        PDFBoxResourceLoader.init(
                context.getApplicationContext());

        try (PDDocument document = PDDocument.load(
                new ByteArrayInputStream(pdfBytes))) {

            PDFTextStripper stripper = new PDFTextStripper();

            return stripper.getText(document);
        }
    }
}