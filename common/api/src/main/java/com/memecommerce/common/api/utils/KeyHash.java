package com.memecommerce.common.api.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class KeyHash {
  private KeyHash() {}

  /** 환경변수에서 pepper를 읽어 HMAC-SHA256으로 해시 후 앞 nBytes를 base64url 로 인코딩 */
  public static String hashId(String raw, String pepperEnvVar, int nBytes) {
    String pepper = System.getenv(pepperEnvVar);
    return hashIdWithPepper(raw, pepper, nBytes);
  }

  /** 주입된 pepper(비밀 키) 사용. pepper 가 null/blank 면 순수 SHA-256 로 폴백 */
  public static String hashIdWithPepper(String raw, String pepper, int nBytes) {
    if (raw == null || raw.isBlank()) return "na";
    String normalized = normalizeStable(raw);

    byte[] digest = (pepper != null && !pepper.isBlank())
        ? hmacSha256(pepper, normalized)
        : sha256(normalized);

    byte[] slice = Arrays.copyOf(digest, Math.max(8, Math.min(32, nBytes))); // 8~32 바이트
    // URL-safe, padding 없음 → 경로에 안전
    return Base64.getUrlEncoder().withoutPadding().encodeToString(slice);
  }

  /** 사람이 보기 좋게 16진수로도 원하면 이 메서드를 사용 */
  public static String hashHex(String raw, String pepperEnvVar, int nBytes) {
    String pepper = System.getenv(pepperEnvVar);
    byte[] digest = (pepper != null && !pepper.isBlank())
        ? hmacSha256(pepper, normalizeStable(raw))
        : sha256(normalizeStable(raw));
    byte[] slice = Arrays.copyOf(digest, Math.max(8, Math.min(32, nBytes)));
    StringBuilder sb = new StringBuilder(slice.length * 2);
    for (byte b : slice) sb.append(String.format("%02x", b));
    return sb.toString();
  }

  // ── 내부 구현 ────────────────────────────────────────────────────────────────
  private static String normalizeStable(String s) {
    // 한글/기호 정규화(NFKC), 앞뒤 공백 제거, 다중 공백 1칸, 소문자
    String n = Normalizer.normalize(s.trim(), Normalizer.Form.NFKC);
    n = n.replaceAll("\\s+", " ");
    n = n.toLowerCase(Locale.ROOT);
    return n;
  }

  private static byte[] hmacSha256(String key, String data) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(
          key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    } catch (Exception e) {
      throw new IllegalStateException("HMAC-SHA256 failed", e);
    }
  }

  private static byte[] sha256(String data) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      return md.digest(data.getBytes(StandardCharsets.UTF_8));
    } catch (Exception e) {
      throw new IllegalStateException("SHA-256 failed", e);
    }
  }
}