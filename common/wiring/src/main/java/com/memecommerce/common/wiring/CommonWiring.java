package com.memecommerce.common.wiring;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Clock;

public final class CommonWiring {
  private CommonWiring() {}

  private static volatile Clock cachedClock;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile ObjectMapper cachedUnknownObjectMapper;

  public static Clock clock() {
    Clock local = cachedClock;
    if (local != null) return local;
    synchronized (CommonWiring.class) {
      if (cachedClock == null) cachedClock = Clock.systemUTC();
      return cachedClock;
    }
  }

  public static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (CommonWiring.class) {
      if (cachedObjectMapper == null) cachedObjectMapper = defaultMapper();
      return cachedObjectMapper;
    }
  }

  public static ObjectMapper unknownObjectMapper() {
    ObjectMapper local = cachedUnknownObjectMapper;
    if (local != null) return local;
    synchronized (CommonWiring.class) {
      if (cachedUnknownObjectMapper == null) {
        cachedUnknownObjectMapper = defaultAddUnknownProperties();
      }
      return cachedUnknownObjectMapper;
    }
  }

  private static ObjectMapper defaultMapper() {
    return JsonMapper.builder()
        .serializationInclusion(JsonInclude.Include.NON_NULL)
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        .build()
        .registerModule(new JavaTimeModule());
  }

  private static ObjectMapper defaultAddUnknownProperties() {
    return JsonMapper.builder()
        .serializationInclusion(JsonInclude.Include.NON_NULL)
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .build()
        .registerModule(new JavaTimeModule());
  }

}
