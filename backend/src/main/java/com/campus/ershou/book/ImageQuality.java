package com.campus.ershou.book;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

public final class ImageQuality {

    private ImageQuality() {
    }

    public static String rejectReason(byte[] jpeg) {
        if (jpeg == null || jpeg.length == 0) {
            return "照片无法读取，请重拍";
        }
        BufferedImage image;
        try {
            image = ImageIO.read(new ByteArrayInputStream(jpeg));
        } catch (IOException ex) {
            return "照片无法读取，请重拍";
        }
        if (image == null || image.getWidth() < 8 || image.getHeight() < 8) {
            return "照片不清晰，请重拍";
        }
        long lumSum = 0;
        int pixels = 0;
        int edges = 0;
        int strong = 0;
        int step = Math.max(1, Math.min(image.getWidth(), image.getHeight()) / 80);
        for (int y = 0; y < image.getHeight(); y += step) {
            for (int x = 0; x < image.getWidth(); x += step) {
                int lum = luminance(image.getRGB(x, y));
                lumSum += lum;
                pixels++;
                if (x + step < image.getWidth()) {
                    int diff = Math.abs(lum - luminance(image.getRGB(x + step, y)));
                    edges++;
                    if (diff >= 18) {
                        strong++;
                    }
                }
                if (y + step < image.getHeight()) {
                    int diff = Math.abs(lum - luminance(image.getRGB(x, y + step)));
                    edges++;
                    if (diff >= 18) {
                        strong++;
                    }
                }
            }
        }
        if (pixels == 0 || edges == 0) {
            return "照片无法读取，请重拍";
        }
        if (lumSum / pixels < 40) {
            return "照片过暗，请在更亮的地方重拍";
        }
        if (strong * 1000L / edges < 4) {
            return "照片模糊，请重拍";
        }
        return null;
    }

    private static int luminance(int rgb) {
        int red = (rgb >> 16) & 0xff;
        int green = (rgb >> 8) & 0xff;
        int blue = rgb & 0xff;
        return (red * 30 + green * 59 + blue * 11) / 100;
    }
}
