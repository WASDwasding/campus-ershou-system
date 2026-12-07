package com.campus.ershou.book;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;

class ImageQualityTest {

    @Test
    void darkAndFlatPhotosAreRejectedAndALinedPagePasses() throws Exception {
        assertThat(ImageQuality.rejectReason(jpeg(new Color(8, 8, 8), false))).contains("过暗");
        assertThat(ImageQuality.rejectReason(jpeg(Color.WHITE, false))).contains("模糊");
        assertThat(ImageQuality.rejectReason(jpeg(Color.WHITE, true))).isNull();
    }

    private static byte[] jpeg(Color fill, boolean lines) throws Exception {
        BufferedImage image = new BufferedImage(240, 320, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(fill);
        graphics.fillRect(0, 0, 240, 320);
        if (lines) {
            graphics.setColor(Color.BLACK);
            graphics.fillRect(8, 8, 224, 18);
            for (int y = 40; y < 300; y += 8) {
                graphics.drawLine(28, y, 210, y);
            }
        }
        graphics.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", out);
        return out.toByteArray();
    }
}
