package se.skl.tp.vp.integrationtests.getstatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static se.skl.tp.vp.status.GetStatusProcessor.KEY_HSA_CACHE_INITIALIZED;
import static se.skl.tp.vp.status.GetStatusProcessor.KEY_NETTY_DIRECT_MEMORY;
import static se.skl.tp.vp.status.GetStatusProcessor.KEY_SERVICE_STATUS;
import static se.skl.tp.vp.status.GetStatusProcessor.KEY_TAK_CACHE_INITIALIZED;

import org.apache.camel.Produce;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.test.spring.junit6.CamelSpringBootTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import se.skl.tp.vp.TestBeanConfiguration;
import se.skl.tp.vp.constants.PropertyConstants;
import se.skl.tp.vp.integrationtests.utils.StartTakService;
import se.skl.tp.vp.util.LeakDetectionBaseTest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@CamelSpringBootTest
@SpringBootTest(classes = TestBeanConfiguration.class)
@TestPropertySource("classpath:application.properties")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@StartTakService
class GetStatusIT extends LeakDetectionBaseTest {

  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  @Produce
  protected ProducerTemplate producerTemplate;

  @Value("${" + PropertyConstants.VP_HTTP_GET_ROUTE + "}")
  private String getUrl;

  @Test
  void getStatusResponseTest() throws JacksonException {
    JsonNode statusResponse = getStatusResponse("netty-http:" + getUrl);
    assertEquals("Started", statusResponse.get(KEY_SERVICE_STATUS).asString());
    assertEquals("true", statusResponse.get(KEY_TAK_CACHE_INITIALIZED).asString());
    assertEquals("true", statusResponse.get(KEY_HSA_CACHE_INITIALIZED).asString());
  }

  @Test
  void getStatusResponseWithMemoryTest() throws JacksonException {
    JsonNode statusResponse =
        getStatusResponse(String.format("netty-http:%s?memory", getUrl));
    assertEquals("Started", statusResponse.get(KEY_SERVICE_STATUS).asString());
    assertEquals("true", statusResponse.get(KEY_TAK_CACHE_INITIALIZED).asString());
    assertEquals("true", statusResponse.get(KEY_HSA_CACHE_INITIALIZED).asString());
    assertTrue(statusResponse.get(KEY_NETTY_DIRECT_MEMORY).asString().startsWith("Direct:"));
  }

  @Test
  void getStatusResponseWithNettyTest() throws JacksonException {
    JsonNode statusResponse = getStatusResponse(String.format("netty-http:%s?netty", getUrl));
    assertEquals("AdaptiveByteBufAllocator", statusResponse.get("Allocator").asString());
    assertTrue(statusResponse.get("NettyTotal").asString().contains("direct bytes:"));
    assertTrue(statusResponse.get("NettyTotal").asString().contains("Heap bytes:"));
  }

  private JsonNode getStatusResponse(String endpoint) throws JacksonException {
    String response = producerTemplate.requestBody(endpoint, "", String.class);
    return OBJECT_MAPPER.readTree(response);
  }
}
