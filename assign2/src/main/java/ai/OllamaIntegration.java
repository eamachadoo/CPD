package ai;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

public class OllamaIntegration {
    private static final String OLLAMA_URL = "http://localhost:11434/api/generate";
    private static final HttpClient client = HttpClient.newHttpClient();
    private static final Gson gson = new Gson();

    public static String getAIResponse(String prompt, String model) {
        try {
            JsonObject requestBody = new JsonObject();
            requestBody.addProperty("model", "llama2"); // Match EXACT model name
            requestBody.addProperty("prompt", prompt);
            requestBody.addProperty("stream", false);
    
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OLLAMA_URL))
                .header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(gson.toJson(requestBody)))
                .build();
    
            HttpResponse<String> response = client.send(
                request, HttpResponse.BodyHandlers.ofString()
            );
    
            JsonObject responseJson = gson.fromJson(response.body(), JsonObject.class);
            
            // Handle errors first
            if (responseJson.has("error")) {
                return "API Error: " + responseJson.get("error").getAsString();
            }
            
            // Directly access the "response" field
            return responseJson.get("response").getAsString();
        } catch (Exception e) {
            return "AI Error: " + e.getMessage();
        }
    }
}