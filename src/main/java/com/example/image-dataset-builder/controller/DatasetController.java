package com.example.veb.controller;

import com.example.veb.model.Dataset;
import com.example.veb.model.User;
import com.example.veb.repository.UserRepository;
import com.example.veb.service.DatasetService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/datasets")
public class DatasetController {
    private final DatasetService datasetService;
    private final UserRepository userRepository;

    public DatasetController(DatasetService datasetService, UserRepository userRepository) {
        this.datasetService = datasetService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public String listDatasets(@AuthenticationPrincipal UserDetails ud, Model model) {
        User user = userRepository.findByUsername(ud.getUsername()).orElseThrow();

        model.addAttribute("datasets", datasetService.findAll());
        model.addAttribute("user", user);

        return "dataset-selection";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("dataset", new Dataset());
        return "dataset-create";
    }

    @PostMapping("/create")
        public String createDataset(@AuthenticationPrincipal UserDetails ud,
                                    @ModelAttribute Dataset dataset,
                                    RedirectAttributes redirectAttributes) {
            User user = userRepository.findByUsername(ud.getUsername()).orElseThrow();

            // creator metadata only; dataset is still global
            dataset.setUser(user);

            datasetService.save(dataset);
            redirectAttributes.addFlashAttribute("message", "Dataset created successfully!");

            return "redirect:/datasets";
        }

    @GetMapping("/{id}/edit")
    public String editForm(@AuthenticationPrincipal UserDetails ud,
                           @PathVariable Long id,
                           Model model) {
        User user = userRepository.findByUsername(ud.getUsername()).orElseThrow();
        Dataset dataset = datasetService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid dataset ID"));
        model.addAttribute("dataset", dataset);
        return "dataset-edit";
    }

    @PostMapping("/{id}/edit")
    public String editDataset(@AuthenticationPrincipal UserDetails ud,
                              @PathVariable Long id,
                              @ModelAttribute Dataset dataset,
                              RedirectAttributes redirectAttributes) {
        User user = userRepository.findByUsername(ud.getUsername()).orElseThrow();
        Dataset existingDataset = datasetService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid dataset ID"));
        
        existingDataset.setName(dataset.getName());
        existingDataset.setDescription(dataset.getDescription());
        datasetService.update(existingDataset);
        
        redirectAttributes.addFlashAttribute("message", "Dataset updated successfully!");
        return "redirect:/datasets";
    }

    @PostMapping("/{id}/delete")
    public String deleteDataset(@AuthenticationPrincipal UserDetails ud,
                                @PathVariable Long id,
                                RedirectAttributes redirectAttributes) {
        User user = userRepository.findByUsername(ud.getUsername()).orElseThrow();
        Dataset dataset = datasetService.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid dataset ID"));
        
        datasetService.delete(dataset);
        redirectAttributes.addFlashAttribute("message", "Dataset deleted successfully!");
        return "redirect:/datasets";
    }
}
