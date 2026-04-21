package com.capstone.fakenews.controller;

import com.capstone.fakenews.dto.NewsHistoryItemDto;
import com.capstone.fakenews.dto.NewsHistoryPageResponse;
import com.capstone.fakenews.repository.UserRepository;
import com.capstone.fakenews.service.NewsHistoryQueryService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/history")
public class NewsHistoryApiController {

    private final NewsHistoryQueryService newsHistoryQueryService;
    private final UserRepository userRepository;

    public NewsHistoryApiController(NewsHistoryQueryService newsHistoryQueryService, UserRepository userRepository) {
        this.newsHistoryQueryService = newsHistoryQueryService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<NewsHistoryPageResponse> list(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        String email = authentication.getName();
        var user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));
        Page<NewsHistoryItemDto> result = newsHistoryQueryService.listForUser(user, page, size);
        NewsHistoryPageResponse body = new NewsHistoryPageResponse(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isLast()
        );
        return ResponseEntity.ok(body);
    }
}
