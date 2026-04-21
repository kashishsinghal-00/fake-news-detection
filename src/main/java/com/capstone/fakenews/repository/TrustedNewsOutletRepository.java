package com.capstone.fakenews.repository;

import com.capstone.fakenews.entity.TrustedNewsOutlet;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrustedNewsOutletRepository extends JpaRepository<TrustedNewsOutlet, Long> {
    boolean existsByDomainIgnoreCase(String domain);
}
