package com.gateway.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class CaptchaService {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int WIDTH = 160;
    private static final int HEIGHT = 54;
    private static final int LENGTH = 4;
    private final SecureRandom rng = new SecureRandom();

    public String generateCode() {
        StringBuilder sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(CHARS.charAt(rng.nextInt(CHARS.length())));
        }
        return sb.toString();
    }

    public String generateBase64Image(String code) throws IOException {
        BufferedImage img = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Background
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        // Noise lines
        g.setColor(new Color(220, 220, 220));
        for (int i = 0; i < 6; i++) {
            int x1 = rng.nextInt(WIDTH);
            int y1 = rng.nextInt(HEIGHT);
            int x2 = rng.nextInt(WIDTH);
            int y2 = rng.nextInt(HEIGHT);
            g.drawLine(x1, y1, x2, y2);
        }

        // Draw chars with rotation
        for (int i = 0; i < code.length(); i++) {
            g.setColor(new Color(40 + rng.nextInt(80), 40 + rng.nextInt(80), 120 + rng.nextInt(80)));
            Font font = new Font("Arial", Font.BOLD, 28 + rng.nextInt(8));
            g.setFont(font);

            double angle = (rng.nextDouble() - 0.5) * 0.6;
            int x = 20 + i * 32 + rng.nextInt(6);
            int y = 28 + rng.nextInt(10);

            g.rotate(angle, x, y);
            g.drawString(String.valueOf(code.charAt(i)), x, y);
            g.rotate(-angle, x, y);
        }

        // Noise dots
        for (int i = 0; i < 30; i++) {
            img.setRGB(rng.nextInt(WIDTH), rng.nextInt(HEIGHT),
                new Color(180, 180, 200).getRGB());
        }

        g.dispose();

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(img, "PNG", bos);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(bos.toByteArray());
    }
}
