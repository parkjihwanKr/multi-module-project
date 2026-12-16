package com.memecommerce.order.wiring.burst.prepare;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.json.JsonMapperFactory;

public final class OrderBurstJsonMapper {
  private static final System.Logger LOG = System.getLogger(OrderBurstJsonMapper.class.getName());

  private OrderBurstJsonMapper() {}

  public static ObjectMapper initialize(String component) {
    long startedAt = System.nanoTime();
    ObjectMapper mapper = JsonMapperFactory.defaultMapper();
    long durationMicros = (System.nanoTime() - startedAt) / 1_000;
    LOG.log(System.Logger.Level.INFO,
        "event=order_jackson_mapper_init component=" + component + " durationMicros=" + durationMicros);
    return mapper;
  }
}
