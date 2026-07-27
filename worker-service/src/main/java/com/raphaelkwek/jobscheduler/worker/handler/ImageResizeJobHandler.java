package com.raphaelkwek.jobscheduler.worker.handler;

import com.raphaelkwek.jobscheduler.common.handler.JobHandler;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

@Component
public class ImageResizeJobHandler implements JobHandler {

    @Override
    public String jobType() {
        return "image-resize";
    }

    @Override
    public String execute(String payload) throws Exception {
        ImageResizePayload request = ImageResizePayload.parse(payload);
        BufferedImage original = ImageIO.read(new File(request.inputPath()));
        if (original == null) {
            throw new IllegalArgumentException("Could not read image at " + request.inputPath());
        }

        BufferedImage resized = new BufferedImage(request.width(), request.height(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = resized.createGraphics();
        graphics.drawImage(original, 0, 0, request.width(), request.height(), null);
        graphics.dispose();

        File outputFile = new File(request.outputPath());
        ImageIO.write(resized, "png", outputFile);

        return "{\"outputPath\":\"" + request.outputPath() + "\"}";
    }
}
