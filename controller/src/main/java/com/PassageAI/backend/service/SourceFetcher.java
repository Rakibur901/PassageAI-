package com.PassageAI.backend.service;

import com.PassageAI.backend.exception.ApiException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Downloads a source for F23. The URL is typed in by an admin but requested by
 * the server, so private network addresses are refused, redirects are not
 * followed, and both the size and the total time of a response are limited.
 */
@Component
public class SourceFetcher {

    static final int MAX_BYTES = 2 * 1024 * 1024;

    private final int timeoutMs;
    private final boolean allowPrivateHosts;

    public SourceFetcher(@Value("${app.collection.timeout-ms:10000}") int timeoutMs,
                         @Value("${app.collection.allow-private-hosts:false}")
                         boolean allowPrivateHosts) {
        this.timeoutMs = timeoutMs;
        this.allowPrivateHosts = allowPrivateHosts;
    }

    /** Returns the response body, or throws a 502 that says what went wrong. */
    public String fetch(String url) {
        try {
            URI uri = URI.create(url);
            requireAllowed(uri);
            return download(uri);
        } catch (UnknownHostException exception) {
            throw failure("The source address could not be found.");
        } catch (IOException exception) {
            throw failure("The source could not be reached or took too long to answer.");
        } catch (IllegalArgumentException exception) {
            throw failure("The source URL is not valid.");
        }
    }

    private String download(URI uri) throws IOException {
        long deadline = System.nanoTime() + Duration.ofMillis(3L * timeoutMs).toNanos();
        HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();
        try {
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(timeoutMs);
            connection.setReadTimeout(timeoutMs);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "reference-data-collector/1.0");

            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw failure("The source answered with HTTP status %d.".formatted(status));
            }
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            try (InputStream stream = connection.getInputStream()) {
                int read;
                while ((read = stream.read(buffer)) != -1) {
                    body.write(buffer, 0, read);
                    if (body.size() > MAX_BYTES) {
                        throw failure("The source is larger than the 2 MB limit.");
                    }
                    if (System.nanoTime() > deadline) {
                        throw failure("The source took too long to send its data.");
                    }
                }
            }
            return body.toString(StandardCharsets.UTF_8);
        } finally {
            connection.disconnect();
        }
    }

    private void requireAllowed(URI uri) throws UnknownHostException {
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)
                || uri.getHost() == null) {
            throw failure("The source URL must start with http:// or https://.");
        }
        if (allowPrivateHosts) {
            return;
        }
        for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
            if (isPrivate(address)) {
                throw failure("The source URL points to a private network address.");
            }
        }
    }

    static boolean isPrivate(InetAddress address) {
        byte[] bytes = address.getAddress();
        boolean uniqueLocalV6 = bytes.length == 16 && (bytes[0] & 0xfe) == 0xfc;
        boolean carrierGradeNat = bytes.length == 4
                && (bytes[0] & 0xff) == 100 && (bytes[1] & 0xc0) == 64;
        return address.isLoopbackAddress() || address.isAnyLocalAddress()
                || address.isSiteLocalAddress() || address.isLinkLocalAddress()
                || address.isMulticastAddress() || uniqueLocalV6 || carrierGradeNat;
    }

    private static ApiException failure(String message) {
        return new ApiException(HttpStatus.BAD_GATEWAY, message);
    }
}
