package com.memecommerce.file.app.event.constants;

/** 파일 이벤트 처리에서 생성하는 알림의 표현 및 중복 방지 키 규칙이다. */
public final class FileEventNotificationConstants {

  public static final String SYSTEM_SUB = "system";

  public static final String PRODUCT_DRAFT_TITLE = "상품 초안이 등록되었습니다.";
  public static final String PRODUCT_DRAFT_MESSAGE = "%s님의 '%s' 초안이 검토 대기 상태로 등록되었습니다.";
  public static final String PRODUCT_DRAFT_DEDUPE_KEY = "product-draft-created:%s";

  public static final String EMOJI_DRAFT_TITLE = "이모지 초안이 등록되었습니다.";
  public static final String EMOJI_DRAFT_MESSAGE = "'%s' 이모지 초안이 등록되었습니다.";
  public static final String EMOJI_DRAFT_DEDUPE_KEY = "emoji-draft-created:%s";

  public static final String ROLE_PROOF_FILES_TITLE = "권한 증빙 문서가 등록되었습니다.";
  public static final String ROLE_PROOF_FILES_MESSAGE = "%s 권한 증빙 문서가 등록 또는 수정되었습니다.";
  public static final String ROLE_PROOF_FILES_DEDUPE_KEY = "role-proof-files:%s:%s";

  public static final String MEME_EMOJI_FINALS_TITLE = "밈모지 최종안이 제출되었습니다.";
  public static final String MEME_EMOJI_FINALS_MESSAGE = "밈모지 최종안이 제출되어 검토 대기 상태입니다.";
  public static final String MEME_EMOJI_FINALS_DEDUPE_KEY = "meme-emoji-finals-submitted:%s";

  public static final String PROMOTION_DRAFT_TITLE = "프로모션 등록 검토 요청";
  public static final String PROMOTION_DRAFT_MESSAGE = "%s님의 '%s' 프로모션 등록을 검토해 주세요.";
  public static final String PROMOTION_DRAFT_DEDUPE_KEY = "promotion-draft-admin:%s:%s";

  private FileEventNotificationConstants() {}
}
