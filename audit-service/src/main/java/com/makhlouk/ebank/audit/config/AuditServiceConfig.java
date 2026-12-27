package com.makhlouk.ebank.audit.config;

import com.makhlouk.ebank.common.events.CreditTopicConfig;
import com.makhlouk.ebank.common.security.ResourceServerConfig;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({ResourceServerConfig.class, CreditTopicConfig.class})
public class AuditServiceConfig {
}
