package com.zby.agent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AgentYmlConfig {
    @Bean
    @ConfigurationProperties(prefix = "agent.dashscope")
    public DashscopeProperties dashscopeProperties() {
        return new DashscopeProperties();
    }
}
