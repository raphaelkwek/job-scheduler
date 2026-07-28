package com.raphaelkwek.jobscheduler.worker.handler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class ImageResizeJobHandlerTest {

    @Test
    void resizesImageToRequestedDimensions(@TempDir Path tempDir) throws Exception {
        Path inputPath = tempDir.resolve("input.png");
        Path outputPath = tempDir.resolve("output.png");
        BufferedImage source = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(source, "png", new File(inputPath.toString()));

        String payload = "{\"inputPath\":\"" + inputPath + "\",\"outputPath\":\"" + outputPath
                + "\",\"width\":64,\"height\":64}";

        ImageResizeJobHandler handler = new ImageResizeJobHandler();
        String result = handler.execute(payload);

        BufferedImage resized = ImageIO.read(new File(outputPath.toString()));
        assertThat(resized.getWidth()).isEqualTo(64);
        assertThat(resized.getHeight()).isEqualTo(64);
        assertThat(result).contains(outputPath.toString());
    }
}
