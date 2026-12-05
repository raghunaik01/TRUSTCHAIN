package com.noideabro.trustchain;

import android.content.Context;
import android.net.Uri;

import java.io.InputStream;
import java.security.MessageDigest;

public class Sha256Util {

    // Calculate SHA-256 from PDF or image bytes
    public static String calculateHash(byte[] fileBytes)
            throws Exception {

        MessageDigest digest =
                MessageDigest.getInstance("SHA-256");

        byte[] hashBytes = digest.digest(fileBytes);

        return toHexString(hashBytes);
    }

    // Calculate SHA-256 directly from a selected file
    public static String calculateHash(
            Context context,
            Uri fileUri
    ) throws Exception {

        MessageDigest digest =
                MessageDigest.getInstance("SHA-256");

        try (InputStream inputStream =
                     context.getContentResolver()
                             .openInputStream(fileUri)) {

            if (inputStream == null) {
                throw new Exception("Unable to read file");
            }

            byte[] buffer = new byte[8192];
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }

        return toHexString(digest.digest());
    }

    // Convert bytes into hexadecimal text
    private static String toHexString(byte[] bytes) {

        StringBuilder result = new StringBuilder();

        for (byte b : bytes) {
            result.append(
                    String.format("%02x", b & 0xff)
            );
        }

        return result.toString();
    }
}