package com.memecommerce.product.domain.query;

import com.memecommerce.common.pagination.PageRequest;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lombok.Getter;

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
@Getter
public final class ProductPageQuery {

  // --- 핵심 쿼리 힌트 ---
  private final ProductIndexHint index; // 기본 STATUS_CREATED_AT
  private final boolean asc;            // false = 최신순

  // --- 페이지네이션 ---
  private final PageRequest page;       // size/cursor 보관

  // --- 필터/키 조건 ---
  private final boolean mine;           // "내 상품" 뷰 여부
  private final String userSub;         // USER_SUB 인덱스용 PK
  private final String status;          // STATUS_* 인덱스용 PK(equals)
  private final String statusPrefix;    // (권장 X) 상태 접두 기반 begins_with 설계일 때만
  private final String name;            // NAME 인덱스 PK
  private final String namePrefix;      // 이름 접두 검색 필요 시
  private final Long priceFrom;
  private final Long priceTo;
  private final Long createdFrom;
  private final Long createdTo;
  private final Long updatedFrom;
  private final Long updatedTo;

  private ProductPageQuery(Builder b) {
    this.index = Objects.requireNonNull(b.index, "index");
    this.asc = b.asc;
    this.page = Objects.requireNonNull(b.page, "page");
    this.mine = b.mine;
    this.userSub = b.userSub;
    this.status = b.status;
    this.statusPrefix = b.statusPrefix;
    this.name = b.name;
    this.namePrefix = b.namePrefix;
    this.priceFrom = b.priceFrom;
    this.priceTo = b.priceTo;
    this.createdFrom = b.createdFrom;
    this.createdTo = b.createdTo;
    this.updatedFrom = b.updatedFrom;
    this.updatedTo = b.updatedTo;
  }

  public static ProductPageQuery from(Map<String,String> q, String subIfAny) {
    Builder b = new Builder();

    // 1) 기본값/파싱
    ProductIndexHint idx
        = parseIndexOrDefault(get(q,"index"),
        ProductIndexHint.STATUS_CREATED_AT);
    boolean asc = parseBoolOr(get(q,"asc"), false);
    int size = clamp(parseIntOr(get(q,"size"), 20), 1, 100);
    boolean mine = parseBoolOr(get(q,"mine"), false);
    String cursor = nullToEmpty(get(q,"cursor"));

    b.index(idx)
        .asc(asc)
        .page(PageRequest.builder()
            .size(size)
            .cursor(cursor)
            .build())
        .mine(mine)
        .userSub(mine ? subIfAny : null);

    b.status(nullIfBlank(get(q,"status")));
    b.statusPrefix(nullIfBlank(get(q,"statusPrefix")));
    b.name(nullIfBlank(get(q,"name")));
    b.namePrefix(nullIfBlank(get(q,"namePrefix")));
    b.priceFrom(parseLongOr(get(q,"priceFrom"), null));
    b.priceTo(parseLongOr(get(q,"priceTo"), null));
    b.createdFrom(parseLongOr(get(q,"createdFrom"), null));
    b.createdTo(parseLongOr(get(q,"createdTo"), null));
    b.updatedFrom(parseLongOr(get(q,"updatedFrom"), null));
    b.updatedTo(parseLongOr(get(q,"updatedTo"), null));

    // 2) 정규화 & 검증
    normalizeDefaults(b);
    validateCompatibility(b);

    return b.build();
  }

  private static void normalizeDefaults(Builder b) {
    if (b.mine) {
      // 내 상품: 인덱스 강제 USER_SUB, status류는 무시
      b.index(ProductIndexHint.USER_SUB);
      b.status(null);
      b.statusPrefix(null);
    } else {
      // 공개 리스트: 인덱스 강제 STATUS_CREATED_AT, status 기본 ON_SALE
      b.index(ProductIndexHint.STATUS_CREATED_AT);
      if (isBlank(b.status)) b.status("ON_SALE");
    }
  }

