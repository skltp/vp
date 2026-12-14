package se.skl.tp.vp.timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TimeoutConfigurationJsonTest {

  private static final String DEFAULT_CONTRACT = "default_timeouts";

  @TempDir
  Path directory;

  @Test
  void keepsDefaultsWhenPlainFileIsMissing() throws IOException {
    assertBuiltInDefaults(new TimeoutConfigurationJson(
        directory.resolve("missing.json").toString(), DEFAULT_CONTRACT));
  }

  @Test
  void keepsDefaultsWhenClasspathFileIsMissing() throws IOException {
    assertBuiltInDefaults(new TimeoutConfigurationJson(
        "classpath:missing-timeout-configuration.json", DEFAULT_CONTRACT));
  }

  @ParameterizedTest
  @ValueSource(strings = {"/* comment */ []", "[{\"tjanstekontrakt\":\"service\"},]", "null"})
  void keepsDefaultsWhenNoUsableConfigurationCanBeRead(String json) throws IOException {
    assertBuiltInDefaults(readConfiguration(json));
  }

  @Test
  void loadsConfiguredTimeoutsAndIgnoresTrailingContent() throws IOException {
    TimeoutConfigurationJson config = readConfiguration("""
        [{"tjanstekontrakt":"default_timeouts","producertimeout":1200,"routetimeout":2400},
         {"tjanstekontrakt":"service","producertimeout":4500,"routetimeout":6000}] trailing
        """);

    assertTimeouts(config.getOnTjanstekontrakt(DEFAULT_CONTRACT), 1200, 2400);
    assertTimeouts(config.getOnTjanstekontrakt("service"), 4500, 6000);
  }

  @Test
  void keepsLegacyPrimitiveCoercion() throws IOException {
    TimeoutConfigurationJson config = readConfiguration("""
        [{"tjanstekontrakt":"service","producertimeout":null,"routetimeout":""}]
        """);

    assertTimeouts(config.getOnTjanstekontrakt("service"), 0, 0);
    assertBuiltInDefaults(config);
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "",
      "[{\"tjanstekontrakt\":\"service\",\"producerTimeout\":4500}]",
      "[{\"tjanstekontrakt\":\"service\" \"producertimeout\":4500}]",
      "[{\"tjanstekontrakt\":\"service\",\"producertimeout\":2147483648}]"
  })
  void rejectsInvalidConfigurationInsteadOfFallingBack(String json) throws IOException {
    Path file = writeConfiguration(json);
    assertThrows(IOException.class, () -> new TimeoutConfigurationJson(file.toString(), DEFAULT_CONTRACT));
  }

  private TimeoutConfigurationJson readConfiguration(String json) throws IOException {
    return new TimeoutConfigurationJson(writeConfiguration(json).toString(), DEFAULT_CONTRACT);
  }

  private Path writeConfiguration(String json) throws IOException {
    return Files.writeString(directory.resolve("timeoutconfig.json"), json, StandardCharsets.UTF_8);
  }

  private static void assertBuiltInDefaults(TimeoutConfigurationJson config) {
    assertTimeouts(config.getOnTjanstekontrakt(DEFAULT_CONTRACT), 29000, 30000);
  }

  private static void assertTimeouts(TimeoutConfig config, int producerTimeout, int routeTimeout) {
    assertEquals(producerTimeout, config.getProducertimeout());
    assertEquals(routeTimeout, config.getRoutetimeout());
  }
}
