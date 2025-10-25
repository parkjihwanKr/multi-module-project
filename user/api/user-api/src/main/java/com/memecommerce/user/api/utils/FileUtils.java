package com.memecommerce.user.api.utils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 파일 검증 유틸.
 * - HEAD/GetObject 없이, 클라이언트가 전달한 메타(key, contentType, size)만으로 정책 검증
 * - 태깅/실제 S3 I/O는 서비스 단계(예: replaceRoleProof)에서 수행
 */
public final class FileUtils {

  // 정책은 필요 시 외부에서 주입 가능하게 바꿔도 됨
  private static final Set<String> ALLOWED_CT =
      Set.of("image/png", "image/jpeg", "application/pdf");
  private static final long MAX_BYTES = 10 * 1024 * 1024L; // 10MB

  private FileUtils() {}

  /** 클라이언트가 보낸 메타로만 1~3개 파일을 검증한다. (네트워크 I/O 없음) */
  public static List<UploadedFile> validateFilesNoHead(
      List<com.memecommerce.user.api.dto.UserRequestDto.PatchRoleDto.FileMeta> metas) {

    if (metas == null || metas.isEmpty() || metas.size() > 3) {
      throw new IllegalArgumentException("1~3 files required");
    }

    List<UploadedFile> out = new ArrayList<>(metas.size());
    for (var m : metas) {
      String key = m.getKey();
      String ct  = m.getContentType();
      long   sz  = m.getSize();

      // 1) key 기본 유효성
      if (key == null || key.isBlank() || key.contains("..")) {
        throw new IllegalArgumentException("Invalid key");
      }

      // 2) 파일명(leaf) 간단 패턴 체크(선택): UUID.ext (확장자 1~8자)
      String leaf = key.substring(key.lastIndexOf('/') + 1);
      if (!leaf.matches("^[A-Za-z0-9._\\-]{3,200}$")) {
        throw new IllegalArgumentException("Invalid filename: " + leaf);
      }

      // 3) 타입/크기 정책 체크
      if (!isAllowed(ct, sz)) {
        throw new IllegalArgumentException("Invalid file: ct=" + ct + ", size=" + sz);
      }

      // 통과 → 그대로 반환(네트워크 I/O 없음)
      out.add(new UploadedFile(key, ct, sz));
    }

    // 4) 중복 키 방지
    var set = new HashSet<>(out.stream().map(UploadedFile::key).toList());
    if (set.size() != out.size()) {
      throw new IllegalArgumentException("Duplicate file keys");
    }

    return out;
  }

  private static boolean isAllowed(String ct, long size) {
    return ct != null && ALLOWED_CT.contains(ct) && size > 0 && size <= MAX_BYTES;
  }

  /** 유틸 결과로 돌려줄 최소 메타 모델 */
  public record UploadedFile(String key, String contentType, long size) {}

  public static boolean isNotEmptyAndSizeGreaterThanInput(
      List<String> fileKeys, int input){
    return fileKeys != null && !fileKeys.isEmpty() && fileKeys.size() <= input;
  }
}