  private static void validateCompatibility(Builder b) {
    // 인덱스별 필수/금지
    if (b.index == ProductIndexHint.USER_SUB) {
      if (isBlank(b.userSub)) {
        throw new IllegalArgumentException("userSub is required when index=USER_SUB (mine=true).");
      }
      if (notBlank(b.status) || notBlank(b.statusPrefix)) {
        throw new IllegalArgumentException("status filters are not allowed for USER_SUB index.");
      }
    }
    if (b.index == ProductIndexHint.STATUS_CREATED_AT && isBlank(b.status)) {
      if (isBlank(b.status)) {
        throw new IllegalArgumentException("status is required when index=STATUS_CREATED_AT (public list).");
      }
      if (notBlank(b.statusPrefix)) {
        throw new IllegalArgumentException("statusPrefix is not allowed on STATUS_CREATED_AT (PK equality only).");
      }
    }

    // 범위 논리
    if (b.priceFrom != null && b.priceTo != null && b.priceFrom > b.priceTo) {
      throw new IllegalArgumentException("priceFrom must be <= priceTo.");
    }
    if (b.createdFrom != null && b.createdTo != null && b.createdFrom > b.createdTo) {
      throw new IllegalArgumentException("createdFrom must be <= createdTo.");
    }
    if (b.updatedFrom != null && b.updatedTo != null && b.updatedFrom > b.updatedTo) {
      throw new IllegalArgumentException("updatedFrom must be <= updatedTo.");
    }
  }

  // --------- 유틸 ----------
  private static String get(Map<String,String> q, String k){ return q == null ? null : q.get(k); }
  private static String nullIfBlank(String s){ return (s==null || s.isBlank()) ? null : s.trim(); }
  private static String nullToEmpty(String s){ return s==null ? "" : s; }
  private static boolean isBlank(String s){ return s==null || s.isBlank(); }
  private static boolean notBlank(String s){ return !isBlank(s); }
  private static int parseIntOr(String s, int fb){
    if (s==null || s.isBlank()) return fb;
    try { return Integer.parseInt(s.trim()); } catch (Exception e) { return fb; }
  }
  private static Long parseLongOr(String s, Long fb){
    if (s==null || s.isBlank()) return fb;
    try { return Long.parseLong(s.trim()); } catch (Exception e) { return fb; }
  }
  private static boolean parseBoolOr(String s, boolean fb){
    return (s==null || s.isBlank()) ? fb : Boolean.parseBoolean(s.trim());
  }
  private static int clamp(int v, int min, int max){ return Math.max(min, Math.min(max, v)); }

  public static final class Builder {
    private ProductIndexHint index;
    private boolean asc;
    private PageRequest page;
    private boolean mine;
    private String userSub;
    private String status, statusPrefix, name, namePrefix;
    private Long priceFrom, priceTo, createdFrom, createdTo, updatedFrom, updatedTo;

    public Builder index(ProductIndexHint v){ this.index=v; return this; }
    public Builder asc(boolean v){ this.asc=v; return this; }
    public Builder page(PageRequest v){ this.page=v; return this; }
    public Builder mine(boolean v){ this.mine=v; return this; }
    public Builder userSub(String v){ this.userSub=v; return this; }
    public Builder status(String v){ this.status=v; return this; }
    public Builder statusPrefix(String v){ this.statusPrefix=v; return this; }
    public Builder name(String v){ this.name=v; return this; }
    public Builder namePrefix(String v){ this.namePrefix=v; return this; }
    public Builder priceFrom(Long v){ this.priceFrom=v; return this; }
    public Builder priceTo(Long v){ this.priceTo=v; return this; }
    public Builder createdFrom(Long v){ this.createdFrom=v; return this; }
    public Builder createdTo(Long v){ this.createdTo=v; return this; }
    public Builder updatedFrom(Long v){ this.updatedFrom=v; return this; }
    public Builder updatedTo(Long v){ this.updatedTo=v; return this; }
    public ProductPageQuery build(){ return new ProductPageQuery(this); }
  }

  private static ProductIndexHint parseIndexOrDefault(String s, ProductIndexHint fallback) {
    if (s == null || s.isBlank()) return fallback;

    // 1) 정규화: 대문자 + 공백/하이픈 → 언더스코어
    String norm = s.trim()
        .toUpperCase(Locale.ROOT)
        .replace('-', '_')
        .replace(' ', '_');

    // 2) 흔한 별칭 보정(선택)
    //   - 필요 없으면 이 스위치는 제거해도 됨
    switch (norm) {
      case "STATUS":
      case "STATUS_CREATED":
      case "CREATED_AT_STATUS":
        norm = "STATUS_CREATED_AT"; break;
      case "USER":
      case "USER_SUB_CREATED_AT":
      case "USER_CREATED":
        norm = "USER_SUB"; break;
      case "UPDATED":
      case "STATUS_UPDATE":
      case "STATUS_UPDATE_AT":
        norm = "STATUS_UPDATED_AT"; break;
      // PRICE/NAME는 그대로 매칭될 가능성이 높음
    }

    try {
      return ProductIndexHint.valueOf(norm);
    } catch (IllegalArgumentException ex) {
      return fallback;
    }
  }
}