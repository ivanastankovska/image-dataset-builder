package com.example.veb.controller;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.veb.model.Annotation;
import com.example.veb.model.ImageEntity;
import com.example.veb.repository.ImageRepository;
import com.example.veb.service.OpenAiService;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api")
public class ApiController {

    private static final Logger log = LoggerFactory.getLogger(ApiController.class);

    private final ImageRepository imageRepository;
    private final OpenAiService openAiService;

    public ApiController(ImageRepository imageRepository, OpenAiService openAiService) {
        this.imageRepository = imageRepository;
        this.openAiService = openAiService;
    }

    private List<Map<String, Object>> buildExport(List<ImageEntity> images) {
        List<Map<String, Object>> out = new ArrayList<>();

        for (ImageEntity img : images) {
            Map<String, Object> m = new HashMap<>();
            m.put("image", img.getFileName());

            Annotation a = img.getAnnotation();
            if (a != null) {
                m.put("shortDescription", a.getShortDescription());
                m.put("longDescription", a.getLongDescription());

                String[] tags = a.getTags() == null ? new String[0] : a.getTags().split("\\s*,\\s*");
                m.put("tags", tags);

                Map<String, Object> bbox = new HashMap<>();
                bbox.put("x", a.getBboxX());
                bbox.put("y", a.getBboxY());
                bbox.put("width", a.getBboxWidth());
                bbox.put("height", a.getBboxHeight());
                m.put("boundingBox", bbox);
            }

            out.add(m);
        }

        return out;
    }

    @GetMapping("/export")
    public ResponseEntity<List<Map<String, Object>>> export() {
        List<ImageEntity> images = imageRepository.findAll();
        List<Map<String,Object>> out = new ArrayList<>();

        for (ImageEntity img : images) {
            Map<String,Object> m = new HashMap<>();
            m.put("image", img.getFileName());

            Annotation a = img.getAnnotation();
            if (a != null) {
                m.put("shortDescription", a.getShortDescription());
                m.put("longDescription", a.getLongDescription());

                String[] tags = a.getTags() == null ? new String[0] : a.getTags().split("\\s*,\\s*");
                m.put("tags", tags);

                Map<String,Object> bbox = new HashMap<>();
                bbox.put("x", a.getBboxX());
                bbox.put("y", a.getBboxY());
                bbox.put("width", a.getBboxWidth());
                bbox.put("height", a.getBboxHeight());
                m.put("boundingBox", bbox);
            }

            out.add(m);
        }

        return ResponseEntity.ok(out);
    }

    @GetMapping("/datasets/{datasetId}/export")
        public ResponseEntity<List<Map<String, Object>>> exportDataset(@PathVariable Long datasetId) {
        List<ImageEntity> images = imageRepository.findByDatasetId(datasetId);
        List<Map<String, Object>> out = buildExport(images);
        return ResponseEntity.ok(out);
    }

    @GetMapping("/datasets/{datasetId}/export-zip")
        public ResponseEntity<byte[]> exportDatasetZip(@PathVariable Long datasetId) {
            try {
                List<ImageEntity> images = imageRepository.findByDatasetId(datasetId);
                List<Map<String, Object>> meta = buildExport(images);
                ObjectMapper mapper = new ObjectMapper();

                ByteArrayOutputStream baos = new ByteArrayOutputStream();

                try (ZipOutputStream zos = new ZipOutputStream(baos)) {
                    for (ImageEntity img : images) {
                        try {
                            if (img.getFilePath() != null) {
                                Path p = Path.of(img.getFilePath());

                                if (Files.exists(p)) {
                                    ZipEntry entry = new ZipEntry(img.getFileName());
                                    zos.putNextEntry(entry);
                                    Files.copy(p, zos);
                                    zos.closeEntry();
                                }
                            }
                        } catch (Exception ex) {
                            // skip missing or unreadable files
                        }
                    }

                    byte[] json = mapper.writeValueAsBytes(meta);
                    ZipEntry metaEntry = new ZipEntry("annotations.json");
                    zos.putNextEntry(metaEntry);
                    zos.write(json);
                    zos.closeEntry();
                }

                byte[] zipBytes = baos.toByteArray();

                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
                headers.setContentLength(zipBytes.length);
                headers.setContentDispositionFormData(
                        "attachment",
                        "dataset-" + datasetId + ".zip"
                );

                return new ResponseEntity<>(zipBytes, headers, HttpStatus.OK);

            } catch (IOException e) {
                return ResponseEntity
                        .status(500)
                        .body(("Error creating ZIP: " + e.getMessage()).getBytes());
            }
    }

