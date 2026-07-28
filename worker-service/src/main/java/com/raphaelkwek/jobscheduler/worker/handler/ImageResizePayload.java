package com.raphaelkwek.jobscheduler.worker.handler;

import com.fasterxml.jackson.databind.ObjectMapper;

public record ImageResizePayload(String inputPath, String outputPath, int width, int height) {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static ImageResizePayload parse(String json) throws Exception {
        return MAPPER.readValue(json, ImageResizePayload.class);
    }
}
