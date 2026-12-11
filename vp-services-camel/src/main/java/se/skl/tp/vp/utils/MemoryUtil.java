package se.skl.tp.vp.utils;

import io.netty.buffer.ByteBufAllocator;
import io.netty.buffer.ByteBufAllocatorMetric;
import io.netty.buffer.ByteBufAllocatorMetricProvider;

import java.lang.management.*;
import java.util.LinkedHashMap;
import java.util.Map;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.ObjectWriter;

public class MemoryUtil {

  private static final ObjectWriter PRETTY_JSON_WRITER =
      new ObjectMapper().writerWithDefaultPrettyPrinter();

  private MemoryUtil() {
  }

  private static final BufferPoolMXBean directBufferPool = getDirectBufferPool();
  private static final MemoryMXBean mbean = ManagementFactory.getMemoryMXBean();

  public static String getMemoryUsed() {
    return bytesReadable(directBufferPool.getMemoryUsed());
  }

  public static String getTotalCapacity() {
    return bytesReadable(directBufferPool.getTotalCapacity());
  }

  public static long getCount() {
    return directBufferPool.getCount();
  }

  public static MemoryUsage getNonHeapMemoryUsage() {
    return mbean.getNonHeapMemoryUsage();
  }

  public static ByteBufAllocatorMetric getNettyByteBufMetrics() {
    ByteBufAllocator allocator = ByteBufAllocator.DEFAULT;
    if (allocator instanceof ByteBufAllocatorMetricProvider metricProvider) {
      return metricProvider.metric();
    }
    throw new IllegalStateException(
        "Netty default allocator does not expose metrics: " + allocator.getClass().getName());
  }


  public static Map<String, Object> getNettyMemoryMap() {
    LinkedHashMap<String, Object> map = new LinkedHashMap<>();

    ByteBufAllocatorMetric nettyMetrics = getNettyByteBufMetrics();
    map.put("Allocator", ByteBufAllocator.DEFAULT.getClass().getSimpleName());
    map.put("NettyTotal",
        String.format(
            "direct bytes:%s, Heap bytes: %s",
            nettyMetrics.usedDirectMemory(),
            nettyMetrics.usedHeapMemory()));

    return map;
  }

  public static String getNettyMemoryJsonString() throws JacksonException {
    return toPrettyJson(getNettyMemoryMap());
  }

  public static String toPrettyJson(Map<String, ?> values) throws JacksonException {
    return PRETTY_JSON_WRITER.writeValueAsString(values);
  }

  public static String bytesReadable(long v) {
    if (v < 1024) {
      return v + " B";
    }
    int z = (63 - Long.numberOfLeadingZeros(v)) / 10;
    return String.format("%.1f %sB", (double) v / (1L << (z * 10)), " KMGTPE".charAt(z));
  }

  private static BufferPoolMXBean getDirectBufferPool() {
    for (BufferPoolMXBean pool : ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class)) {
      if (pool.getName().equals("direct")) {
        return pool;
      }
    }
    throw new RuntimeException("Could not find direct BufferPoolMXBean");
  }
}
