package com.memecommerce.product.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.domain.catalog.CatalogTagListConverter;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

/**
 * Product 엔티티 (DynamoDB Enhanced Client - Immutable)
 *
 * A안 적용:
 * - Product에는 파일 "참조 객체(FileRef)"를 저장하지 않는다.
 * - DynamoDB에는 오직 S3 key 문자열(coverImageKey, imageKeyList, certificateKeyList)만 저장한다.
 * - FileRef/파일 메타 조립은 조회 응답(View) 계층에서 필요 시 수행한다.
 *
 * 검색 확장:
 * - tags: OpenSearch 검색 키워드 확장용 태그 목록
 * - searchable: 검색 노출 여부
 * - searchBoostScore: 검색/노출 가중치 점수
 *
 * - 기본 테이블 키:
 *   - PK: id (HASH)
 * - GSI 매핑:
 *   1) UserSubIndex
 *      - PK: userSub
 *      - SK: statusCreatedAt   // status + "#" + createdAt(epoch millis)
 *   2) UserSubCreatedAtIndex
 *      - PK: userSub
 *      - SK: createdAt (N; epoch millis)
 *   3) StatusCreatedAtIndex
 *      - PK: status
 *      - SK: createdAt (N; epoch millis)
 *   4) StatusPriceIndex
 *      - PK: status
 *      - SK: price (N)
 *   5) UpdatedAtIndex
 *      - PK: status
 *      - SK: updatedAt (N; epoch millis)
 *   6) NameIndex
 *      - PK: name
 */
@DynamoDbImmutable(builder = Product.Builder.class)
public final class Product {

  private final String id;                 // 테이블 PK (HASH)
  private final String userSub;            // GSI: UserSubCreatedAtIndex PK, UserSubIndex PK
  private final String name;               // GSI: NameIndex PK
  private final String description;

  private final BigDecimal price;          // GSI: StatusPriceIndex SK
  private final ProductCategory categories;
  private final ProductColor color;
  private final ProductSize size;
  private final List<CatalogTag> tags;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final Long viewCount;

  private final ProductStatus status;      // 여러 GSI의 PK (Status* 계열, UpdatedAtIndex 등)
  private final Instant createdAt;         // 여러 GSI의 SK
  private final Instant updatedAt;         // GSI: UpdatedAtIndex SK
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  private final boolean certVisibility;

  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;

  private final String statusCreatedAt;
  private final ProductStatus previousStatus;
  private final Long ver;
  private final String ownerNickname;

