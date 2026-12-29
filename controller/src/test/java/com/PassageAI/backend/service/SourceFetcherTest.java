package com.PassageAI.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.PassageAI.backend.exception.ApiException;
import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SourceFetcherTest {

    private final SourceFetcher fetcher = new SourceFetcher(2000, true);
    private HttpServer server;
    private String base;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        base = "http://127.0.0.1:" + server.getAddress().getPort();
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void returnsTheBody() {
        respond(200, "[{\"name\":\"Café\"}]".getBytes(StandardCharsets.UTF_8));

        assertThat(fetcher.fetch(base + "/feed")).isEqualTo("[{\"name\":\"Café\"}]");
    }

    @Test
    void otherStatusesFailAndRedirectsAreNotFollowed() {
        server.createContext("/feed", exchange -> {
            exchange.getResponseHeaders().add("Location", "/secret");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });

        assertThatThrownBy(() -> fetcher.fetch(base + "/feed"))
                .isInstanceOf(ApiException.class).hasMessageContaining("302");
    }

    @Test
    void largeResponsesAreCutOff() {
        respond(200, new byte[SourceFetcher.MAX_BYTES + 1]);

        assertThatThrownBy(() -> fetcher.fetch(base + "/feed"))
                .isInstanceOf(ApiException.class).hasMessageContaining("2 MB");
    }

    @Test
    void privateAddressesAreRefusedByDefault() {
        respond(200, "[]".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> new SourceFetcher(2000, false).fetch(base + "/feed"))
                .isInstanceOf(ApiException.class).hasMessageContaining("private network");
    }

    @Test
    void onlyHttpIsAllowed() {
        assertThatThrownBy(() -> fetcher.fetch("file:///etc/passwd"))
                .isInstanceOf(ApiException.class).hasMessageContaining("http://");
    }

    @ParameterizedTest
    @ValueSource(strings = {"127.0.0.1", "10.1.2.3", "172.16.0.1", "192.168.1.1",
            "169.254.169.254", "100.64.0.1", "0.0.0.0", "::1", "fd00::1", "fe80::1",
            "::ffff:127.0.0.1"})
    void privateRangesAreRecognised(String address) throws Exception {
        assertThat(SourceFetcher.isPrivate(InetAddress.getByName(address))).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"8.8.8.8", "100.128.0.1", "2001:4860:4860::8888"})
    void publicAddressesAreAllowed(String address) throws Exception {
        assertThat(SourceFetcher.isPrivate(InetAddress.getByName(address))).isFalse();
    }

    private void respond(int status, byte[] body) {
        server.createContext("/feed", exchange -> {
            exchange.sendResponseHeaders(status, body.length);
            try (var stream = exchange.getResponseBody()) {
                stream.write(body);
            }
        });
    }
}
