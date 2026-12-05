package com.noideabro.trustchain;

import android.content.Context;
import android.net.Uri;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;

public class ImageOcrAnalyzer {

    public interface OcrCallback {
        void onSuccess(String extractedText);
        void onError(String error);
    }

    public static void readImage(
            Context context,
            Uri imageUri,
            OcrCallback callback
    ) {

        TextRecognizer recognizer =
                TextRecognition.getClient(
                        TextRecognizerOptions.DEFAULT_OPTIONS
                );

        try {
            InputImage image =
                    InputImage.fromFilePath(context, imageUri);

            recognizer.process(image)
                    .addOnSuccessListener(result -> {

                        StringBuilder output = new StringBuilder();

                        for (Text.TextBlock block : result.getTextBlocks()) {

                            for (Text.Line line : block.getLines()) {
                                output.append(line.getText());
                                output.append("\n");
                            }

                            output.append("\n");
                        }

                        String extractedText = output.toString().trim();

                        recognizer.close();

                        if (extractedText.isEmpty()) {
                            callback.onSuccess(
                                    "No readable text found in this image."
                            );
                        } else {
                            callback.onSuccess(extractedText);
                        }
                    })
                    .addOnFailureListener(error -> {

                        recognizer.close();

                        callback.onError(
                                "OCR failed: " + error.getMessage()
                        );
                    });

        } catch (IOException exception) {

            recognizer.close();

            callback.onError(
                    "Unable to open image: " + exception.getMessage()
            );
        }
    }
}