  public Product(
      String id,
      String userSub,
      String name,
      String description,
      BigDecimal price,
      ProductCategory categories,
      ProductColor color,
      ProductSize size,
      List<CatalogTag> tags,
      boolean searchable,
      Long searchBoostScore,
      Long viewCount,
      ProductStatus status,
      Instant createdAt,
      Instant updatedAt,
      Instant saleStartAt,
      Instant saleEndAt,
      boolean certVisibility,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      String statusCreatedAt,
      ProductStatus previousStatus,
      Long ver,
      String ownerNickname
  ) {
    this.id = id;
    this.userSub = userSub;
    this.name = name;
    this.description = description;
    this.price = price;
    this.categories = categories;
    this.color = color;
    this.size = size;
    this.tags = tags;
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.viewCount = viewCount;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.certVisibility = certVisibility;
    this.coverImageKey = coverImageKey;
    this.imageKeyList = imageKeyList;
    this.certificateKeyList = certificateKeyList;
    this.statusCreatedAt = statusCreatedAt;
    this.previousStatus = previousStatus;
    this.ver = ver;
    this.ownerNickname = ownerNickname;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("userSub")
  @DynamoDbSecondaryPartitionKey(indexNames = { "UserSubCreatedAtIndex", "UserSubIndex" })
  public String getUserSub() {
    return userSub;
  }

  @DynamoDbAttribute("statusCreatedAt")
  @DynamoDbSecondarySortKey(indexNames = { "UserSubIndex" })
  public String getStatusCreatedAt() {
    return statusCreatedAt;
  }

  @DynamoDbAttribute("name")
  @DynamoDbSecondaryPartitionKey(indexNames = { "NameIndex" })
  public String getName() {
    return name;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbSecondarySortKey(indexNames = { "UserSubCreatedAtIndex", "StatusCreatedAtIndex" })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(ProductStatusConverter.class)
  @DynamoDbSecondaryPartitionKey(indexNames = {
      "StatusCreatedAtIndex", "StatusPriceIndex", "UpdatedAtIndex"
  })
  public ProductStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("categories")
  @DynamoDbConvertedBy(ProductCategoryConverter.class)
  public ProductCategory getCategory() {
    return categories;
  }

  @DynamoDbAttribute("color")
  @DynamoDbConvertedBy(ProductColorConverter.class)
  public ProductColor getColor() {
    return color;
  }

  @DynamoDbAttribute("size")
  @DynamoDbConvertedBy(ProductSizeConverter.class)
  public ProductSize getSize() {
    return size;
  }

  @DynamoDbAttribute("tags")
  @DynamoDbConvertedBy(CatalogTagListConverter.class)
  public List<CatalogTag> getTags() {
    return tags;
  }

  @DynamoDbAttribute("searchable")
  public boolean isSearchable() {
    return searchable;
  }

  @DynamoDbAttribute("searchBoostScore")
  public Long getSearchBoostScore() {
    return searchBoostScore;
  }

  @DynamoDbAttribute("viewCount")
  public Long getViewCount() {
    return viewCount;
  }

  @DynamoDbAttribute("previousStatus")
  @DynamoDbConvertedBy(ProductStatusConverter.class)
  public ProductStatus getPreviousStatus() {
    return previousStatus;
  }

  @DynamoDbAttribute("price")
  @DynamoDbSecondarySortKey(indexNames = { "StatusPriceIndex" })
  public BigDecimal getPrice() {
    return price;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbSecondarySortKey(indexNames = { "UpdatedAtIndex" })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbAttribute("saleStartAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getSaleStartAt() {
    return saleStartAt;
  }

  @DynamoDbAttribute("saleEndAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getSaleEndAt() {
    return saleEndAt;
  }

  @DynamoDbAttribute("description")
  public String getDescription() {
    return description;
  }

  @DynamoDbAttribute("certVisibility")
  public boolean isCertVisibility() {
    return certVisibility;
  }

  @DynamoDbAttribute("coverImageKey")
  public String getCoverImageKey() {
    return coverImageKey;
  }

  @DynamoDbAttribute("imageKeyList")
  public List<String> getImageKeyList() {
    return imageKeyList;
  }

  @DynamoDbAttribute("certificateKeyList")
  public List<String> getCertificateKeyList() {
    return certificateKeyList;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return this.ver;
  }

  @DynamoDbAttribute("ownerNickname")
  public String getOwnerNickname() {
    return ownerNickname;
  }

  public static final class Builder {
    private String id, userSub, name, description, statusCreatedAt;
    private ProductStatus status;
    private ProductStatus previousStatus;
    private ProductCategory categories;
    private ProductColor color;
    private ProductSize size;
    private List<CatalogTag> tags;
    private BigDecimal price;
    private Long searchBoostScore;
    private Long viewCount;
    private Long ver;
    private Instant createdAt, updatedAt, saleStartAt, saleEndAt;
    private boolean searchable;
    private boolean certVisibility;

    private String coverImageKey;
    private List<String> imageKeyList;
    private List<String> certificateKeyList;

    private String ownerNickname;

    public Builder() {}

    public Builder id(String v) {
      this.id = v;
      return this;
    }

    public Builder userSub(String v) {
      this.userSub = v;
      return this;
    }

    public Builder name(String v) {
      this.name = v;
      return this;
    }

    public Builder description(String v) {
      this.description = v;
      return this;
    }

    public Builder price(BigDecimal v) {
      this.price = v;
      return this;
    }

    public Builder categories(ProductCategory v) {
      this.categories = v;
      return this;
    }

    public Builder color(ProductColor v) {
      this.color = v;
      return this;
    }

    public Builder size(ProductSize v) {
      this.size = v;
      return this;
    }

    public Builder tags(List<CatalogTag> v) {
      this.tags = v;
      return this;
    }

    public Builder searchable(boolean v) {
      this.searchable = v;
      return this;
    }

    public Builder searchBoostScore(Long v) {
      this.searchBoostScore = v;
      return this;
    }

    public Builder viewCount(Long v) {
      this.viewCount = v;
      return this;
    }

    public Builder status(ProductStatus v) {
      this.status = v;
      return this;
    }

    public Builder previousStatus(ProductStatus v) {
      this.previousStatus = v;
      return this;
    }

    public Builder createdAt(Instant v) {
      this.createdAt = v;
      return this;
    }

    public Builder updatedAt(Instant v) {
      this.updatedAt = v;
      return this;
    }

    public Builder saleStartAt(Instant v) {
      this.saleStartAt = v;
      return this;
    }

    public Builder saleEndAt(Instant v) {
      this.saleEndAt = v;
      return this;
    }

    public Builder certVisibility(boolean v) {
      this.certVisibility = v;
      return this;
    }

    public Builder coverImageKey(String v) {
      this.coverImageKey = v;
      return this;
    }

    public Builder imageKeyList(List<String> v) {
      this.imageKeyList = v;
      return this;
    }

    public Builder certificateKeyList(List<String> v) {
      this.certificateKeyList = v;
      return this;
    }

    public Builder statusCreatedAt(String v) {
      this.statusCreatedAt = v;
      return this;
    }

    public Builder ver(Long v) {
      this.ver = v;
      return this;
    }

    public Builder ownerNickname(String v) {
      this.ownerNickname = v;
      return this;
    }

    private String buildStatusCreatedAt() {
      if (status == null || createdAt == null) {
        return statusCreatedAt;
      }

      long ts = createdAt.toEpochMilli();
      return status.getCode() + "#" + ts;
    }

    public static Builder builder() {
      return new Builder();
    }

    public Product build() {
      String derived = (this.statusCreatedAt != null) ? this.statusCreatedAt : buildStatusCreatedAt();

      return new Product(
          id, userSub, name, description, price, categories, color, size, tags,
          searchable, searchBoostScore, viewCount, status, createdAt, updatedAt, saleStartAt, saleEndAt,
          certVisibility, coverImageKey, imageKeyList, certificateKeyList, derived,
          previousStatus, ver, ownerNickname);
    }
  }
}
