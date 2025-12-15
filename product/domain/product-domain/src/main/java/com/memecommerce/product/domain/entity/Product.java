package com.memecommerce.product.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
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
 * - 기본 테이블 키:
 *   - PK: id (HASH)
 * - GSI 매핑 (요청 사양과 일치):
 *   1) UserSubIndex
 *      - PK: userSub
 *      - SK: statusCreatedAt   // status + "#" + createdAt(정렬가능 문자열) 파생 컬럼
 *   2) UserSubCreatedAtIndex
 *      - 용도 : '판매자의 상품 리스트 페이지 조회(size = 20)'
 *      - PK: userSub
 *      - SK: createdAt (N; epoch millis)
 *   3) StatusCreatedAtIndex
 *      - 용도 : '모든 사용자가 상품 리스트 전체 페이지 조회(size = 20)'
 *      - PK: status
 *      - SK: createdAt (N; epoch millis)
 *   4) StatusPriceIndex
 *      - PK: status
 *      - SK: price (N)
 *   5) UpdatedAtIndex
 *      - PK: status
 *      - SK: updatedAt (N; epoch millis)
 */
@DynamoDbImmutable(builder = Product.Builder.class)
public final class Product {

  private final String id;            // 테이블 PK (HASH)
  private final String userSub;       // GSI: UserSubIndex의 PK
  private final String name;          // GSI: NameIndex의 PK
  private final String description;

  private final BigDecimal price;           // GSI: StatusPriceIndex의 SK
  private final Long quantity;

  private final ProductStatus status;        // 여러 GSI의 PK (Status* 계열, UpdatedAtIndex 등)
  private final Instant createdAt;    // 여러 GSI의 SK (NameIndex, StatusCreatedAtIndex)
  private final Instant updatedAt;    // GSI: UpdatedAtIndex의 SK

