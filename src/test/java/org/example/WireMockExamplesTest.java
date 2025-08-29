package org.example;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.http.Fault;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;

public class WireMockExamplesTest {

    private static final int PORT = 9090;
    private static WireMockServer wireMockServer;

    public static void main(String[] args) throws Exception {
        startServer();

        // Demonstrate various WireMock features
        basicStubbing();
        requestMatching();
        responseTemplating();
        scenarioTesting();
        faultInjection();
        verificationExamples();

        // Keep server running for testing
        Thread.sleep(30000);
        stopServer();
    }

    public static void startServer() {
        wireMockServer = new WireMockServer(
                WireMockConfiguration.options()
                        .port(PORT)
                        .usingFilesUnderDirectory("src/main/resources/wiremock")
        );
        wireMockServer.start();
        WireMock.configureFor("localhost", PORT);
        System.out.println("WireMock server started on port " + PORT);
    }

    public static void stopServer() {
        wireMockServer.stop();
        System.out.println("WireMock server stopped");
    }

    // 1. Basic Stubbing
    public static void basicStubbing() throws Exception {
        stubFor(get(urlEqualTo("/api/users/1"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                    {
                                        "id": 1,
                                        "name": "John Doe",
                                        "email": "john@example.com"
                                    }
                                """)
                ));

        // Test the stub

        try (CloseableHttpClient client = HttpClients.createDefault()) {
            HttpGet request = new HttpGet("http://localhost:9090/api/users/1");
            try (CloseableHttpResponse response = client.execute(request)) {
                HttpEntity entity = response.getEntity();
                String responseBody = EntityUtils.toString(entity);
                System.out.println("Basic Stubbing Response: " + responseBody);
                EntityUtils.consume(entity);
            }
        }
    }

    // 2. Advanced Request Matching
    public static void requestMatching() throws Exception {
        // Match by query parameters
        stubFor(get(urlPathEqualTo("/api/search"))
                .withQueryParam("q", equalTo("wiremock"))
                .withQueryParam("limit", matching("\\d+"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("Search results for wiremock")
                ));

        // Match by headers
        stubFor(get(urlEqualTo("/api/secure"))
                .withHeader("Authorization", containing("Bearer"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("Secure content")
                ));

        // Match by JSON body
        stubFor(post(urlEqualTo("/api/users"))
                .withRequestBody(equalToJson("""
                            {
                                "name": "Alice",
                                "email": "alice@example.com"
                            }
                        """))
                .willReturn(aResponse()
                        .withStatus(201)
                        .withBody("User created")
                ));
    }

    // 3. Response Templating
    public static void responseTemplating() throws Exception {
        stubFor(get(urlPathEqualTo("/api/templated"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                    {
                                        "message": "Hello {{request.query.q}}!",
                                        "timestamp": "{{now}}",
                                        "requestPath": "{{request.path}}"
                                    }
                                """)
                        .withTransformers("response-template")
                ));
    }

    // 4. Scenario Testing
    public static void scenarioTesting() throws Exception {
        stubFor(get(urlEqualTo("/api/stateful"))
                .inScenario("Stateful API")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse()
                        .withBody("First call")
                )
                .willSetStateTo("SecondCall"));

        stubFor(get(urlEqualTo("/api/stateful"))
                .inScenario("Stateful API")
                .whenScenarioStateIs("SecondCall")
                .willReturn(aResponse()
                        .withBody("Second call")
                ));
    }

    // 5. Fault Injection
    public static void faultInjection() throws Exception {
        // Connection reset
        stubFor(get(urlEqualTo("/api/fault/reset"))
                .willReturn(aResponse()
                        .withFault(Fault.CONNECTION_RESET_BY_PEER)
                ));

        // Empty response
        stubFor(get(urlEqualTo("/api/fault/empty"))
                .willReturn(aResponse()
                        .withFault(Fault.EMPTY_RESPONSE)
                ));

        // Random data
        stubFor(get(urlEqualTo("/api/fault/random"))
                .willReturn(aResponse()
                        .withFault(Fault.RANDOM_DATA_THEN_CLOSE)
                ));

        // Fixed delay
        stubFor(get(urlEqualTo("/api/slow"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("Delayed response")
                        .withFixedDelay(2000) // 2 seconds delay
                ));
    }

    // 6. Verification Examples
    public static void verificationExamples() throws Exception {
        // Make some requests first
        try (CloseableHttpClient client = HttpClients.createDefault()) {
            client.execute(new HttpGet("http://localhost:9090/api/users/1"));

            HttpPost post = new HttpPost("http://localhost:9090/api/users");
            post.setEntity(new StringEntity("""
                        {
                            "name": "Alice",
                            "email": "alice@example.com"
                        }
                    """));
            post.setHeader("Content-Type", "application/json");
            client.execute(post);
        }

        // Verify requests were made
        verify(getRequestedFor(urlEqualTo("/api/users/1")));
        verify(postRequestedFor(urlEqualTo("/api/users"))
                .withRequestBody(matchingJsonPath("$.name")));

        System.out.println("All verifications passed!");
    }

    // 7. File-based Stubbing
    public static void setupFileBasedStubs() {
        // This will automatically load mappings from src/main/resources/wiremock/mappings
        // and responses from src/main/resources/wiremock/__files
    }
}
