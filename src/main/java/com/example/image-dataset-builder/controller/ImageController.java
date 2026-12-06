package com.example.veb.controller;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.veb.model.Annotation;
import com.example.veb.model.Dataset;
import com.example.veb.model.ImageEntity;
import com.example.veb.model.User;
import com.example.veb.repository.UserRepository;
import com.example.veb.service.AnnotationService;
import com.example.veb.service.DatasetService;
import com.example.veb.service.FileStorageService;
import com.example.veb.service.ImageService;

@Controller
public class ImageController {
    private final FileStorageService storageService;
    private final ImageService imageService;
    private final UserRepository userRepository;
    private final AnnotationService annotationService;
    private final DatasetService datasetService;

    public ImageController(FileStorageService storageService, ImageService imageService, UserRepository userRepository, AnnotationService annotationService, DatasetService datasetService) {
        this.storageService = storageService;
        this.imageService = imageService;
        this.userRepository = userRepository;
        this.annotationService = annotationService;
        this.datasetService = datasetService;
    }

    @GetMapping("/upload/{datasetId}")
    public String uploadForm(@PathVariable Long datasetId, Model model, @AuthenticationPrincipal UserDetails ud) {
        User user = userRepository.findByUsername(ud.getUsername()).orElseThrow();
        Dataset dataset = datasetService.findById(datasetId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid dataset ID"));
        model.addAttribute("dataset", dataset);
        return "upload";
    }

    @SuppressWarnings("all")
    @PostMapping("/upload/{datasetId}")
    public String handleUpload(@PathVariable Long datasetId,
                               @RequestParam("file") MultipartFile file,
                               @AuthenticationPrincipal UserDetails ud,
                               RedirectAttributes redirectAttributes) throws IOException {
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String lower = original.toLowerCase();

        User user = userRepository.findByUsername(ud.getUsername()).orElseThrow();
        Dataset dataset = datasetService.findById(datasetId).orElseThrow(() -> new IllegalArgumentException("Invalid dataset ID"));

        // Handle zip archive
        if (lower.endsWith(".zip")) {
            try (java.util.zip.ZipInputStream zis = new java.util.zip.ZipInputStream(file.getInputStream())) {
                java.util.zip.ZipEntry entry;
                boolean any = false;
                while ((entry = zis.getNextEntry()) != null) {
                    if (!entry.isDirectory()) {
                        String name = entry.getName();
                        String lname = name.toLowerCase();
                        if (lname.endsWith(".jpg") || lname.endsWith(".jpeg") || lname.endsWith(".png")) {
                            // store this entry as a file
                            String storedPath = storageService.storeStream(zis, name);
                            ImageEntity img = new ImageEntity();
                            img.setFileName(java.nio.file.Paths.get(name).getFileName().toString());
                            img.setFilePath(storedPath);
                            img.setUploadDate(LocalDateTime.now());
                            img.setUser(user);
                            img.setDataset(dataset);
                            imageService.save(img);
                            any = true;
                        }
                    }
                    zis.closeEntry();
                }
                if (!any) {
                    redirectAttributes.addFlashAttribute("error", "No image files found in ZIP.");
                    return "redirect:/upload/" + datasetId;
                }
            } catch (java.util.zip.ZipException ex) {
                redirectAttributes.addFlashAttribute("error", "Invalid ZIP file.");
                return "redirect:/upload/" + datasetId;
            } catch (IOException ex) {
                redirectAttributes.addFlashAttribute("error", "Error processing ZIP file.");
                return "redirect:/upload/" + datasetId;
            }
            return "redirect:/dashboard/" + datasetId;
        }

        // Single image handling (existing behavior)
        String path = storageService.storeFile(file);
        ImageEntity img = new ImageEntity();
        img.setFileName(file.getOriginalFilename());
        img.setFilePath(path);
        img.setUploadDate(LocalDateTime.now());
        img.setUser(user);
        img.setDataset(dataset);
        imageService.save(img);
        return "redirect:/dashboard/" + datasetId;
    }

    @GetMapping("/image/{id}")
    public String imageDetails(@PathVariable Long id, Model model, @AuthenticationPrincipal UserDetails ud) {
        ImageEntity img = imageService.findById(id).orElseThrow();
        // ensure ownership
        if (!img.getUser().getUsername().equals(ud.getUsername())) return "redirect:/datasets";
        model.addAttribute("image", img);
        model.addAttribute("dataset", img.getDataset());
        if (img.getAnnotation() == null) model.addAttribute("annotation", new Annotation());
        else model.addAttribute("annotation", img.getAnnotation());
        return "image";
    }

    @PostMapping("/image/{id}/delete")
    public String deleteImage(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Optional<ImageEntity> imgOpt = imageService.findById(id);
        if (imgOpt.isEmpty()) {
            return "redirect:/datasets";
        }
        ImageEntity img = imgOpt.get();
        if (!img.getUser().getUsername().equals(userDetails.getUsername())) {
            return "redirect:/datasets";
        }
        Long datasetId = img.getDataset().getId();
        // delete file from filesystem
        try {
            storageService.deleteFile(img.getFilePath());
        } catch (Exception e) {
            // ignore filesystem delete errors for now
        }
        // delete DB record (will cascade to annotation if mapping configured)
        imageService.delete(img);
        return "redirect:/dashboard/" + datasetId;
    }

    @PostMapping("/image/{id}/annotate")
    public String annotate(@PathVariable Long id, @ModelAttribute Annotation annotation, @AuthenticationPrincipal UserDetails ud) {
        ImageEntity img = imageService.findById(id).orElseThrow();
        if (!img.getUser().getUsername().equals(ud.getUsername())) return "redirect:/datasets";

        Annotation existing = img.getAnnotation();
        Annotation saved;
        if (existing != null) {
            existing.setShortDescription(annotation.getShortDescription());
            existing.setLongDescription(annotation.getLongDescription());
            existing.setTags(annotation.getTags());
            existing.setBboxX(annotation.getBboxX());
            existing.setBboxY(annotation.getBboxY());
            existing.setBboxWidth(annotation.getBboxWidth());
            existing.setBboxHeight(annotation.getBboxHeight());
            saved = annotationService.save(existing);
        } else {
            annotation.setImage(img);
            saved = annotationService.save(annotation);
        }

        img.setAnnotation(saved);
        imageService.save(img);
        // After successful save, redirect user to their dashboard
        return "redirect:/dashboard/" + img.getDataset().getId();
    }

    @GetMapping("/file/{id}")
    public ResponseEntity<Resource> serveFile(@PathVariable Long id) throws MalformedURLException {
        ImageEntity img = imageService.findById(id).orElseThrow();
        Path path = Path.of(img.getFilePath());
        UrlResource resource = new UrlResource(path.toUri());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + img.getFileName() + "\"")
                .body(resource);
    }
}
