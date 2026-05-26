package com.gateway.service;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class TotpService {

    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int SECRET_BYTES = 20;
    private static final int DIGITS = 6;
    private static final int PERIOD = 30;

    public String generateSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        new SecureRandom().nextBytes(bytes);
        return base32Encode(bytes);
    }

    public String generateQrCodeUrl(String secret, String username, String issuer) {
        String label = issuer + ":" + username;
        return "otpauth://totp/" + urlEncode(label) + "?secret=" + secret
                + "&issuer=" + urlEncode(issuer) + "&algorithm=SHA1&digits=6&period=30";
    }

    public boolean verifyCode(String secret, String code) {
        if (secret == null || secret.isBlank()) return false;
        try {
            byte[] key = base32Decode(secret);
            long counter = System.currentTimeMillis() / 1000 / PERIOD;
            // Check current and adjacent windows for clock drift
            for (long i = counter - 1; i <= counter + 1; i++) {
                if (code.equals(generateTotp(key, i))) {
                    return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    private String generateTotp(byte[] key, long counter) {
        try {
            byte[] counterBytes = new byte[8];
            for (int i = 7; i >= 0; i--) {
                counterBytes[i] = (byte) (counter & 0xff);
                counter >>= 8;
            }

            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(counterBytes);

            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ((hash[offset] & 0x7f) << 24)
                    | ((hash[offset + 1] & 0xff) << 16)
                    | ((hash[offset + 2] & 0xff) << 8)
                    | (hash[offset + 3] & 0xff);

            int otp = binary % (int) Math.pow(10, DIGITS);
            return String.format("%0" + DIGITS + "d", otp);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String base32Encode(byte[] data) {
        StringBuilder sb = new StringBuilder();
        int buffer = 0;
        int bitsInBuffer = 0;

        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xff);
            bitsInBuffer += 8;
            while (bitsInBuffer >= 5) {
                int index = (buffer >> (bitsInBuffer - 5)) & 0x1f;
                sb.append(BASE32.charAt(index));
                bitsInBuffer -= 5;
            }
        }
        if (bitsInBuffer > 0) {
            sb.append(BASE32.charAt((buffer << (5 - bitsInBuffer)) & 0x1f));
        }
        // Pad to multiple of 8
        while (sb.length() % 8 != 0) {
            sb.append('=');
        }
        return sb.toString();
    }

    private byte[] base32Decode(String base32) {
        base32 = base32.replaceAll("=", "").toUpperCase();
        byte[] result = new byte[base32.length() * 5 / 8];
        int buffer = 0;
        int bitsInBuffer = 0;
        int index = 0;

        for (char c : base32.toCharArray()) {
            int val = BASE32.indexOf(c);
            if (val < 0) continue;
            buffer = (buffer << 5) | val;
            bitsInBuffer += 5;
            if (bitsInBuffer >= 8) {
                result[index++] = (byte) (buffer >> (bitsInBuffer - 8));
                bitsInBuffer -= 8;
            }
        }
        if (index < result.length) {
            byte[] trimmed = new byte[index];
            System.arraycopy(result, 0, trimmed, 0, index);
            return trimmed;
        }
        return result;
    }

    private String urlEncode(String s) {
        return java.net.URLEncoder.encode(s, java.nio.charset.StandardCharsets.UTF_8)
                .replace("+", "%20");
    }
}
