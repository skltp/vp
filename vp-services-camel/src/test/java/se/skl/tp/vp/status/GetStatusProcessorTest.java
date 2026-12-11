package se.skl.tp.vp.status;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import se.skl.tp.vp.service.HsaCacheStatus;

class GetStatusProcessorTest {

  private final GetStatusProcessor processor = new GetStatusProcessor();

  @Test
  void formatsRefreshDateInSystemTimeZoneToMinutePrecision() {
    HsaCacheStatus status = new HsaCacheStatus();
    status.setResetDate(
        LocalDateTime.of(2026, 12, 11, 14, 37, 50).atZone(ZoneId.systemDefault()).toInstant());
    status.setInitialized(true);
    status.setNumInCacheOld(2);
    status.setNumInCacheNew(3);

    assertEquals("Date:2026-12-11T14:37 Status:true oldNum:2 newNum:3",
        processor.getHsaRefreshInfo(status));
  }

  @Test
  void formatsMissingRefreshDateAsEmpty() {
    assertEquals("Date: Status:false oldNum:0 newNum:0",
        processor.getHsaRefreshInfo(new HsaCacheStatus()));
  }
}
