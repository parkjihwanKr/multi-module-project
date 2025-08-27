package com.memecommerce.postConfirm.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.postConfirm.record.ProviderIdentity;

public class AttributesParser {
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  public static ProviderIdentity parsePrimaryIdentity(String identitiesJson) throws Exception {
    if (identitiesJson == null || identitiesJson.isBlank()) {
      return new ProviderIdentity(null, null, null);
    }

    JsonNode root = OBJECT_MAPPER.readTree(identitiesJson);
    if (!root.isArray() || root.size() == 0) {
      return new ProviderIdentity(null, null, null);
    }

    // primary=="true" 우선, 없으면 첫 번째
    JsonNode chosen = null;
    for (JsonNode n : root) {
      if ("true".equalsIgnoreCase(n.path("primary").asText())) {
        chosen = n; break;
      }
    }
    if (chosen == null) chosen = root.get(0);

    String providerName   = textOrNull(chosen.get("providerName"));
    String providerUserId = textOrNull(chosen.get("userId"));

    // dateCreated: 13자리면 ms, 10자리면 s 로 간주
    Long dateCreatedSec = null;
    String raw = textOrNull(chosen.get("dateCreated"));
    if (raw != null && !raw.isBlank()) {
      long v = Long.parseLong(raw);
      if (v >= 1_000_000_000_000L) v /= 1000L; // ms -> s
      dateCreatedSec = v;
    }

    return new ProviderIdentity(providerName, providerUserId, dateCreatedSec);
  }

  private static String textOrNull(JsonNode n) {
    return (n == null || n.isNull()) ? null : n.asText(null);
  }
}
