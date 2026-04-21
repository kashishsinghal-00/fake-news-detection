package com.capstone.fakenews.service;

import com.capstone.fakenews.dto.NewsCheckRequest;
import com.capstone.fakenews.dto.NewsCheckResponse;

public interface NewsCheckService {
    NewsCheckResponse checkNews(NewsCheckRequest request);
}