  private final boolean certVisibility;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final List<FileRef> imageList;
  private final List<FileRef> certificates;
  private final String statusCreatedAt;
  private final Long ver;
  private final String ownerNickname;
  public Product(
      String id, String userSub, String name,
      String description, BigDecimal price, Long quantity,
      ProductStatus status, Instant createdAt, Instant updatedAt,
      boolean certVisibility, List<FileRef> imageList,
      List<FileRef> certificates, String coverImageKey,
      List<String> imageKeyList, List<String> certificateKeyList,
      String statusCreatedAt, Long ver, String ownerNickname) {
    this.id = id;
    this.userSub = userSub;
    this.name = name;
    this.description = description;
    this.price = price;
    this.quantity = quantity;
    this.status = status;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.certVisibility = certVisibility;
    this.imageList = imageList;
    this.certificates = certificates;
    this.coverImageKey = coverImageKey;
    this.imageKeyList = imageKeyList;
    this.certificateKeyList = certificateKeyList;
    this.statusCreatedAt = statusCreatedAt;
    this.ver = ver;
    this.ownerNickname = ownerNickname;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("userSub")
  @DynamoDbSecondaryPartitionKey(indexNames = { "UserSubCreatedAtIndex" })
  public String getUserSub() { return userSub; }

  @DynamoDbAttribute("statusCreatedAt")
  @DynamoDbSecondarySortKey(indexNames = { "UserSubIndex" })
  public String getStatusCreatedAt() { return statusCreatedAt; }

  @DynamoDbAttribute("name")
  public String getName() { return name; }

  @DynamoDbAttribute("createdAt")
  @DynamoDbSecondarySortKey(
      indexNames = { "UserSubCreatedAtIndex", "StatusCreatedAtIndex" })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(ProductStatusConverter.class)
  @DynamoDbSecondaryPartitionKey(indexNames = {
      "StatusCreatedAtIndex", "StatusPriceIndex", "UpdatedAtIndex"
  })
  public ProductStatus getStatus() { return status; }

  @DynamoDbAttribute("price")
  @DynamoDbSecondarySortKey(indexNames = { "StatusPriceIndex" })
  public BigDecimal getPrice() { return price; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbSecondarySortKey(indexNames = { "UpdatedAtIndex" })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbAttribute("description")
  public String getDescription() { return description; }

  @DynamoDbAttribute("quantity")
  public Long getQuantity() { return quantity; }

  @DynamoDbAttribute("certVisibility")
  public boolean isCertVisibility() { return certVisibility; }

  @DynamoDbAttribute("imageList")
  public List<FileRef> getImageList() { return imageList; }

  @DynamoDbAttribute("certificates")
  public List<FileRef> getCertificates() { return certificates; }

  @DynamoDbAttribute("coverImageKey")
  public String getCoverImageKey() { return coverImageKey; }

  @DynamoDbAttribute("certificateKeyList")
  public List<String> getCertificateKeyList() {
    return certificateKeyList;
  }

  @DynamoDbAttribute("imageKeyList")
  public List<String> getImageKeyList() {
    return imageKeyList;
  }

  @DynamoDbVersionAttribute
  public Long getVer(){
    return this.ver;
  }

  @DynamoDbAttribute("ownerNickname")
  public String getOwnerNickname(){
    return ownerNickname;
  }
  public static final class Builder {
    private String id, userSub, name, description, statusCreatedAt;
    private ProductStatus status;
    private BigDecimal price;
    private Long quantity, ver;
    private Instant createdAt, updatedAt;
    private boolean certVisibility;
    private List<FileRef> imageList, certificates;
    private String coverImageKey;
    private List<String> imageKeyList;
    private List<String> certificateKeyList;
    private String ownerNickname;
    public Builder() {}

    public Builder id(String v) { this.id = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder name(String v) { this.name = v; return this; }
    public Builder description(String v) { this.description = v; return this; }
    public Builder price(BigDecimal v) { this.price = v; return this; }
    public Builder quantity(Long v) { this.quantity = v; return this; }
    public Builder status(ProductStatus v) { this.status = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder certVisibility(boolean v) { this.certVisibility = v; return this; }
    public Builder imageList(List<FileRef> v) { this.imageList = v; return this; }
    public Builder certificates(List<FileRef> v) { this.certificates = v; return this; }
    public Builder statusCreatedAt(String v) { this.statusCreatedAt = v; return this; }
    public Builder coverImageKey(String v) {this.coverImageKey = v; return this;}
    public Builder imageKeyList(List<String> v) {this.imageKeyList = v; return this;}
    public Builder certificateKeyList(List<String> v) {this.certificateKeyList = v; return this;}
    public Builder ver(Long v) { this.ver = v; return this;}
    public Builder ownerNickname(String v) { this.ownerNickname = v; return this;}
    private String buildStatusCreatedAt() {
      if (status == null || createdAt == null)
        return statusCreatedAt;
      long ts = createdAt.toEpochMilli();
      return status.getCode() + "#" + ts;
    }

    public static Builder builder() {
      return new Builder();
    }

    public Product build() {
      String derived = (this.statusCreatedAt != null) ? this.statusCreatedAt : buildStatusCreatedAt();
      return new Product(
          id, userSub, name, description, price, quantity, status,
          createdAt, updatedAt, certVisibility, imageList, certificates,
          coverImageKey, imageKeyList, certificateKeyList, derived, ver, ownerNickname);
    }
  }

  @DynamoDbImmutable(builder = Product.FileRef.Builder.class)
  public static final class FileRef {
    private final String filePk;
    private final String fileSk;
    private final String type;

    public FileRef(String filePk, String fileSk, String type) {
      this.filePk = filePk;
      this.fileSk = fileSk;
      this.type = type;
    }

    @DynamoDbAttribute("filePk")
    public String getFilePk(){ return filePk; }

    @DynamoDbAttribute("fileSk")
    public String getFileSk(){ return fileSk; }

    @DynamoDbAttribute("type")
    public String getType(){ return type; }

    public static final class Builder {
      private String filePk, fileSk, type;
      public Builder() {}
      public Builder filePk(String v){ this.filePk=v; return this; }
      public Builder fileSk(String v){ this.fileSk=v; return this; }
      public Builder type(String v){ this.type=v; return this; }
      public static Builder builder() {
        return new Builder();
      }
      public FileRef build(){
        return new FileRef(filePk, fileSk, type);
      }
    }
  }
}
