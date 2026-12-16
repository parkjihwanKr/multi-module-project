package com.memecommerce.chatbot.domain.exception;

import com.memecommerce.common.domain.DomainHttpStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ChatExceptionCode {
  INVALID_CHATBOT(DomainHttpStatus.BAD_REQUEST.getValue(), "CHATBOT-INVALID-ID", "지원하지 않는 챗봇입니다."),
  INVALID_MESSAGE(DomainHttpStatus.BAD_REQUEST.getValue(), "CHATBOT-INVALID-MESSAGE", "질문은 필수이며 1000자 이하여야 합니다."),
  INVALID_MODE(DomainHttpStatus.BAD_REQUEST.getValue(), "CHATBOT-INVALID-MODE", "지원하지 않는 챗봇 요청 유형입니다."),
  INVALID_SOURCE_TYPE(DomainHttpStatus.BAD_REQUEST.getValue(), "CHATBOT-INVALID-SOURCE-TYPE", "지원하지 않는 상품 유형입니다."),
  INVALID_STATUS(DomainHttpStatus.BAD_REQUEST.getValue(), "CHATBOT-INVALID-STATUS", "판매 중 또는 판매 예정 상태만 검색할 수 있습니다."),
  INVALID_FILTER(DomainHttpStatus.BAD_REQUEST.getValue(), "CHATBOT-INVALID-FILTER", "검색 조건이 올바르지 않습니다. 항목별 최대 10개까지 입력할 수 있습니다."),
  INVALID_CATALOG_ID(DomainHttpStatus.BAD_REQUEST.getValue(), "CHATBOT-INVALID-CATALOG-ID", "카탈로그 ID가 올바르지 않습니다."),
  INVALID_METADATA(DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "CHATBOT-INVALID-METADATA", "검색 메타데이터는 1KB 이하여야 합니다."),
  CLASSIFICATION_FAILED(DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "CHATBOT-CLASSIFICATION-FAILED", "질문 유형을 분류하지 못했습니다."),
  SEARCH_FAILED(DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "CHATBOT-SEARCH-FAILED", "상품 검색을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요."),
  GUIDE_FAILED(DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "CHATBOT-GUIDE-FAILED", "이용 안내를 가져오지 못했습니다. 잠시 후 다시 시도해 주세요."),
  INDEX_FAILED(DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "CHATBOT-INDEX-FAILED", "검색 문서 색인을 처리하지 못했습니다."),
  CONTRACT_FAILED(DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "CHATBOT-CONTRACT-FAILED", "챗봇 데이터 형식이 올바르지 않습니다."),
  CONFIGURATION_FAILED(DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "CHATBOT-CONFIGURATION-FAILED", "챗봇 설정을 확인할 수 없습니다."),
  INVALID_BODY(DomainHttpStatus.BAD_REQUEST.getValue(), "CHATBOT-INVALID-BODY", "요청 본문이 없거나 너무 큽니다."),
  INVALID_JSON(DomainHttpStatus.BAD_REQUEST.getValue(), "CHATBOT-INVALID-JSON", "요청 본문이 올바른 JSON 형식이 아닙니다."),
  OPERATION_FAILED(DomainHttpStatus.INTERNAL_SERVER_ERROR.getValue(), "CHATBOT-OPERATION-FAILED", "답변을 가져오지 못했습니다. 잠시 후 다시 시도해 주세요.");

  private final int httpStatus;
  private final String errorCode;
  private final String message;

}
