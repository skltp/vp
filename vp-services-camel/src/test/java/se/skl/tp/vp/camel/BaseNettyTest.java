package se.skl.tp.vp.camel;

import org.apache.camel.spi.PropertiesComponent;
import org.apache.camel.test.AvailablePortFinder;
import org.apache.camel.test.junit6.CamelTestSupport;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import se.skl.tp.vp.util.LeakDetectionBaseTest;

class BaseNettyTest extends CamelTestSupport {
  protected static final Logger LOG = LoggerFactory.getLogger(BaseNettyTest.class);

  @RegisterExtension
  static final AvailablePortFinder.Port port = AvailablePortFinder.find();

  @BeforeAll
  static void startLeakDetection() {
    LeakDetectionBaseTest.startLeakDetection();
  }

  @AfterAll
  static void verifyNoLeaks() throws Exception {
    LeakDetectionBaseTest.verifyNoLeaks();
  }

  @BeforeEach
  void init() throws Exception {
      PropertiesComponent pc = context.getPropertiesComponent();
		pc.setLocation("ref:prop");
	    context.getRegistry().bind("properties", pc);	
  }


  protected int getPort() {
    return port.getPort();
  }

}
