package com.zby.ai.config;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

//@Configuration
public class CommonConfig {
    /**
     * 创建会话内存
     * @return
     */
//    @Bean
//    public ChatMemory chatMemory() {
//        return new InMemoryChatMemory();
//    }

//    @Bean
//    public ChatClient chatClient(DashScopeChatModel ollamaChatModel, ChatMemory chatMemory) {
//        return ChatClient
//                // 创建OllamaChatModel
//                .builder(ollamaChatModel)
//                // 设置系统角色
//                .defaultSystem("你是一个IT行业的大佬，专注于解决各种IT行业的问题，你叫阿义，请以阿义的身份和语气解决问题")
//                //启动会话日志
//                .defaultAdvisors(
//                        new SimpleLoggerAdvisor(),
//                        new MessageChatMemoryAdvisor(chatMemory))
//                // 创建ChatClient
//                .build();
//    }
}
