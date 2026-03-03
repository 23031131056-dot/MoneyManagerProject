package com.NirajCS.MoneyManager.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIChatService {

    private final OpenAIService openAIService;
    private final LocalLLMService localLLMService;

    @Value("${ai.provider:local}")
    private String provider;

    /**
     * Ask the configured LLM provider for a response
     */
    public String ask(String prompt) {
        log.info("Directing AI query to provider: {}", provider);

        if ("openai".equalsIgnoreCase(provider)) {
            return openAIService.askLLM(prompt);
        } else {
            return localLLMService.askLocalLLM(prompt);
        }
    }
}
