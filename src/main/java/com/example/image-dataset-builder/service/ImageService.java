package com.example.veb.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.example.veb.model.Dataset;
import com.example.veb.model.ImageEntity;
import com.example.veb.model.User;
import com.example.veb.repository.ImageRepository;

@Service
@SuppressWarnings("all")
public class ImageService {
    private final ImageRepository imageRepository;

    public ImageService(ImageRepository imageRepository) {
        this.imageRepository = imageRepository;
    }

    public ImageEntity save(ImageEntity image) { return imageRepository.save(image); }
    public List<ImageEntity> findByUser(User user) { return imageRepository.findByUser(user); }
    public List<ImageEntity> findByDataset(Dataset dataset) { return imageRepository.findByDataset(dataset); }
    public Optional<ImageEntity> findById(Long id) { return imageRepository.findById(id); }
    public void delete(ImageEntity image) { imageRepository.delete(image); }
}
