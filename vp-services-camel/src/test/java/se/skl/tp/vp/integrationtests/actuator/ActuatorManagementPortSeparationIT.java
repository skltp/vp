package se.skl.tp.vp.integrationtests.actuator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.test.spring.junit6.CamelSpringBootTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import se.skl.tp.vp.VpServicesApplication;
import se.skl.tp.vp.integrationtests.utils.StartTakService;
import se.skl.tp.vp.util.LeakDetectionBaseTest;

/**
 * Sentinel integration test for management-port separation.
 *
 * <p>When management runs on a dedicated port, actuator health must remain available there and
 * absent from the application port. This guards against regressions in actuator exposure
 * configuration.</p>
 */
@CamelSpringBootTest
@SpringBootTest(
    classes = VpServicesApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "management.server.port=0",
        // The default configuration includes health only.
        "management.endpoints.web.exposure.include=health,prometheus",
        // The test truststore contains an expired CA, which makes the SSL indicator OUT_OF_SERVICE.
        "management.health.ssl.enabled=false"
    })
@Import(ActuatorManagementPortSeparationIT.MetricsTestRouteConfiguration.class)
@TestPropertySource("classpath:application.properties")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@StartTakService
@SuppressWarnings("SpringBootApplicationProperties")
class ActuatorManagementPortSeparationIT extends LeakDetectionBaseTest {

  private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(2);

  private final HttpClient httpClient = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(2))
      .build();

  @LocalServerPort
  private int serverPort;

  @Value("${local.management.port}")
  private int managementPort;

  @Autowired
  private ProducerTemplate producerTemplate;

  /**
   * Verifies actuator health is available on the management port and not mapped on the app port.
   */
  @Test
  void actuatorHealthIsExposedOnManagementPortOnly() throws Exception {
    assertNotEquals(serverPort, managementPort, "This test requires separate app and management ports");

    HttpResponse<String> managementHealth = sendGet("http://localhost:" + managementPort + "/actuator/health");
    assertEquals(200, managementHealth.statusCode(), managementHealth.body());

    HttpResponse<String> appPortHealth = sendGet("http://localhost:" + serverPort + "/actuator/health");
    assertEquals(404, appPortHealth.statusCode(), "Actuator health should not be mapped on app port when management port is separated");
  }

  @Test
  void prometheusScrapeIncludesCamelRouteMetrics() throws Exception {
    producerTemplate.sendBody("direct:metrics-test", "test");
    String prometheusUrl = "http://localhost:" + managementPort + "/actuator/prometheus";
    // The first scrape pays a one-time cold-start cost (about 1.2-1.5 s locally, longer on CI).
    HttpResponse<String> response = sendGet(prometheusUrl, Duration.ofSeconds(10));

    assertEquals(200, response.statusCode(), "Prometheus metrics should be available on the management port");
    assertTrue(response.body().contains("camel_route_policy"), "Prometheus scrape should include Camel route metrics");
  }

  // Generates Camel route metrics without invoking VP business logic.
  @TestConfiguration(proxyBeanMethods = false)
  static class MetricsTestRouteConfiguration {

    @Bean
    RouteBuilder metricsTestRoute() {
      return new RouteBuilder() {
        @Override
        public void configure() {
          from("direct:metrics-test").routeId("metrics-test").setBody(constant("ok"));
        }
      };
    }
  }

  private HttpResponse<String> sendGet(String url) throws IOException, InterruptedException {
    return sendGet(url, REQUEST_TIMEOUT);
  }

  private HttpResponse<String> sendGet(String url, Duration timeout) throws IOException, InterruptedException {
    HttpRequest request = HttpRequest.newBuilder(URI.create(url))
        .GET()
        .timeout(timeout)
        .build();
    return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
  }
}
