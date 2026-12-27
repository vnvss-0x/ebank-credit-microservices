package com.makhlouk.ebank.notification.config;

import com.makhlouk.ebank.common.events.CreditTopicConfig;
import com.makhlouk.ebank.common.security.ResourceServerConfig;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import({ResourceServerConfig.class, CreditTopicConfig.class})
public class NotificationServiceConfig {
}
