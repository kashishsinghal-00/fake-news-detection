package com.capstone.fakenews.controller;

import com.capstone.fakenews.dto.NewsCheckRequest;
import com.capstone.fakenews.dto.NewsCheckResponse;
import com.capstone.fakenews.repository.UserRepository;
import com.capstone.fakenews.service.NewsCheckHistoryService;
import com.capstone.fakenews.service.NewsCheckService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/check-news")
public class NewsCheckApiController {

    private final NewsCheckService newsCheckService;
    private final NewsCheckHistoryService historyService;
    private final UserRepository userRepository;

    public NewsCheckApiController(
            NewsCheckService newsCheckService,
            NewsCheckHistoryService historyService,
            UserRepository userRepository
    ) {
        this.newsCheckService = newsCheckService;
        this.historyService = historyService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<NewsCheckResponse> checkNews(
            Authentication authentication,
            @Valid @RequestBody NewsCheckRequest request
    ) {
        String email = authentication.getName();
        var user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));
        NewsCheckResponse response = newsCheckService.checkNews(request);
        historyService.save(user, request, response);
        return ResponseEntity.ok(response);
    }
}
