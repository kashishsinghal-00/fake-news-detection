package com.capstone.fakenews.service;

import com.capstone.fakenews.dto.NewsHistoryItemDto;
import com.capstone.fakenews.entity.NewsCheckHistory;
import com.capstone.fakenews.entity.User;
import com.capstone.fakenews.repository.NewsCheckHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NewsHistoryQueryService {

    private final NewsCheckHistoryRepository historyRepository;

    public NewsHistoryQueryService(NewsCheckHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @Transactional(readOnly = true)
    public Page<NewsHistoryItemDto> listForUser(User user, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        int safePage = Math.max(page, 0);
        Page<NewsCheckHistory> rows = historyRepository.findByUserOrderByCreatedAtDesc(
                user,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return rows.map(this::toDto);
    }

    private NewsHistoryItemDto toDto(NewsCheckHistory row) {
        return new NewsHistoryItemDto(
                row.getId(),
                row.getNewsText(),
                row.getStatus(),
                row.getConfidence(),
                row.getProbabilityReal(),
                row.getClaimedSourceUrl(),
                row.getCreatedAt(),
                row.getMatchedSourcesJson()
        );
    }
}
