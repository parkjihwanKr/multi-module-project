package com.memecommerce.common.web.json;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

public final class WebJsons {
  private static final ObjectMapper M = new ObjectMapper();
  private WebJsons() {}
  public static ObjectNode parseOrEmpty(String raw) {
    try { return (raw == null || raw.isBlank()) ? M.createObjectNode() : (ObjectNode) M.readTree(raw); }
    catch (Exception e) { throw new IllegalArgumentException("Invalid JSON", e); }
  }
  public static ObjectNode obj() { return M.createObjectNode(); }
  public static ObjectMapper mapper() { return M; }
}
