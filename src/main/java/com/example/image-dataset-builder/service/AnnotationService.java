package com.example.veb.service;

import org.springframework.stereotype.Service;

import com.example.veb.model.Annotation;
import com.example.veb.repository.AnnotationRepository;

@Service
@SuppressWarnings("all")
public class AnnotationService {
    private final AnnotationRepository annotationRepository;

    public AnnotationService(AnnotationRepository annotationRepository) {
        this.annotationRepository = annotationRepository;
    }

    public Annotation save(Annotation a) { return annotationRepository.save(a); }
}
