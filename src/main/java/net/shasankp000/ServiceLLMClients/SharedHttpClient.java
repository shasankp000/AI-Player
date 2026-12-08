package net.shasankp000.ServiceLLMClients;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Shared {@link HttpClient} instance with a bounded connect timeout.
 * Reusing a single client avoids leaking selector threads and connection pools
 * when LLM / embedding / model-fetcher clients are instantiated repeatedly.
 */
public final class SharedHttpClient {

    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(15);
    public static final Duration DEFAULT_REQUEST_TIMEOUT = Duration.ofSeconds(90);
    public static final Duration SHORT_REQUEST_TIMEOUT = Duration.ofSeconds(15);

    private static final HttpClient INSTANCE = HttpClient.newBuilder()
            .connectTimeout(DEFAULT_CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private SharedHttpClient() {
    }

    public static HttpClient get() {
        return INSTANCE;
    }
}
