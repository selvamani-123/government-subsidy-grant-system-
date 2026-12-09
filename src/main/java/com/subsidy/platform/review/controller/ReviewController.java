package com.subsidy.platform.review.controller;

import com.subsidy.platform.review.dto.CreateReviewRequest;
import com.subsidy.platform.review.dto.ReviewResponse;
import com.subsidy.platform.review.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @PostMapping("/{id}/review")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse decide(@PathVariable Long id, @Valid @RequestBody CreateReviewRequest request) {
        return service.decide(id, request);
    }

    @GetMapping("/{id}/reviews")
    public List<ReviewResponse> decisions(@PathVariable Long id) {
        return service.decisions(id);
    }
}