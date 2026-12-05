package com.noideabro.trustchain;

public class DocumentTypeDetector {

    public static String detect(String text) {

        if (text == null || text.trim().isEmpty()) {
            return "UNKNOWN DOCUMENT";
        }

        String data = text.toLowerCase();

        if (data.contains("marks card")
                || data.contains("statement of marks")
                || data.contains("register number")) {
            return "MARKS CARD";
        }

        if (data.contains("invoice")
                || data.contains("gstin")) {
            return "INVOICE";
        }

        if (data.contains("receipt")
                || data.contains("payment received")) {
            return "RECEIPT";
        }

        if (data.contains("bank statement")
                || data.contains("account number")) {
            return "BANK STATEMENT";
        }

        if (data.contains("offer letter")
                || data.contains("date of joining")) {
            return "OFFER LETTER";
        }

        if (data.contains("degree certificate")
                || data.contains("degree awarded")) {
            return "DEGREE CERTIFICATE";
        }

        if (data.contains("certificate")
                || data.contains("hereby certify")) {
            return "INSTITUTION CERTIFICATE";
        }

        if (data.contains("agreement")
                || data.contains("terms and conditions")) {
            return "AGREEMENT";
        }

        return "UNKNOWN DOCUMENT";
    }
}