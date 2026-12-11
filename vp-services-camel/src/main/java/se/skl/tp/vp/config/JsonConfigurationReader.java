package se.skl.tp.vp.config;

import java.io.IOException;
import java.nio.file.Path;
import tools.jackson.core.exc.JacksonIOException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

public final class JsonConfigurationReader {

  // Keep the Jackson 2 defaults for existing timeout and WSDL configuration files.
  private static final JsonMapper MAPPER = JsonMapper.builder()
      .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
      .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES,
          DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
      .build();

  private JsonConfigurationReader() {
  }

  public static <T> T read(Path path, TypeReference<T> type) throws IOException {
    try {
      return MAPPER.readValue(path.toFile(), type);
    } catch (JacksonIOException e) {
      throw e.getCause();
    }
  }
}