    @SuppressWarnings("all")
    @GetMapping("/export-zip")
    public ResponseEntity<byte[]> exportZip() {
        try {
            List<ImageEntity> images = imageRepository.findAll();
            List<Map<String, Object>> meta = new ArrayList<>();
            ObjectMapper mapper = new ObjectMapper();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (ZipOutputStream zos = new ZipOutputStream(baos)) {
                for (ImageEntity img : images) {
                    Map<String,Object> m = new HashMap<>();
                    m.put("image", img.getFileName());

                    if (img.getAnnotation() != null) {
                        Annotation a = img.getAnnotation();
                        m.put("shortDescription", a.getShortDescription());
                        m.put("longDescription", a.getLongDescription());
                        String[] tags = a.getTags() == null ? new String[0] : a.getTags().split("\\s*,\\s*");
                        m.put("tags", tags);
                        Map<String,Object> bbox = new HashMap<>();
                        bbox.put("x", a.getBboxX());
                        bbox.put("y", a.getBboxY());
                        bbox.put("width", a.getBboxWidth());
                        bbox.put("height", a.getBboxHeight());
                        m.put("boundingBox", bbox);
                    }

                    meta.add(m);

                    // add image file to zip
                    try {
                        if (img.getFilePath() != null) {
                            Path p = Path.of(img.getFilePath());
                            if (Files.exists(p)) {
                                String entryName = img.getFileName();
                                ZipEntry entry = new ZipEntry(entryName);
                                zos.putNextEntry(entry);
                                Files.copy(p, zos);
                                zos.closeEntry();
                            }
                        }
                    } catch (Exception ex) {
                        // skip missing or unreadable files
                    }
                }

                // add metadata JSON
                byte[] json = mapper.writeValueAsBytes(meta);
                ZipEntry metaEntry = new ZipEntry("annotations.json");
                zos.putNextEntry(metaEntry);
                zos.write(json);
                zos.closeEntry();
            }

            byte[] zipBytes = baos.toByteArray();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentLength(zipBytes.length);
            headers.setContentDispositionFormData("attachment", "dataset.zip");

            return new ResponseEntity<>(zipBytes, headers, HttpStatus.OK);

        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(("Error creating ZIP: " + e.getMessage()).getBytes());
        }
    }

    @SuppressWarnings("all")
    @PostMapping("/generate-long-description/{imageId}")
    public ResponseEntity<Map<String, String>> generateLongDescription(
            @PathVariable Long imageId,
            @RequestBody Map<String, String> body
    ) {
        try {
            ImageEntity image = imageRepository.findById(imageId).orElseThrow();

            String shortDescription = body.getOrDefault("shortDescription", "");
            String tags = body.getOrDefault("tags", "");

            String longDescription = openAiService.generateLongDescription(
                    image.getFilePath(),
                    shortDescription,
                    tags
            );

            return ResponseEntity.ok(Map.of("longDescription", longDescription));

        } catch (Exception e) {
            log.error("Failed to generate long description for image {}", imageId, e);
            String errorMessage = e.getMessage() != null ? e.getMessage() : "Failed to generate long description. Check server logs.";
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Unable to generate description: " + errorMessage));
        }
    }
}