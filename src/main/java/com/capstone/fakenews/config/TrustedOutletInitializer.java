package com.capstone.fakenews.config;

import com.capstone.fakenews.repository.TrustedNewsOutletRepository;
import com.capstone.fakenews.util.TrustedSourceRegistry;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds popular news outlets when the table is empty, then loads the trusted-domain cache.
 */
@Component
@Order(0)
public class TrustedOutletInitializer implements ApplicationRunner {

    private final TrustedNewsOutletRepository outletRepository;
    private final TrustedSourceRegistry trustedSourceRegistry;

    public TrustedOutletInitializer(
            TrustedNewsOutletRepository outletRepository,
            TrustedSourceRegistry trustedSourceRegistry
    ) {
        this.outletRepository = outletRepository;
        this.trustedSourceRegistry = trustedSourceRegistry;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Keep DB list in sync with bundled global trusted sources (additive).
        for (var outlet : TrustedOutletSeedData.asEntities()) {
            if (!outletRepository.existsByDomainIgnoreCase(outlet.getDomain())) {
                outletRepository.save(outlet);
            }
        }
        trustedSourceRegistry.reload();
    }
}
