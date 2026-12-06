package com.example.veb.service;

import com.example.veb.model.Dataset;
import com.example.veb.model.User;
import com.example.veb.repository.DatasetRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class DatasetService {
    private final DatasetRepository datasetRepository;

    public DatasetService(DatasetRepository datasetRepository) {
        this.datasetRepository = datasetRepository;
    }

    public Dataset save(Dataset dataset) {
        return datasetRepository.save(dataset);
    }

    public Dataset create(String name, User user) {
        Dataset dataset = new Dataset(name, user);
        return datasetRepository.save(dataset);
    }

    // public List<Dataset> findByUser(User user) {
    //     return datasetRepository.findByUser(user);
    // }

    public List<Dataset> findAll() {
        return datasetRepository.findAllByOrderByCreatedDateDesc();
    }

    public Optional<Dataset> findById(Long id) {
            return datasetRepository.findById(id);
    }

    // public Optional<Dataset> findByIdAndUser(Long id, User user) {
    //     return datasetRepository.findByIdAndUser(id, user);
    // }

    public void delete(Dataset dataset) {
        datasetRepository.delete(dataset);
    }

    public void deleteById(Long id) {
        datasetRepository.deleteById(id);
    }

    public Dataset update(Dataset dataset) {
        return datasetRepository.save(dataset);
    }
}
