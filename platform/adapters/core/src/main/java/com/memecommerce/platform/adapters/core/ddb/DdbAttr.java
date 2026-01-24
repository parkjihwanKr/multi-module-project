package com.memecommerce.platform.adapters.core.ddb;

import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import java.util.Map;

public final class DdbAttr {
  private DdbAttr() {}

  public static String s(Map<String, AttributeValue> item, String key) {
    if (item == null) return null;
    AttributeValue v = item.get(key);
    if (v == null) return null;
    return v.getS();
  }

  public static Long nLong(Map<String, AttributeValue> item, String key) {
    if (item == null) return null;
    AttributeValue v = item.get(key);
    if (v == null || v.getN() == null) return null;
    try {
      return Long.parseLong(v.getN());
    } catch (Exception ignore) {
      return null;
    }
  }

  public static Integer nInt(Map<String, AttributeValue> item, String key) {
    Long l = nLong(item, key);
    if (l == null) return null;
    if (l > Integer.MAX_VALUE || l < Integer.MIN_VALUE) return null;
    return l.intValue();
  }

  public static Boolean bool(Map<String, AttributeValue> item, String key) {
    if (item == null) return null;
    AttributeValue v = item.get(key);
    if (v == null) return null;
    return v.getBOOL();
  }

  public static Map<String, AttributeValue> m(Map<String, AttributeValue> item, String key) {
    if (item == null) return null;
    AttributeValue v = item.get(key);
    if (v == null) return null;
    return v.getM();
  }
}
