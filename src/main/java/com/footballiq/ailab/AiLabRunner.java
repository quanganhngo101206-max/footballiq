
package com.footballiq.ailab;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("ai-lab")
public class AiLabRunner implements ApplicationRunner {

    private final ChatClient chatClient;

    public AiLabRunner(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    public void run(ApplicationArguments args) {
        System.out.println("\n========== AI LAB ==========");

        String answer = chatClient.prompt()
                .user("Giải thích ngắn gọn AI Agent là gì, bằng tiếng Việt.")
                .call()
                .content();

        System.out.println("Qwen trả lời:");
        System.out.println(answer);

        System.out.println("======== END AI LAB ========\n");
    }
}
