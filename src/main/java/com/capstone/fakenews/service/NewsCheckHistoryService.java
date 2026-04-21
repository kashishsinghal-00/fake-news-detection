package com.capstone.fakenews.service;

import com.capstone.fakenews.dto.NewsCheckRequest;
import com.capstone.fakenews.dto.NewsCheckResponse;
import com.capstone.fakenews.entity.NewsCheckHistory;
import com.capstone.fakenews.entity.User;
import com.capstone.fakenews.repository.NewsCheckHistoryRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NewsCheckHistoryService {

    private final NewsCheckHistoryRepository historyRepository;
    private final ObjectMapper objectMapper;

    public NewsCheckHistoryService(NewsCheckHistoryRepository historyRepository, ObjectMapper objectMapper) {
        this.historyRepository = historyRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void save(User user, NewsCheckRequest request, NewsCheckResponse response) {
        NewsCheckHistory row = new NewsCheckHistory();
        row.setUser(user);
        row.setNewsText(request.newsText());
        row.setStatus(response.status());
        row.setConfidence(response.confidence());
        row.setProbabilityReal(response.probabilityReal());
        try {
            row.setMatchedSourcesJson(objectMapper.writeValueAsString(response));
        } catch (JsonProcessingException e) {
            row.setMatchedSourcesJson("[]");
        }
        historyRepository.save(row);
    }
}
