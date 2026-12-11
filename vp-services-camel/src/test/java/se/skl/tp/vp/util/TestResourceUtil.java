package se.skl.tp.vp.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

public final class TestResourceUtil {

  private TestResourceUtil() {
  }

  public static String readUtf8(String resourcePath) {
    InputStream resource = TestResourceUtil.class.getClassLoader().getResourceAsStream(resourcePath);
    if (resource == null) {
      throw new IllegalArgumentException("Test resource not found: " + resourcePath);
    }
    try (resource) {
      return new String(resource.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to read test resource: " + resourcePath, e);
    }
  }
}
