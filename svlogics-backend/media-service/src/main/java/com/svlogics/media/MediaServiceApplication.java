package com.svlogics.media;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@SpringBootApplication
@EnableDiscoveryClient
public class MediaServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(MediaServiceApplication.class, args);
    }
}

/**
 * Media Service stub — Phase 2 will implement real S3/CDN URL generation
 * with signed URLs and enrollment validation.
 */
@RestController
@RequestMapping("/api/v1/media")
@Tag(name = "Media", description = "Media asset URL resolution (stub in Phase 1)")
class MediaController {

    @GetMapping("/{assetId}/url")
    @Operation(summary = "[STUB] Get streaming URL for a media asset")
    public ResponseEntity<Map<String, String>> getMediaUrl(@PathVariable UUID assetId) {
        // Phase 1 stub: return a placeholder URL
        // Phase 2: validate enrollment, generate signed S3/CloudFront URL
        return ResponseEntity.ok(Map.of(
                "assetId", assetId.toString(),
                "url", "https://sample-videos.com/video321/mp4/720/big_buck_bunny_720p_1mb.mp4",
                "note", "STUB: Real signed CDN URL coming in Phase 2"
        ));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "media-service", "phase", "1-stub"));
    }
}
