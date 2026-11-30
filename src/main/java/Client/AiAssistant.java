package Client;

import com.uz.emojione.mjson.Json;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Sends a question to the NVIDIA chat completions API and returns the answer text. */
public class AiAssistant {

    private static final String URL = "https://integrate.api.nvidia.com/v1/chat/completions";
    private static final String MODEL = "nvidia/nemotron-3-ultra-550b-a55b";

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    /** Never throws: on any problem the returned text says what went wrong. */
    public static String ask(String question) {
        String apiKey = System.getenv("NVIDIA_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            return "(the server has no NVIDIA_API_KEY environment variable)";
        }

        try {
            Json body = Json.object(
                    "model", MODEL,
                    "messages", Json.array(Json.object("role", "user", "content", question)),
                    "temperature", 1,
                    "top_p", 0.95,
                    "max_tokens", 4096,
                    "chat_template_kwargs", Json.object("enable_thinking", true),
                    "stream", false
            );

            HttpRequest request = HttpRequest.newBuilder(URI.create(URL))
                    .timeout(Duration.ofMinutes(3))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();

            HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return "(AI error " + response.statusCode() + ")";
            }

            Json message = Json.read(response.body()).at("choices").at(0).at("message");
            Json content = message.at("content");
            if (content == null || content.isNull()) {
                return "(empty answer)";
            }
            System.out.println(content.asString().trim());
            return content.asString().trim();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "(interrupted)";
        } catch (Exception e) {
            return "(could not reach the AI: " + e.getMessage() + ")";
        }
    }
}