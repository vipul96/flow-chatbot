package com.chatbot.flow.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI flowChatbotOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Flow Chatbot API")
                        .description("Decision-tree insurance chatbot with intent detection, multilingual support (en/hi/ta), and session management.")
                        .version("1.0.0")
                        .contact(new Contact().name("Flow Chatbot Team")))
                .addServersItem(new Server().url("http://localhost:8080").description("Local"));
    }
}
