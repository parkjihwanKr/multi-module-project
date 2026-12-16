package com.memecommerce.product.domain.query;

import com.memecommerce.common.pagination.PageRequest;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import lombok.Getter;

/**
 * Product page query hint.
 *
 * <p>This object carries the target index and key/range/filter hints for product page queries.
 */
@Getter
public final class ProductPageQuery {

  private final ProductIndexHint index;
  private final boolean asc;
  private final PageRequest page;
  private final boolean mine;
  private final String userSub;
  private final String status;
  private final String statusPrefix;
  private final String name;
  private final String namePrefix;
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

  public static ProductPageQuery from(Map<String, String> q, String subIfAny) {
    Builder b = new Builder();

    ProductIndexHint idx = parseIndexOrDefault(get(q, "index"), ProductIndexHint.STATUS_CREATED_AT);
    boolean asc = parseBoolOr(get(q, "asc"), false);
    int size = clamp(parseIntOr(get(q, "size"), 20), 1, 100);
    boolean mine = parseBoolOr(get(q, "mine"), false);
    String cursor = nullToEmpty(get(q, "cursor"));

    b.index(idx)
        .asc(asc)
        .page(PageRequest.builder().size(size).cursor(cursor).build())
        .mine(mine)
        .userSub(mine ? subIfAny : null);

    b.status(nullIfBlank(get(q, "status")));
    b.statusPrefix(nullIfBlank(get(q, "statusPrefix")));
    b.name(nullIfBlank(get(q, "name")));
    b.namePrefix(nullIfBlank(get(q, "namePrefix")));
    b.priceFrom(parseLongOr(get(q, "priceFrom"), null));
    b.priceTo(parseLongOr(get(q, "priceTo"), null));
    b.createdFrom(parseLongOr(get(q, "createdFrom"), null));
    b.createdTo(parseLongOr(get(q, "createdTo"), null));
    b.updatedFrom(parseLongOr(get(q, "updatedFrom"), null));
    b.updatedTo(parseLongOr(get(q, "updatedTo"), null));

    normalizeDefaults(b);
    validateCompatibility(b);

    return b.build();
  }

  private static void normalizeDefaults(Builder b) {
    if (b.mine) {
      b.index(ProductIndexHint.USER_SUB);
      b.status(null);
      b.statusPrefix(null);
      return;
    }

    b.index(ProductIndexHint.STATUS_CREATED_AT);
    if (isBlank(b.status)) {
      b.status("ON_SALE");
    }
  }

  private static void validateCompatibility(Builder b) {
    if (b.index == ProductIndexHint.USER_SUB) {
      if (isBlank(b.userSub)) {
        throw new IllegalArgumentException("userSub is required when index=USER_SUB (mine=true).");
      }
      if (notBlank(b.status) || notBlank(b.statusPrefix)) {
        throw new IllegalArgumentException("status filters are not allowed for USER_SUB index.");
      }
    }

    if (b.index == ProductIndexHint.STATUS_CREATED_AT) {
      if (isBlank(b.status)) {
        throw new IllegalArgumentException(
            "status is required when index=STATUS_CREATED_AT (public list).");
      }
      if (notBlank(b.statusPrefix)) {
        throw new IllegalArgumentException(
            "statusPrefix is not allowed on STATUS_CREATED_AT (PK equality only).");
      }
    }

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

  private static String get(Map<String, String> q, String k) {
    return q == null ? null : q.get(k);
  }

  private static String nullIfBlank(String s) {
    return s == null || s.isBlank() ? null : s.trim();
  }

  private static String nullToEmpty(String s) {
    return s == null ? "" : s;
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }

  private static boolean notBlank(String s) {
    return !isBlank(s);
  }

  private static int parseIntOr(String s, int fallback) {
    if (s == null || s.isBlank()) {
      return fallback;
    }
    try {
      return Integer.parseInt(s.trim());
    } catch (RuntimeException e) {
      return fallback;
    }
  }

  private static Long parseLongOr(String s, Long fallback) {
    if (s == null || s.isBlank()) {
      return fallback;
    }
    try {
      return Long.parseLong(s.trim());
    } catch (RuntimeException e) {
      return fallback;
    }
  }

  private static boolean parseBoolOr(String s, boolean fallback) {
    return s == null || s.isBlank() ? fallback : Boolean.parseBoolean(s.trim());
  }

  private static int clamp(int value, int min, int max) {
    return Math.max(min, Math.min(max, value));
  }

  public static final class Builder {
    private ProductIndexHint index;
    private boolean asc;
    private PageRequest page;
    private boolean mine;
    private String userSub;
    private String status;
    private String statusPrefix;
    private String name;
    private String namePrefix;
    private Long priceFrom;
    private Long priceTo;
    private Long createdFrom;
    private Long createdTo;
    private Long updatedFrom;
    private Long updatedTo;

    public Builder index(ProductIndexHint v) {
      this.index = v;
      return this;
    }

    public Builder asc(boolean v) {
      this.asc = v;
      return this;
    }

    public Builder page(PageRequest v) {
      this.page = v;
      return this;
    }

    public Builder mine(boolean v) {
      this.mine = v;
      return this;
    }

    public Builder userSub(String v) {
      this.userSub = v;
      return this;
    }

    public Builder status(String v) {
      this.status = v;
      return this;
    }

    public Builder statusPrefix(String v) {
      this.statusPrefix = v;
      return this;
    }

    public Builder name(String v) {
      this.name = v;
      return this;
    }

    public Builder namePrefix(String v) {
      this.namePrefix = v;
      return this;
    }

    public Builder priceFrom(Long v) {
      this.priceFrom = v;
      return this;
    }

    public Builder priceTo(Long v) {
      this.priceTo = v;
      return this;
    }

    public Builder createdFrom(Long v) {
      this.createdFrom = v;
      return this;
    }

    public Builder createdTo(Long v) {
      this.createdTo = v;
      return this;
    }

    public Builder updatedFrom(Long v) {
      this.updatedFrom = v;
      return this;
    }

    public Builder updatedTo(Long v) {
      this.updatedTo = v;
      return this;
    }

    public ProductPageQuery build() {
      return new ProductPageQuery(this);
    }
  }

  private static ProductIndexHint parseIndexOrDefault(String s, ProductIndexHint fallback) {
    if (s == null || s.isBlank()) {
      return fallback;
    }

    String norm = s.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');

    switch (norm) {
      case "STATUS":
      case "STATUS_CREATED":
      case "CREATED_AT_STATUS":
        norm = "STATUS_CREATED_AT";
        break;
      case "USER":
      case "USER_SUB_CREATED_AT":
      case "USER_CREATED":
        norm = "USER_SUB";
        break;
      case "UPDATED":
      case "STATUS_UPDATE":
      case "STATUS_UPDATE_AT":
        norm = "STATUS_UPDATED_AT";
        break;
      default:
        break;
    }

    try {
      return ProductIndexHint.valueOf(norm);
    } catch (IllegalArgumentException ex) {
      return fallback;
    }
  }
}
