package se.skl.tp.vp.service;

import java.time.Instant;
import lombok.Data;

@Data
public class HsaCacheStatus {
  boolean initialized;
  Instant resetDate;
  int numInCacheOld;
  int numInCacheNew;
}