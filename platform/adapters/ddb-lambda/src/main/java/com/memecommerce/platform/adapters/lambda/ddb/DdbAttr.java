package com.memecommerce.platform.adapters.lambda.ddb;

import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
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

  public static List<String> ss(Map<String, AttributeValue> item, String key) {
    if (item == null) return Collections.emptyList();
    AttributeValue v = item.get(key);
    if (v == null || v.getL() == null) return Collections.emptyList();

    List<String> out = new ArrayList<>();
    for (AttributeValue av : v.getL()) {
      if (av != null && av.getS() != null) out.add(av.getS());
    }
    return out;
  }
}
