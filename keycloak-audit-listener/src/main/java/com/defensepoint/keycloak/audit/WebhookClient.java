package com.defensepoint.keycloak.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.util.Timeout;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

public class WebhookClient implements AutoCloseable {
    private final CloseableHttpClient client;
    private final ObjectMapper mapper = new ObjectMapper();
    private final String url;
    private final String hmacSecret;

    public WebhookClient(String url, int timeoutMillis, String hmacSecret) {
        this.url = url;
        this.hmacSecret = (hmacSecret == null || hmacSecret.isBlank()) ? null : hmacSecret;

        RequestConfig config = RequestConfig.custom()
                .setConnectTimeout(Timeout.ofMilliseconds(timeoutMillis))
                .setResponseTimeout(Timeout.ofMilliseconds(timeoutMillis))
                .build();
        this.client = HttpClients.custom().setDefaultRequestConfig(config).build();
    }

    public void send(Map<String, Object> payload) {
        if (url == null || url.isBlank()) return;
        try {
            String json = mapper.writeValueAsString(payload);
            HttpPost post = new HttpPost(url);
            post.setEntity(new StringEntity(json, ContentType.APPLICATION_JSON));
            if (hmacSecret != null) {
                post.addHeader("X-Signature", hmac(json, hmacSecret));
            }
            client.execute(post, response -> {
                response.getEntity();
                return null;
            });
        } catch (Exception ignored) { }
    }

    private static String hmac(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return Base64.getEncoder().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    @Override public void close() {
        try { client.close(); } catch (Exception ignored) {}
    }
}
