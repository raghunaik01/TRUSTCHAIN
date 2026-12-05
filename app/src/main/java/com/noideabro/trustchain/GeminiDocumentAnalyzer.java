package com.noideabro.trustchain;

import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.Content;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.concurrent.Executor;

public class GeminiDocumentAnalyzer {

    private final GenerativeModelFutures model;

    public GeminiDocumentAnalyzer() {

        GenerativeModel generativeModel =
                FirebaseAI.getInstance(
                        GenerativeBackend.googleAI()
                ).generativeModel("gemini-2.5-flash");

        model = GenerativeModelFutures.from(generativeModel);
    }

    public void analyzeDocument(
            String documentReport,
            Executor executor,
            AnalysisCallback callback
    ) {

        String prompt =
                "You are a document evidence analysis assistant. " +
                        "Review the following technical document analysis report. " +
                        "Explain suspicious indicators, possible harmless explanations, " +
                        "and what should be manually verified. " +
                        "Do not claim a document is fake or original without authoritative verification. " +
                        "Clearly state that automated indicators are not proof of fraud.\n\n" +
                        "DOCUMENT REPORT:\n" + documentReport;

        Content content = new Content.Builder()
                .addText(prompt)
                .build();

        ListenableFuture<GenerateContentResponse> future =
                model.generateContent(content);

        Futures.addCallback(future, new FutureCallback<GenerateContentResponse>() {

            @Override
            public void onSuccess(GenerateContentResponse response) {
                callback.onSuccess(response.getText());
            }

            @Override
            public void onFailure(Throwable error) {
                callback.onError(error.getMessage());
            }

        }, executor);
    }

    public interface AnalysisCallback {
        void onSuccess(String result);
        void onError(String error);
    }
}