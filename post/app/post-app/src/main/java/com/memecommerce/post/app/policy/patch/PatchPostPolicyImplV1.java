package com.memecommerce.post.app.policy.patch;

import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import java.util.Locale;

public class PatchPostPolicyImplV1 implements PatchPostPolicy {

  private static final String ADMIN = "ADMIN";
  private static final String ROLE_UNDER = "ROLE_";
  @Override
  public void validatePatch(
      PostAccessLevel beforeAccessLevel,
      String role,
      boolean owner,
      PostAccessLevel nextAccessLevel,
      Boolean pinned) {
    // 1) 게시글 소유자가 아니고 관리자도 아니면 수정 불가
    if (!owner && !ADMIN.equals(normalizeRole(role)))
      throw new PostCustomException(PostExceptionCode.UNAUTHORIZED_CREATE_OR_UPDATE);

    // 2) 기존 게시글 접근 레벨 기준으로 현재 사용자가 접근 가능한지 검증
    PostAccessLevel.canAccess(beforeAccessLevel, role);

    // 3) 접근 레벨 변경 요청이 있으면 변경 대상 접근 레벨의 CRUD 권한 검증
    if (nextAccessLevel != null) PostAccessLevel.canCrud(nextAccessLevel, role);

    // 4) 고정 게시글 설정은 관리자만 가능
    if (Boolean.TRUE.equals(pinned) && !ADMIN.equals(normalizeRole(role)))
      throw new PostCustomException(PostExceptionCode.UNAUTHORIZED_CREATE_OR_UPDATE);

  }

  private static String normalizeRole(String role) {
    // 1) 역할 값이 없으면 null 반환
    if (role == null || role.isBlank()) return null;

    // 2) 역할 값을 대문자 기준으로 정규화
    String normalized = role.trim().toUpperCase(Locale.ROOT);

    // 3) ROLE_ 접두사가 있으면 제거 후 반환
    return normalized.startsWith(ROLE_UNDER)
        ? normalized.substring(ROLE_UNDER.length())
        : normalized;
  }
}