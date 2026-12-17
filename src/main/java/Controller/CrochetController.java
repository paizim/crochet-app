package com.example.crochet.controller;

import com.example.crochet.service.AiService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Base64;
import java.util.Map;

@RestController
@RequestMapping("/api/crochet")
public class CrochetController {

    private final AiService aiService;

    public CrochetController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/analyze")
    public Map<String, String> analyzePattern(@RequestParam("image") MultipartFile image) throws IOException {
        String base64Image = Base64.getEncoder().encodeToString(image.getBytes());
        String patternDescription = aiService.readCrochetPattern(base64Image);
        String generatedImageUrl = aiService.generatePreviewImage(patternDescription);

        return Map.of(
                "description", patternDescription,
                "previewUrl", generatedImageUrl
        );
    }
}
