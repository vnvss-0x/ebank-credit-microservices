package com.makhlouk.ebank.credit.config;

import com.makhlouk.ebank.common.events.CreditTopicConfig;
import com.makhlouk.ebank.common.security.KeycloakJwtConverter;
import com.makhlouk.ebank.common.security.ResourceServerConfig;
import com.makhlouk.ebank.credit.mcp.CreditTools;
import com.makhlouk.ebank.credit.service.CreditRules;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(CreditRules.class)
@Import({ResourceServerConfig.class, CreditTopicConfig.class})
public class CreditServiceConfig {

    /** Les outils MCP sont reserves au compte de service du chatbot : un client ne peut pas les appeler. */
    @Bean
    @Order(1)
    SecurityFilterChain mcpSecurity(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/mcp/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().hasRole("TELEGRAM_BOT"))
                .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(new KeycloakJwtConverter())))
                .build();
    }

    @Bean
    ToolCallbackProvider creditToolCallbacks(CreditTools tools) {
        return MethodToolCallbackProvider.builder().toolObjects(tools).build();
    }
}
