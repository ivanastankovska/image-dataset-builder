package com.example.veb.repository;

import com.example.veb.model.Dataset;
import com.example.veb.model.ImageEntity;
import com.example.veb.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ImageRepository extends JpaRepository<ImageEntity, Long> {
    List<ImageEntity> findByUser(User user);
    List<ImageEntity> findByDataset(Dataset dataset);
    List<ImageEntity> findByDatasetId(Long datasetId);
}
