package com.memecommerce.common.api.utils;

import com.memecommerce.common.api.dto.FileRequestDto;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 업로드 정책/검증 유틸.
 * - 허용 타입(업무 용도) 화이트리스트
 * - 허용 MIME / 확장자
 * - 최대 파일 크기
 * - 파일명/확장자 sanity check
 *
 * validate(in) 이 실패하면 IllegalArgumentException 을 던집니다.
 * (프로젝트에 Custom 예외가 있으면 해당 예외로 바꿔도 됩니다)
 */
public final class FileUtils {

  private FileUtils() {}

  /** 업로드 허용 용도(type) 화이트리스트 */
  public static final Set<String> ALLOWED_TYPES = Set.of(
      "role-doc",       // 권한 증빙 문서
      "product-asset",  // 관리자 상품 등록
      "post-asset",     // 게시글 첨부(이미지/파일)
      "profile-image"   // 프로필 이미지
  );

  public static final Set<String> ALLOWED_MIME = Set.of(
      "image/png", "image/jpeg", "image/webp", "application/pdf");

  /** 확장자 화이트리스트 – 대소문자 무시 */
  public static final Set<String> ALLOWED_EXT = Set.of(
      "png", "jpg", "jpeg", "webp", "pdf");

  public static final long MAX_SIZE_BYTES = 10 * 1024 * 1024; // 10MB

  private static final Pattern INVALID_FILENAME_CHARS = Pattern.compile("[\\p{Cntrl}]+");

  private static final int FILENAME_MIN = 1;
  private static final int FILENAME_MAX = 200;

  public static void validate(FileRequestDto.PresignDto presignDto) {
    if (presignDto == null) throw bad("input", "null");
    // type
    if (isBlank(presignDto.getType()))
      throw bad("type", "blank");
    if (!ALLOWED_TYPES.contains(presignDto.getType()))
      throw bad("type", "unsupported: " + presignDto.getType());

    // filename
    if (isBlank(presignDto.getFilename())) throw bad("filename", "blank");
    if (presignDto.getFilename().length() < FILENAME_MIN
        || presignDto.getFilename().length() > FILENAME_MAX) {
      throw bad("filename", "length out of range");
    }
    if (INVALID_FILENAME_CHARS.matcher(presignDto.getFilename()).find()) {
      throw bad("filename", "contains control chars");
    }

    // extension & MIME
    String ext = extOf(presignDto.getFilename());
    if (ext == null || !ALLOWED_EXT.contains(ext.toLowerCase())) {
      throw bad("extension", "unsupported: " + ext);
    }
    if (isBlank(presignDto.getMimeType())
        || !ALLOWED_MIME.contains(presignDto.getMimeType().toLowerCase())) {
      throw bad("mimeType", "unsupported: " + presignDto.getMimeType());
    }

    // size
    if (presignDto.getSize() <= 0)
      throw bad("size", "must be > 0");
    if (presignDto.getSize() > MAX_SIZE_BYTES)
      throw bad("size", "exceeds " + MAX_SIZE_BYTES);
  }

  /** 파일 확장자 추출(없으면 null). 마지막 점 기준, 경로 구분자/쿼리 제거 대응 */
  public static String extOf(String filename) {
    if (isBlank(filename)) return null;
    // 경로/쿼리 제거
    String base = filename;
    int q = base.indexOf('?'); if (q >= 0) base = base.substring(0, q);
    int hash = base.indexOf('#'); if (hash >= 0) base = base.substring(0, hash);
    // Windows 경로 분리자/Unix 분리자 제거
    int slash = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
    if (slash >= 0) base = base.substring(slash + 1);

    int dot = base.lastIndexOf('.');
    if (dot < 0 || dot == base.length() - 1) return null;
    return base.substring(dot + 1).toLowerCase();
  }

  private static boolean isBlank(String s) {
    return s == null || s.trim().isEmpty();
  }

  private static IllegalArgumentException bad(String field, String msg) {
    return new IllegalArgumentException("Invalid " + field + ": " + msg);
  }
}

