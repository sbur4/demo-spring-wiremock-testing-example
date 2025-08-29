package org.example;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@WireMockTest
public class WireMockExample2Test {

    @RegisterExtension
    static WireMockExtension wireMockExtension = WireMockExtension.newInstance()
            .options(wireMockConfig()
                    .port(9090))
            .build();

    @Test
    void testBasicStubbing() throws Exception {
        // Setup stub
        wireMockExtension.stubFor(WireMock.get("/test")
                .willReturn(WireMock.aResponse()
                        .withStatus(200)
                        .withBody("Hello Test")));

        // Test the stub
        try (CloseableHttpClient client = HttpClients.createDefault()) {
            HttpGet request = new HttpGet("http://localhost:9090/test");

            try (CloseableHttpResponse response = client.execute(request)) {
                String responseBody = client.execute(new HttpGet("http://localhost:9090/handler"), res -> {
                    assertThat(response.getCode()).isEqualTo(200);

                    HttpEntity entity = response.getEntity();
                    try {
                        return EntityUtils.toString(entity);
                    } finally {
                        EntityUtils.consume(entity);
                    }
                });

                // Assertions
                assertThat(response.getCode()).isEqualTo(200);
                assertThat(responseBody).isEqualTo("Hello Test");

            }
        }
    }

    @Test
    void testJsonResponse() {
        wireMockExtension.stubFor(WireMock.get("/api/user")
                .willReturn(WireMock.aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                    {
                                        "id": 123,
                                        "name": "Test User",
                                        "active": true
                                    }
                                """)));

        // Test with HTTP client
        // Assert JSON response is correct
    }
}
