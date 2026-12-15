package com.example.multifruitdiseasedetector;

import android.graphics.Bitmap;
import android.graphics.Color;

import java.util.ArrayList;
import java.util.List;

/** Lightweight, deterministic photo checks and visual enhancement. This is not disease recognition. */
final class ImageQualityAnalyzer {
    static final class Report {
        final int brightness;
        final int contrast;
        final int sharpness;
        final String grade;
        final List<String> tips;
        Report(int brightness, int contrast, int sharpness, String grade, List<String> tips) {
            this.brightness = brightness; this.contrast = contrast; this.sharpness = sharpness;
            this.grade = grade; this.tips = tips;
        }
    }

    Report analyze(Bitmap bitmap) {
        if (bitmap == null || bitmap.getWidth() < 3 || bitmap.getHeight() < 3) {
            List<String> tips = new ArrayList<>();
            tips.add("Choose a clear image with the affected area in focus.");
            return new Report(0, 0, 0, "Unable to check image", tips);
        }
        int stepX = Math.max(1, bitmap.getWidth() / 120);
        int stepY = Math.max(1, bitmap.getHeight() / 120);
        long brightnessSum = 0;
        long brightnessSq = 0;
        int count = 0;
        double laplaceSum = 0;
        double laplaceSq = 0;
        int focusCount = 0;

        for (int y = stepY; y < bitmap.getHeight() - stepY; y += stepY) {
            for (int x = stepX; x < bitmap.getWidth() - stepX; x += stepX) {
                int lum = luminance(bitmap.getPixel(x, y));
                brightnessSum += lum;
                brightnessSq += lum * lum;
                count++;
                int laplace = luminance(bitmap.getPixel(x - stepX, y))
                        + luminance(bitmap.getPixel(x + stepX, y))
                        + luminance(bitmap.getPixel(x, y - stepY))
                        + luminance(bitmap.getPixel(x, y + stepY)) - 4 * lum;
                laplaceSum += laplace;
                laplaceSq += (double) laplace * laplace;
                focusCount++;
            }
        }
        int brightness = count == 0 ? 0 : (int) (brightnessSum / count);
        double variance = count == 0 ? 0 : brightnessSq / (double) count - brightness * brightness;
        int contrast = (int) Math.sqrt(Math.max(0, variance));
        double laplaceVariance = focusCount == 0 ? 0
                : laplaceSq / focusCount - Math.pow(laplaceSum / focusCount, 2);
        int sharpness = (int) Math.max(0, Math.min(100, laplaceVariance / 18));

        List<String> tips = new ArrayList<>();
        if (brightness < 72) tips.add("Image is dark. Move to brighter, indirect daylight.");
        if (brightness > 220) tips.add("Image is overexposed. Avoid direct glare and harsh sunlight.");
        if (contrast < 25) tips.add("Move closer so marks and fruit texture are easier to see.");
        if (sharpness < 12) tips.add("Image may be blurry. Hold the phone steady and tap to focus.");
        if (tips.isEmpty()) tips.add("Light and detail look usable. Keep the whole symptom area in frame.");
        String grade = tips.size() == 1 && brightness >= 72 && brightness <= 220 && contrast >= 25 && sharpness >= 12
                ? "Good photo" : tips.size() > 2 ? "Retake recommended" : "Could be clearer";
        return new Report(brightness, contrast, sharpness, grade, tips);
    }

    Bitmap enhance(Bitmap source, Report report) {
        if (source == null) return null;
        Bitmap input = source;
        int max = 1500;
        if (source.getWidth() > max || source.getHeight() > max) {
            float scale = Math.min(max / (float) source.getWidth(), max / (float) source.getHeight());
            input = Bitmap.createScaledBitmap(source, Math.round(source.getWidth() * scale),
                    Math.round(source.getHeight() * scale), true);
        }
        int width = input.getWidth(), height = input.getHeight();
        int[] pixels = new int[width * height];
        input.getPixels(pixels, 0, width, 0, 0, width, height);
        float offset = report == null ? 0 : Math.max(-18, Math.min(38, (128 - report.brightness) * 0.28f));
        float contrast = report == null || report.contrast > 50 ? 1.08f : 1.22f;
        for (int i = 0; i < pixels.length; i++) {
            int color = pixels[i];
            int r = clamp((int) (((Color.red(color) - 128) * contrast) + 128 + offset));
            int g = clamp((int) (((Color.green(color) - 128) * contrast) + 128 + offset));
            int b = clamp((int) (((Color.blue(color) - 128) * contrast) + 128 + offset));
            pixels[i] = Color.argb(Color.alpha(color), r, g, b);
        }
        Bitmap enhanced = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        enhanced.setPixels(pixels, 0, width, 0, 0, width, height);
        if (input != source) input.recycle();
        return enhanced;
    }

    private static int luminance(int color) {
        return (int) (0.2126 * Color.red(color) + 0.7152 * Color.green(color) + 0.0722 * Color.blue(color));
    }
    private static int clamp(int value) { return Math.max(0, Math.min(255, value)); }
}
