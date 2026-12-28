package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.PassageAI.backend.dto.AiDocumentRequest;
import com.PassageAI.backend.dto.AiInterviewFeedbackResponse;
import com.PassageAI.backend.dto.AiInterviewMessage;
import com.PassageAI.backend.dto.AiInterviewRequest;
import com.PassageAI.backend.exception.ApiException;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class AiClientServiceTest {

    private MockRestServiceServer server;
    private AiClientService service;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        service = new AiClientService(builder.baseUrl("http://ai.test").build());
    }

    @Test
    void generateDocumentPostsTheContractAndReturnsTrimmedContent() {
        server.expect(requestTo("http://ai.test/ai/documents/generate"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("\"documentType\":\"SOP\"")))
                .andRespond(withSuccess("{\"content\":\"  My statement  \"}",
                        MediaType.APPLICATION_JSON));

        String content = service.generateDocument(new AiDocumentRequest(
                "SOP", Map.of("fullName", "Test Applicant"), null, "Keep it short"));

        assertThat(content).isEqualTo("My statement");
        server.verify();
    }

    @Test
    void nextQuestionReadsTheQuestionField() {
        server.expect(requestTo("http://ai.test/ai/interview/next"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"question\":\"Why this university?\"}",
                        MediaType.APPLICATION_JSON));

        String question = service.nextQuestion(new AiInterviewRequest(
                Map.of("destinationCountry", "United Kingdom"),
                List.of(new AiInterviewMessage("APPLICANT", "Because of the programme."))));

        assertThat(question).isEqualTo("Why this university?");
        server.verify();
    }

    @Test
    void feedbackScoreIsClampedAndBlankFeedbackIsRejected() {
        server.expect(requestTo("http://ai.test/ai/interview/feedback"))
                .andRespond(withSuccess("{\"score\":150,\"feedback\":\"Good answers.\"}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://ai.test/ai/interview/feedback"))
                .andRespond(withSuccess("{\"score\":70,\"feedback\":\"   \"}",
                        MediaType.APPLICATION_JSON));

        AiInterviewRequest request = new AiInterviewRequest(Map.of(), List.of());
        AiInterviewFeedbackResponse response = service.interviewFeedback(request);

        assertThat(response.score()).isEqualTo(100);
        assertThat(response.feedback()).isEqualTo("Good answers.");
        ApiException blank = assertThrows(ApiException.class,
                () -> service.interviewFeedback(request));
        assertThat(blank.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
        server.verify();
    }

    @Test
    void providerErrorsBecomeClearApiExceptions() {
        server.expect(requestTo("http://ai.test/ai/documents/generate"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        server.expect(requestTo("http://ai.test/ai/documents/generate"))
                .andRespond(withException(new IOException("connection refused")));

        AiDocumentRequest request = new AiDocumentRequest("SOP", Map.of(), null, null);

        ApiException upstream = assertThrows(ApiException.class,
                () -> service.generateDocument(request));
        assertThat(upstream.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(upstream.getMessage()).contains("could not complete");

        ApiException unavailable = assertThrows(ApiException.class,
                () -> service.generateDocument(request));
        assertThat(unavailable.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(unavailable.getMessage()).contains("unavailable right now");
        server.verify();
    }
}
