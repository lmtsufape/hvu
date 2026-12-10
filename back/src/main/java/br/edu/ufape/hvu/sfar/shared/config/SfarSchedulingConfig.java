package br.edu.ufape.hvu.sfar.shared.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "sfar.scheduler.enabled", havingValue = "true", matchIfMissing = false)
public class SfarSchedulingConfig {
}
