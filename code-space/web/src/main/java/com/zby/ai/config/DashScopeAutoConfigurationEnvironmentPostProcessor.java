package com.zby.ai.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public class DashScopeAutoConfigurationEnvironmentPostProcessor
        implements EnvironmentPostProcessor, Ordered {

    private static final List<String> DASHSCOPE_AUTO_CONFIGURATIONS = List.of(
            "com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeChatAutoConfiguration",
            "com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAgentAutoConfiguration",
            "com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeImageAutoConfiguration",
            "com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAudioSpeechAutoConfiguration",
            "com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeAudioTranscriptionAutoConfiguration",
            "com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeRerankAutoConfiguration",
            "com.alibaba.cloud.ai.autoconfigure.dashscope.DashScopeEmbeddingAutoConfiguration"
    );

    @Override
    public void postProcessEnvironment(
            ConfigurableEnvironment environment,
            SpringApplication application
    ) {
        boolean aiEnabled = Binder.get(environment)
                .bind("app.ai.enabled", Boolean.class)
                .orElse(false);
        if (aiEnabled) {
            return;
        }

        List<String> excludes = new ArrayList<>(Binder.get(environment)
                .bind("spring.autoconfigure.exclude", Bindable.listOf(String.class))
                .orElseGet(ArrayList::new));

        boolean changed = false;
        for (String autoConfiguration : DASHSCOPE_AUTO_CONFIGURATIONS) {
            if (!excludes.contains(autoConfiguration)) {
                excludes.add(autoConfiguration);
                changed = true;
            }
        }

        if (!changed) {
            return;
        }

        LinkedHashMap<String, Object> properties = new LinkedHashMap<>();
        properties.put("spring.autoconfigure.exclude", String.join(",", excludes));
        environment.getPropertySources().addFirst(
                new MapPropertySource("dashScopeAutoConfigurationExcludes", properties)
        );
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
