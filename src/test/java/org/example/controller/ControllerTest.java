package org.example.controller;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.ResponseEntity;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static org.assertj.core.api.Assertions.assertThat;

@EnableWireMock
@WireMockTest
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ControllerTest {

    @InjectWireMock
    private WireMockServer wm;

    @LocalServerPort
    private Integer port;

    @Autowired
    private TestRestTemplate restTemplate; //todo

    @Test
    void testBasicStubbing() {
        // Setup stub
        String uri = "/api/hello/";
        String name = "Tester";
        stubFor(WireMock.get(uri + name)
                .willReturn(WireMock.aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")));

        // Test the stub
        ResponseEntity<String> responseEntity = restTemplate.getForEntity("http://localhost:" + port + uri + name, String.class);

        assertThat(responseEntity.getStatusCode().value()).isEqualTo(200);
        assertThat(responseEntity.getBody()).isEqualTo("Hello Tester!");
    }
}