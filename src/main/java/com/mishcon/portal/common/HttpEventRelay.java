package com.mishcon.portal.common;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Delivers events over HTTP when there is no Kafka (the free Render demo). Each topic that needs
 * it is mapped to a URL in {@code portal.events.http-targets}, written as
 * {@code topic=url,topic=url}; the event JSON is POSTed there with the internal token. Topics
 * without a URL are dropped, as before.
 *
 * <p>Delivery runs in the background, so a target that is still waking up never holds the user's
 * request. It is best effort like Kafka publishing: the request service re-sends the provisioning
 * hand-over for requests still waiting, and provisioning answers a repeat with the same outcome.
 */
@Component
public class HttpEventRelay {
    private static final Logger log = LoggerFactory.getLogger(HttpEventRelay.class);

    private final Map<String, String> targets;
    private final RestClient http;
    private final ExecutorService sender = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "http-event-relay");
        t.setDaemon(true);
        return t;
    });

    public HttpEventRelay(@Value("${portal.events.http-targets:}") String targets,
                          @Value("${portal.internal-token:}") String token) {
        this.targets = parse(targets);
        // A free Render service can take a minute or more to wake up.
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build());
        requests.setReadTimeout(Duration.ofSeconds(120));
        this.http = RestClient.builder().requestFactory(requests).defaultHeader(BffClient.HEADER, token).build();
    }

    static Map<String, String> parse(String targets) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String pair : targets.split(",")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && eq < pair.length() - 1) {
                out.put(pair.substring(0, eq).trim(), pair.substring(eq + 1).trim());
            }
        }
        return Map.copyOf(out);
    }

    /** True when events on {@code topic} are delivered over HTTP. */
    public boolean handles(String topic) {
        return targets.containsKey(topic);
    }

    /** Sends {@code payload} to the URL for {@code topic} in the background. */
    public void send(String topic, String payload) {
        String url = targets.get(topic);
        if (url == null) {
            return;
        }
        sender.execute(() -> {
            try {
                http.post().uri(url).contentType(MediaType.APPLICATION_JSON).body(payload).retrieve().toBodilessEntity();
            } catch (RuntimeException e) {
                log.warn("Could not deliver {} over HTTP to {}: {}", topic, url, e.getMessage());
            }
        });
    }
}
