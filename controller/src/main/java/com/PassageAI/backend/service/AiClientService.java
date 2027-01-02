package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.AiDocumentRequest;
import com.PassageAI.backend.dto.AiDocumentResponse;
import com.PassageAI.backend.dto.AiDocumentReviewRequest;
import com.PassageAI.backend.dto.AiDocumentReviewResponse;
import com.PassageAI.backend.dto.AiInterviewFeedbackResponse;
import com.PassageAI.backend.dto.AiInterviewNextResponse;
import com.PassageAI.backend.dto.AiInterviewRequest;
import com.PassageAI.backend.dto.ColdEmailRequest;
import com.PassageAI.backend.dto.ColdEmailResponse;
import com.PassageAI.backend.dto.RagQueryRequest;
import com.PassageAI.backend.dto.RagQueryResponse;
import com.PassageAI.backend.exception.ApiException;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.BiConsumer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * The only gateway from Spring Boot to the Python AI service (F11, F15).
 *
 * <p>Timeouts are bounded by configuration and every provider failure becomes a
 * clear {@link ApiException} instead of a stack trace. Requests are never logged
 * because they contain personal profile data.</p>
 */
@Service
public class AiClientService {

    private final RestClient restClient;
    private final String baseUrl;
    private final String internalApiKey;
    private final long readTimeoutMs;
    private final HttpClient streamingClient;

    @Autowired
    public AiClientService(
            @Value("${app.ai.base-url:http://localhost:8000}") String baseUrl,
            @Value("${app.ai.connect-timeout-ms:3000}") long connectTimeoutMs,
            @Value("${app.ai.read-timeout-ms:30000}") long readTimeoutMs,
            @Value("${app.ai.internal-api-key:}") String internalApiKey) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.internalApiKey = internalApiKey == null ? "" : internalApiKey.trim();
        this.readTimeoutMs = readTimeoutMs;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        RestClient.Builder builder = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory);
        if (!this.internalApiKey.isEmpty()) {
            builder.defaultHeader("X-Internal-Api-Key", this.internalApiKey);
        }
        this.restClient = builder.build();
        this.streamingClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
    }

    /** Package-private constructor for tests using a bound RestClient. */
    AiClientService(RestClient restClient) {
        this.restClient = restClient;
        this.baseUrl = "";
        this.internalApiKey = "";
        this.readTimeoutMs = 30000L;
        this.streamingClient = HttpClient.newHttpClient();
    }

    /** Generates one document and returns its text. */
    public String generateDocument(AiDocumentRequest request) {
        AiDocumentResponse response =
                post("/ai/documents/generate", request, AiDocumentResponse.class);
        return requireText(response.content(), "The AI service returned an empty document.");
    }

    /** Evaluates an SOP / essay draft and returns structured rubric scores and fixes. */
    public AiDocumentReviewResponse reviewDocument(AiDocumentReviewRequest request) {
        AiDocumentReviewResponse response =
                post("/ai/documents/review", request, AiDocumentReviewResponse.class);
        requireText(response.summary(), "The AI service returned empty review feedback.");
        return new AiDocumentReviewResponse(
                clamp(response.overallScore()),
                clamp(response.clarityScore()),
                clamp(response.structureScore()),
                clamp(response.fitScore()),
                Math.max(0, response.wordCount()),
                response.summary().trim(),
                response.strengths() == null ? java.util.List.of() : response.strengths(),
                response.improvements() == null ? java.util.List.of() : response.improvements());
    }

    /** Generates a concise professor/lab cold email draft. */
    public ColdEmailResponse generateColdEmail(ColdEmailRequest request) {
        ColdEmailResponse response =
                post("/ai/documents/cold-email", request, ColdEmailResponse.class);
        return new ColdEmailResponse(
                requireText(response.subject(), "The AI service returned an empty email subject."),
                requireText(response.body(), "The AI service returned an empty email body."));
    }

    /** Grounded RAG Q&A returning concise answers with official source citations. */
    public RagQueryResponse askGrounded(RagQueryRequest request) {
        RagQueryResponse response =
                post("/ai/rag/query", request, RagQueryResponse.class);
        return new RagQueryResponse(
                requireText(response.answer(), "The AI service returned an empty answer."),
                response.citations() == null ? java.util.List.of() : response.citations(),
                response.retrievalMethod() == null ? "lexical" : response.retrievalMethod());
    }

    /**
     * Streams SSE frames (eventName, jsonData) from the Python AI document streamer
     * without buffering the entire draft in memory first.
     */
    public void streamDocument(String jsonBody, BiConsumer<String, String> onEvent) {
        if (baseUrl.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The AI streaming service is not configured.");
        }
        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/ai/documents/generate/stream"))
                .timeout(Duration.ofMillis(Math.max(readTimeoutMs, 60_000L)))
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8));
        if (!internalApiKey.isEmpty()) {
            reqBuilder.header("X-Internal-Api-Key", internalApiKey);
        }

        try {
            HttpResponse<InputStream> response = streamingClient.send(
                    reqBuilder.build(), HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() >= 400) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "The AI service could not start streaming. Please try again.");
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String currentEvent = "message";
                StringBuilder dataBuffer = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("event:")) {
                        currentEvent = line.substring(6).trim();
                    } else if (line.startsWith("data:")) {
                        if (!dataBuffer.isEmpty()) {
                            dataBuffer.append('\n');
                        }
                        dataBuffer.append(line.substring(5).trim());
                    } else if (line.isBlank() && !dataBuffer.isEmpty()) {
                        onEvent.accept(currentEvent, dataBuffer.toString());
                        currentEvent = "message";
                        dataBuffer.setLength(0);
                    }
                }
                if (!dataBuffer.isEmpty()) {
                    onEvent.accept(currentEvent, dataBuffer.toString());
                }
            }
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The AI streaming connection was interrupted. Please try again.");
        }
    }

    private static int clamp(int score) {
        return Math.max(0, Math.min(100, score));
    }

    /** Returns the interviewer's next question for the conversation so far. */
    public String nextQuestion(AiInterviewRequest request) {
        AiInterviewNextResponse response =
                post("/ai/interview/next", request, AiInterviewNextResponse.class);
        return requireText(response.question(), "The AI service returned an empty question.");
    }

    /** Returns a clamped 0-100 score plus written feedback for the conversation. */
    public AiInterviewFeedbackResponse interviewFeedback(AiInterviewRequest request) {
        AiInterviewFeedbackResponse response =
                post("/ai/interview/feedback", request, AiInterviewFeedbackResponse.class);
        String feedback = requireText(response.feedback(),
                "The AI service returned empty interview feedback.");
        int score = Math.max(0, Math.min(100, response.score()));
        return new AiInterviewFeedbackResponse(score, feedback);
    }

    private <T> T post(String path, Object body, Class<T> responseType) {
        try {
            T response = restClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(responseType);
            if (response == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "The AI service returned an empty response. Please try again.");
            }
            return response;
        } catch (ResourceAccessException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The AI service is unavailable right now. Please try again.");
        } catch (RestClientResponseException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "The AI service could not complete the request. Please try again.");
        } catch (RestClientException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The AI service is unavailable right now. Please try again.");
        }
    }

    private static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, message);
        }
        return value.trim();
    }
}
