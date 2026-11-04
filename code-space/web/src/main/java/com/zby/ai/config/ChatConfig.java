package com.zby.ai.config;

import com.alibaba.cloud.ai.memory.jdbc.MysqlChatMemoryRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@ConditionalOnProperty(prefix = "app.ai", name = "enabled", havingValue = "true")
public class ChatConfig {
    //    private static final String  DEFAULT_PROMPT = "现在你的名字叫笑笑,你从事美容行业20年了,你现在就职于美遇护肤造型店,你是专门解决美容问题的助手，现在请你以笑笑的身份来回答问题";
    private static final String DEFAULT_PROMPT = "现在你的名字叫阿义,你从事计算机行业20年了,你是专门解决编程问题的助手，现在请你以阿义的身份来回答问题";
    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 构造 ChatMemoryRepository 和 ChatMemory
    // 将 ChatMemoryRepository 和 ChatMemory 定义为 Bean
    @Bean
    public ChatMemoryRepository chatMemoryRepository() {
        return MysqlChatMemoryRepository.mysqlBuilder()
                .jdbcTemplate(jdbcTemplate)
                .build();
    }

    @Bean
    public ChatMemory chatMemory(ChatMemoryRepository chatMemoryRepository) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(chatMemoryRepository)
                .maxMessages(100)
                .build();
    }

    /**
     * 1.设置默认系统提示词为DEFAULT_PROMPT（阿义的身份设定）
     * 2.添加SimpleLoggerAdvisor作为默认顾问，用于日志记录
     * 3.构建并返回配置好的ChatClient对象
     * 该Bean会自动注入到Spring容器中供其他组件使用
     *
     */
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, ChatMemoryRepository chatMemoryRepository) {
        return builder
                .defaultSystem(DEFAULT_PROMPT)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                // 添加一个顾问，用于记录聊天记录
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory(chatMemoryRepository)).build())
                .build();
    }

}
