package com.NirajCS.MoneyManager.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class LocalLLMService {

    @Value("${ollama.url:http://localhost:11434/api/generate}")
    private String ollamaUrl;

    private final OkHttpClient client = new OkHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    public String askLocalLLM(String prompt) {
        try {
            String json = """
                    {
                      "model": "llama3",
                      "prompt": "%s",
                      "stream": false
                    }
                    """.formatted(prompt.replace("\"", "\\\""));

            RequestBody body = RequestBody.create(
                    json, MediaType.parse("application/json"));

            Request request = new Request.Builder()
                    .url(ollamaUrl)
                    .post(body)
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    log.error("Ollama request failed: {} - {}", response.code(), response.message());
                    return "Error from Ollama: " + response.message();
                }

                String resBody = response.body().string();
                return mapper.readTree(resBody).get("response").asText();
            }

        } catch (Exception e) {
            log.error("Error communicating with Ollama", e);
            return "Local AI is not running. Please start Ollama with 'ollama run llama3'.";
        }
    }
}
