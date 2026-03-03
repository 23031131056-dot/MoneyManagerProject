package com.NirajCS.MoneyManager.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class OpenAIService {

    @Value("${openai.api.key}")
    private String apiKey;

    private final OkHttpClient client = new OkHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    public String askLLM(String prompt) {
        if (apiKey == null || apiKey.isEmpty() || apiKey.equals("YOUR_API_KEY_HERE")) {
            return "OpenAI API key is missing or not configured. Please check your application.properties.";
        }

        try {
            String json = """
                    {
                      "model": "gpt-3.5-turbo",
                      "messages": [
                        {"role": "system", "content": "You are a helpful financial assistant named MoneyManager AI."},
                        {"role": "user", "content": "%s"}
                      ]
                    }
                    """.formatted(prompt.replace("\"", "\\\""));

            RequestBody body = RequestBody.create(
                    json, MediaType.parse("application/json"));

            Request request = new Request.Builder()
                    .url("https://api.openai.com/v1/chat/completions")
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .post(body)
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    log.error("OpenAI request failed: {} - {}", response.code(), response.message());
                    return "Error from OpenAI: " + response.message();
                }

                String resBody = response.body().string();
                JsonNode root = mapper.readTree(resBody);
                return root.get("choices").get(0).get("message").get("content").asText();
            }

        } catch (Exception e) {
            log.error("Error communicating with OpenAI", e);
            return "AI service is currently unavailable. Error: " + e.getMessage();
        }
    }
}
