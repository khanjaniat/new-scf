package caspco.ir.scf.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class CaptchaService {

    private static final int CAPTCHA_WIDTH = 200;
    private static final int CAPTCHA_HEIGHT = 80;
    private static final long CAPTCHA_EXPIRY_MINUTES = 5;
    private static final int MIN_VALUE = 1;
    private static final int MAX_ADD_SUBTRACT_VALUE = 20; // For addition/subtraction to keep it simple (max result: 40)
    private static final int MAX_MULTIPLY_VALUE = 10; // For multiplication to keep it simple (max result: 100)

    private final ConcurrentHashMap<String, CaptchaData> captchaStore = new ConcurrentHashMap<>();
    private final Random random = new Random();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    public CaptchaService() {
        // Clean up expired captchas every minute
        scheduler.scheduleAtFixedRate(this::cleanupExpiredCaptchas, 1, 1, TimeUnit.MINUTES);
    }


    public CaptchaResponse generateCaptcha() {
        String captchaId = generateCaptchaId();
        String[] problemData = generateMathProblem();
        String problemText = problemData[0];
        String answer = problemData[1];
        
        // Store captcha with expiration (store the answer as string)
        captchaStore.put(captchaId, new CaptchaData(answer, System.currentTimeMillis()));
        
        // Generate image
        String imageBase64 = generateCaptchaImage(problemText);
        
        log.error("Generated captcha with id: {}, problem: {}, answer: {}", captchaId, problemText, answer);
        
        return new CaptchaResponse(captchaId, imageBase64);
    }


    public boolean validateCaptcha(String captchaId, String userAnswer) {
        if (captchaId == null || userAnswer == null) {
            return false;
        }

        CaptchaData captchaData = captchaStore.remove(captchaId);
        
        if (captchaData == null) {
            log.error("Captcha not found or already used: {}", captchaId);
            return false;
        }

        // Check expiration
        long currentTime = System.currentTimeMillis();
        long expiryTime = captchaData.getCreatedTime() + (CAPTCHA_EXPIRY_MINUTES * 60 * 1000);
        
        if (currentTime > expiryTime) {
            log.error("Captcha expired: {}", captchaId);
            captchaStore.remove(captchaId);
            return false;
        }

        // Validate answer (numeric comparison, trim whitespace)
        try {
            int userAnswerInt = Integer.parseInt(userAnswer.trim());
            int correctAnswer = Integer.parseInt(captchaData.getText());
            boolean isValid = userAnswerInt == correctAnswer;
            
            if (isValid) {
                log.error("Captcha validated successfully: {}", captchaId);
            } else {
                log.error("Captcha validation failed for id: {}, expected: {}, got: {}", captchaId, correctAnswer, userAnswerInt);
            }
            
            return isValid;
        } catch (NumberFormatException e) {
            log.error("Invalid captcha answer format for id: {}, answer: {}", captchaId, userAnswer);
            return false;
        }
    }

    private String generateCaptchaId() {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString((System.currentTimeMillis() + random.nextLong() + "").getBytes())
                .substring(0, 16);
    }


    private String[] generateMathProblem() {
        int operation = random.nextInt(3); // 0 = addition, 1 = subtraction, 2 = multiplication
        int num1, num2, answer;
        String operator;
        
        switch (operation) {
            case 0: // Addition (simple numbers 1-20, max result: 40)
                num1 = random.nextInt(MAX_ADD_SUBTRACT_VALUE - MIN_VALUE + 1) + MIN_VALUE;
                num2 = random.nextInt(MAX_ADD_SUBTRACT_VALUE - MIN_VALUE + 1) + MIN_VALUE;
                answer = num1 + num2;
                operator = "+";
                break;
            case 1: // Subtraction (simple numbers 1-20, ensure result is positive, max result: 19)
                num1 = random.nextInt(MAX_ADD_SUBTRACT_VALUE - MIN_VALUE + 1) + MIN_VALUE;
                num2 = random.nextInt(num1 - MIN_VALUE + 1) + MIN_VALUE;
                answer = num1 - num2;
                operator = "-";
                break;
            case 2: // Multiplication (simple numbers 1-10, max result: 100)
                num1 = random.nextInt(MAX_MULTIPLY_VALUE - MIN_VALUE + 1) + MIN_VALUE;
                num2 = random.nextInt(MAX_MULTIPLY_VALUE - MIN_VALUE + 1) + MIN_VALUE;
                answer = num1 * num2;
                operator = "×";
                break;
            default:
                // Fallback to addition
                num1 = random.nextInt(MAX_ADD_SUBTRACT_VALUE - MIN_VALUE + 1) + MIN_VALUE;
                num2 = random.nextInt(MAX_ADD_SUBTRACT_VALUE - MIN_VALUE + 1) + MIN_VALUE;
                answer = num1 + num2;
                operator = "+";
        }
        
        String problemText = num1 + " " + operator + " " + num2 + " = ?";
        return new String[]{problemText, String.valueOf(answer)};
    }

    private String generateCaptchaImage(String problemText) {
        BufferedImage image = new BufferedImage(CAPTCHA_WIDTH, CAPTCHA_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();

        // Enable anti-aliasing for better text quality
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Fill background with light gray
//        g2d.setColor(Color.LIGHT_GRAY);
        g2d.setColor(new Color(227, 236, 251));
        g2d.fillRect(0, 0, CAPTCHA_WIDTH, CAPTCHA_HEIGHT);

        // Draw random noise lines
        g2d.setColor(Color.GRAY);
        for (int i = 0; i < 3; i++) {
            int x1 = random.nextInt(CAPTCHA_WIDTH);
            int y1 = random.nextInt(CAPTCHA_HEIGHT);
            int x2 = random.nextInt(CAPTCHA_WIDTH);
            int y2 = random.nextInt(CAPTCHA_HEIGHT);
            g2d.drawLine(x1, y1, x2, y2);
        }

        // Draw math problem text
        Font font = new Font("Arial", Font.BOLD, 32);
        g2d.setFont(font);
      //  g2d.setColor(new Color(30, 30, 30));
        g2d.setColor(new Color(70, 120, 220, 255));

        // Center the text
        FontMetrics fm = g2d.getFontMetrics();
        int textWidth = fm.stringWidth(problemText);
        int x = (CAPTCHA_WIDTH - textWidth) / 2;
        int y = (CAPTCHA_HEIGHT + fm.getAscent() - fm.getDescent()) / 2;
        
        g2d.drawString(problemText, x, y);

        g2d.dispose();

        // Convert to base64
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            byte[] imageBytes = baos.toByteArray();
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(imageBytes);
        } catch (IOException e) {
            log.error("Error generating captcha image", e);
            throw new RuntimeException("Failed to generate captcha image", e);
        }
    }

    private void cleanupExpiredCaptchas() {
        long currentTime = System.currentTimeMillis();
        long expiryTime = CAPTCHA_EXPIRY_MINUTES * 60 * 1000;
        
        captchaStore.entrySet().removeIf(entry -> {
            long age = currentTime - entry.getValue().getCreatedTime();
            return age > expiryTime;
        });
    }

    // Inner class to store captcha data
    private static class CaptchaData {
        private final String text;
        private final long createdTime;

        public CaptchaData(String text, long createdTime) {
            this.text = text;
            this.createdTime = createdTime;
        }

        public String getText() {
            return text;
        }

        public long getCreatedTime() {
            return createdTime;
        }
    }

    // Response DTO
    public static class CaptchaResponse {
        private final String captchaId;
        private final String imageBase64;

        public CaptchaResponse(String captchaId, String imageBase64) {
            this.captchaId = captchaId;
            this.imageBase64 = imageBase64;
        }

        public String getCaptchaId() {
            return captchaId;
        }

        public String getImageBase64() {
            return imageBase64;
        }
    }
}

