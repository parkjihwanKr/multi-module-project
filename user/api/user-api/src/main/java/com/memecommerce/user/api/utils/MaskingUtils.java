package com.memecommerce.user.api.utils;

import com.memecommerce.common.warmup.gateway.GatewayHttpRequest;
import java.util.Map;

public class MaskingUtils {

  public static String maskPhone(String p) {
    if (p == null || p.isBlank()) return null;
    // 010-1234-5678, 01012345678 모두 대응
    String digits = p.replaceAll("\\D", "");
    if (digits.length() < 7) return "***";                    // 너무 짧으면 통합 마스킹
    return digits.replaceAll("^(\\d{3})(\\d+)(\\d{4})$", "$1****$3");
  }

  public static String maskGeneric(String s) {  // 닉네임/주소 등
    if (s == null) return null;
    if (s.isBlank()) return "***";
    int len = s.length();
    int keep = Math.min(3, Math.max(1, len / 3));
    if (len <= keep) return "***";
    return s.substring(0, keep) + "*".repeat(Math.max(3, len - keep));
  }
}
