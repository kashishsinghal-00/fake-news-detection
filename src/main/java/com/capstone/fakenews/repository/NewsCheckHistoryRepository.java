package com.capstone.fakenews.repository;

import com.capstone.fakenews.entity.NewsCheckHistory;
import com.capstone.fakenews.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NewsCheckHistoryRepository extends JpaRepository<NewsCheckHistory, Long> {

    Page<NewsCheckHistory> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
}
