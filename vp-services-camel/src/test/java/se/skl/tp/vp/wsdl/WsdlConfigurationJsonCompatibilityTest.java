package se.skl.tp.vp.wsdl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class WsdlConfigurationJsonCompatibilityTest {

  @TempDir
  Path directory;

  @Test
  void generatesEntriesWhenPlainFileIsMissing() throws IOException, URISyntaxException {
    assertGeneratedConfiguration(directory.resolve("missing.json").toString());
  }

  @Test
  void generatesEntriesWhenClasspathFileIsMissing() throws IOException, URISyntaxException {
    assertGeneratedConfiguration("classpath:missing-wsdl-configuration.json");
  }

  @Test
  void loadsEntriesAndIgnoresTrailingContent() throws IOException, URISyntaxException {
    Path file = writeConfiguration("""
        [{"tjanstekontrakt":"urn:test:responder:1","wsdlfilepath":"example.wsdl","wsdlurl":"vp/example"}][]
        """);

    WsdlConfiguration config = new WsdlConfigurationJson(file.toString(), directory.toString());

    assertEquals(List.of("vp/example"), config.getAllWsdlUrl());
    assertEquals("example.wsdl", config.getOnWsdlUrl("vp/example").getWsdlfilepath());
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "",
      "[{\"tjanstekontrakt\":\"urn:test:responder:1\",\"wsdlurl\":\"vp/example\"},]",
      "[{\"tjanstekontrakt\":\"urn:test:responder:1\",\"wsdlurl\":\"vp/example\",\"wsdlfilePath\":\"example.wsdl\"}]"
  })
  void rejectsInvalidConfigurationInsteadOfGeneratingEntries(String json) throws IOException {
    Path file = writeConfiguration(json);
    assertThrows(IOException.class, () -> new WsdlConfigurationJson(file.toString(), directory.toString()));
  }

  private void assertGeneratedConfiguration(String configFile) throws IOException, URISyntaxException {
    Path wsdl = Files.writeString(directory.resolve("example.wsdl"), """
        <definitions xmlns="http://schemas.xmlsoap.org/wsdl/"
            xmlns:service="urn:riv:clinicalprocess:healthcond:description:GetCondition:1:RIVTABP21"
            xmlns:responder="urn:riv:clinicalprocess:healthcond:description:GetConditionResponder:1"/>
        """, StandardCharsets.UTF_8);

    WsdlConfiguration config = new WsdlConfigurationJson(configFile, directory.toString());

    String wsdlUrl = "vp/clinicalprocess/healthcond/description/GetCondition/1/RIVTABP21";
    assertEquals(List.of(wsdlUrl), config.getAllWsdlUrl());
    assertEquals(wsdl.toString(), config.getOnWsdlUrl(wsdlUrl).getWsdlfilepath());
  }

  private Path writeConfiguration(String json) throws IOException {
    return Files.writeString(directory.resolve("wsdlconfig.json"), json, StandardCharsets.UTF_8);
  }
}
