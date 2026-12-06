package com.example.veb.controller;

import com.example.veb.model.Dataset;
import com.example.veb.model.User;
import com.example.veb.repository.UserRepository;
import com.example.veb.service.DatasetService;
import com.example.veb.service.ImageService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class DashboardController {
    private final UserRepository userRepository;
    private final ImageService imageService;
    private final DatasetService datasetService;

    public DashboardController(UserRepository userRepository, ImageService imageService, DatasetService datasetService) {
        this.userRepository = userRepository;
        this.imageService = imageService;
        this.datasetService = datasetService;
    }

    @GetMapping("/dashboard/{datasetId}")
    public String dashboard(@AuthenticationPrincipal UserDetails ud,
                            @PathVariable Long datasetId,
                            Model model) {
        User user = userRepository.findByUsername(ud.getUsername()).orElseThrow();
        Dataset dataset = datasetService.findById(datasetId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid dataset ID"));
        
        model.addAttribute("images", imageService.findByDataset(dataset));
        model.addAttribute("dataset", dataset);
        model.addAttribute("user", user);
        return "dashboard";
    }
}

