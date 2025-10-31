package com.memecommerce.product.domain.query;

import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Value;

/**
 * ProductPageQuery
 *
 * <역할>
 * - "어떤 GSI로 조회할지"와 "그 인덱스에서 사용할 키 조건/정렬/범위"를 함께 담는 쿼리 DTO.
 * - 서비스/레포지토리 계층에서 이 힌트를 기준으로 분기하여 최적의 QueryEnhancedRequest를 구성.
 *
 * <지원 인덱스> (테이블 스키마 기준)
 *  1) UserSubIndex            : PK=userSub, SK=statusCreatedAt(status + "#" + createdAt ISO)
 *  2) NameIndex               : PK=name,    SK=createdAt (N: epochMillis)
 *  3) StatusCreatedAtIndex    : PK=status,  SK=createdAt (N)
 *  4) StatusPriceIndex        : PK=status,  SK=price     (N)
 *  5) UpdatedAtIndex          : PK=status,  SK=updatedAt (N)
 *  + (옵션) SCAN               : 인덱스가 애매하면 테이블 스캔 + 필터 (권장 X)
 *
 * <필드 사용 가이드>
 * - index           : 어느 인덱스를 탈지 명시 (필수)
 * - asc             : true=오름차순, false=내림차순 (기본 null → 레포지토리에서 기본값 적용)
 * - page            : 페이지네이션 (size/cursor)
 *
 * - UserSubIndex    : userSub(필수) + statusPrefix(선택) + createdFrom/to(선택)
 *   * statusPrefix  : "ON_SALE#" 처럼 status 접두사. (statusCreatedAt이 "STATUS#ISO" 형태일 때 begins_with 조건)
 *   * createdFrom/to: createdAt(epochMillis) 범위. statusPrefix와 조합해 커서/범위를 구성할 수 있음.
 */
@Value
@Builder
public class ProductPageQuery {
  // 어떤 인덱스를 탈지 명시
  ProductIndexHint index;

  Boolean asc;

  // 공통 페이지네이션
  PageRequest page;

  String userSub;          // PK
  String statusPrefix;     // SK 접두사 (예: "ON_SALE#") → begins_with(SK, statusPrefix)
  Long createdFrom;        // createdAt epoch millis (SK 뒷부분과 범위 조합)
  Long createdTo;

  String name;             // PK (=기존 namePrefix가 아닌, 정확한 name PK)
  String namePrefix;       // (선택) SCAN/보조 조건으로 이름 접두 검색이 꼭 필요할 때만 사용

  String status;           // PK
  Long priceFrom;
  Long priceTo;

  Long updatedFrom;
  Long updatedTo;

  // ────────────────────────────── SCAN 전용(권장 X) ─────────────────────────────────────────────────────────
  String scanUserSub;
  String scanStatus;
  String scanNamePrefix;

  /**
   * 레포지토리에서 사용할 간단한 헬퍼들 (선택)
   * - 각 인덱스가 요구하는 최소 키 유효성 판단에 사용 가능
   */
  public boolean isUserSubIndex() { return index == ProductIndexHint.USER_SUB; }
  public boolean isNameIndex() { return index == ProductIndexHint.NAME; }
  public boolean isStatusCreatedAtIndex() { return index == ProductIndexHint.STATUS_CREATED_AT; }
  public boolean isStatusPriceIndex() { return index == ProductIndexHint.STATUS_PRICE; }
  public boolean isUpdatedAtIndex() { return index == ProductIndexHint.STATUS_UPDATED_AT; }
  public boolean isScan() { return index == ProductIndexHint.SCAN; }
}
