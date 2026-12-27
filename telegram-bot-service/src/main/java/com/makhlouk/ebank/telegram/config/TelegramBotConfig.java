package com.makhlouk.ebank.telegram.config;

import com.makhlouk.ebank.common.security.ResourceServerConfig;
import com.makhlouk.ebank.telegram.chat.CreditLimits;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@EnableConfigurationProperties(CreditLimits.class)
@Import(ResourceServerConfig.class)
public class TelegramBotConfig {
}
