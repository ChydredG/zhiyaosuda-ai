package com.medicine.cloud.catalog.controller;

import com.medicine.cloud.catalog.service.ReviewedReferences;
import com.medicine.cloud.contract.catalog.ReviewedChapter;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class InternalReferenceController {
    private final ReviewedReferences references;

    public InternalReferenceController(ReviewedReferences references) {
        this.references = references;
    }

    @PostMapping("/internal/catalog/ai/references")
    public List<ReviewedChapter> read(@RequestBody List<ReviewedChapter.Query> queries) {
        return references.read(queries);
    }
}
