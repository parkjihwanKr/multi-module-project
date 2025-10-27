package com.memecommerce.common.utils;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class FileExts {
  private FileExts() {}

  /* --- MIME ↔ EXT 매핑 --- */
  private static final Map<String, String> MIME_TO_EXT = Map.ofEntries(
      Map.entry("image/jpeg", "jpg"),
      Map.entry("image/png",  "png"),
      Map.entry("image/webp", "webp"),
      Map.entry("image/gif",  "gif"),
      Map.entry("application/pdf", "pdf")
  );

  private static final Map<String, String> EXT_TO_MIME = Map.ofEntries(
      Map.entry("jpg",  "image/jpeg"),
      Map.entry("jpeg", "image/jpeg"),
      Map.entry("png",  "image/png"),
      Map.entry("webp", "image/webp"),
      Map.entry("gif",  "image/gif"),
      Map.entry("pdf",  "application/pdf")
  );

  private static final Set<String> IMAGE_MIME_SET = Set.of(
      "image/jpeg", "image/png", "image/webp", "image/gif"
  );

  private static final Set<String> IMAGE_EXT_SET = Set.of(
      "jpg", "jpeg", "png", "webp", "gif"
  );

  // 무조건 pdf 확장자만 허용
  private static final String ALLOWED_DOC_MIME = "application/pdf";

  private static final String DOC = "pdf";

  /** key 에서 확장자 추출 (소문자), 없으면 empty */
  public static Optional<String> fromKey(String key) {
    if (key == null) return Optional.empty();
    int i = key.lastIndexOf('.');
    if (i < 0 || i == key.length() - 1) return Optional.empty();
    return Optional.of(key.substring(i + 1).toLowerCase(Locale.ROOT));
  }

  /** contentType(MIME) 에서 확장자 유추 */
  public static Optional<String> fromContentType(String ct) {
    if (ct == null) return Optional.empty();
    return Optional.ofNullable(MIME_TO_EXT.get(ct.toLowerCase(Locale.ROOT)));
  }

  /** key 우선, 없으면 contentType 으로 best-effort */
  public static Optional<String> bestEffort(String key, String ct) {
    return fromKey(key).map(FileExts::normalizeExt).or(() -> fromContentType(ct));
  }

  /** 확장자 정규화: jpeg → jpg 같은 축약 */
  public static String normalizeExt(String ext) {
    if (ext == null) return null;
    String e = ext.toLowerCase(Locale.ROOT);
    return switch (e) {
      case "jpeg" -> "jpg";
      default -> e;
    };
  }

  /** 확장자로 MIME 얻기 (알 수 없으면 empty) */
  public static Optional<String> toContentType(String ext) {
    if (ext == null) return Optional.empty();
    return Optional.ofNullable(
        EXT_TO_MIME.get(ext.toLowerCase(Locale.ROOT)));
  }

  /** 이미지 MIME 인가? */
  public static boolean isImageMime(String contentType) {
    return contentType != null
        && IMAGE_MIME_SET.contains(contentType.toLowerCase(Locale.ROOT));
  }

  public static boolean isDocMime(String contentType) {
    return contentType != null
        && ALLOWED_DOC_MIME.contains(
            contentType.toLowerCase(Locale.ROOT));
  }

  /** 이미지 확장자인가? */
  public static boolean isImageExt(String ext) {
    return ext != null
        && IMAGE_EXT_SET.contains(ext.toLowerCase(Locale.ROOT));
  }

  public static boolean isDocExt(String ext) {
    return ext != null
        && DOC.contains(ext.toLowerCase(Locale.ROOT));
  }

  /** key/ct 기준으로 이미지인지 best-effort 판단 */
  public static boolean isImage(String key, String contentType) {
    if (isImageMime(contentType)) return true;
    return bestEffort(key, contentType).map(FileExts::isImageExt).orElse(false);
  }

  /** 업로드 전 검증: 이미지 MIME 허용 여부 */
  public static boolean isAllowedImageMime(String contentType) {
    return isImageMime(contentType);
  }

  public static boolean isAllowedDocMime(String contentType) {
    return isDocMime(contentType);
  }

  /**
   * 이미지 업로드용 정규화 결과(표준 확장자 & MIME) 계산.
   * - key/ct 중 가능한 정보로 베스트 매칭
   * - 이미지가 아니면 IllegalArgumentException
   */
  public static NormalizedImage normalizeImageOrThrow(String key, String contentType) {
    // 1) 이미지 여부 판단
    if (!isImage(key, contentType)) {
      throw new IllegalArgumentException("Not an image: key=" + key + ", contentType=" + contentType);
    }

    // 2) 표준 확장자 계산 (key 우선, 없으면 MIME)
    String ext = bestEffort(key, contentType)
        .map(FileExts::normalizeExt)
        .filter(FileExts::isImageExt)
        .orElseThrow(() -> new IllegalArgumentException("Unknown image extension"));

    // 3) 표준 MIME 계산 (ext 우선, 없으면 입력 MIME)
    String mime = toContentType(ext).orElseGet(() -> {
      if (isImageMime(contentType)) return contentType.toLowerCase(Locale.ROOT);
      // 여기까지 오기 드뭄
      throw new IllegalArgumentException("Unknown image content-type");
    });

    return new NormalizedImage(ext, mime);
  }

  /** 이미지 정규화 결과 DTO */
  public record NormalizedImage(String ext, String contentType) {}
}
