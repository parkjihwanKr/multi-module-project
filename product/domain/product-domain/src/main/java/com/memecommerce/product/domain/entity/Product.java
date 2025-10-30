package com.memecommerce.product.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import java.util.List;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@DynamoDbImmutable(builder = Product.Builder.class)
public final class Product {

  private final String id;                 // PK
  private final String userSub;            // SK
  private final String name;
  private final String description;
  private final Long price;
  private final Long quantity;
  private final String status;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final boolean certVisibility;
  private final List<FileRef> imageList;
  private final List<FileRef> certificates;

  public Product(String id, String userSub, String name, String description,
      Long price, Long quantity, String status,
      Instant createdAt, Instant updatedAt,
      boolean certVisibility,
      List<FileRef> imageList, List<FileRef> certificates) {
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
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbSortKey
  @DynamoDbAttribute("userSub")
  public String  getUserSub() {
    return userSub;
  }
  @DynamoDbAttribute("name")
  public String  getName() {
    return name;
  }
  @DynamoDbAttribute("description")
  public String  getDescription() {
    return description;
  }
  @DynamoDbAttribute("price")
  public Long getPrice() {
    return price;
  }
  @DynamoDbAttribute("quantity")
  public Long getQuantity() {
    return quantity;
  }
  @DynamoDbAttribute("status")
  public String getStatus() {
    return status;
  }
  @DynamoDbAttribute("createdAt")
  @DynamoDbSecondarySortKey(
      indexNames = { "NameIndex", "StatusCreatedAtIndex" })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbSecondarySortKey(
      indexNames = { "UpdatedAtIndex" })
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }
  @DynamoDbAttribute("certVisibility")
  public boolean isCertVisibility(){
    return certVisibility;
  }
  @DynamoDbAttribute("imageList")
  public List<FileRef> getImageList() {
    return imageList;
  }
  @DynamoDbAttribute("certificates")
  public List<FileRef> getCertificates(){
    return certificates;
  }

  public static final class Builder {
    private String id, userSub, name, description, status;
    private Long price, quantity;
    private Instant createdAt, updatedAt;
    private boolean certVisibility;
    private List<FileRef> imageList, certificates;

    public Builder() {}

    public Builder id(String v){ this.id=v; return this; }
    public Builder userSub(String v){ this.userSub=v; return this; }
    public Builder name(String v){ this.name=v; return this; }
    public Builder description(String v){ this.description=v; return this; }
    public Builder price(Long v){ this.price=v; return this; }
    public Builder quantity(Long v){ this.quantity=v; return this; }
    public Builder status(String v){ this.status=v; return this; }
    public Builder createdAt(Instant v){ this.createdAt=v; return this; }
    public Builder updatedAt(Instant v){ this.updatedAt=v; return this; }
    public Builder certVisibility(boolean v){ this.certVisibility=v; return this; }
    public Builder imageList(List<FileRef> v){ this.imageList=v; return this; }
    public Builder certificates(List<FileRef> v){ this.certificates=v; return this; }

    public static Builder builder() {
      return new Builder();
    }

    public Product build() {
      return new Product(id, userSub, name, description, price, quantity, status,
          createdAt, updatedAt, certVisibility, imageList, certificates);
    }
  }

  // ★ 내부 클래스도 Immutable + 전용 Builder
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
    public String getFilePk(){
      return filePk;
    }
    @DynamoDbAttribute("fileSk")
    public String getFileSk(){
      return fileSk;
    }
    @DynamoDbAttribute("type")
    public String getType(){
      return type;
    }

    // ★ FileRef 전용 Builder (public static, 무인자 생성자 필요)
    public static final class Builder {
      private String filePk, fileSk, type;

      public Builder() {}

      public Builder filePk(String v){
        this.filePk=v; return this;
      }
      public Builder fileSk(String v){
        this.fileSk=v; return this;
      }
      public Builder type(String v){
        this.type=v; return this;
      }

      public static Builder builder() {
        return new Builder();
      }
      public FileRef build(){ return new FileRef(filePk, fileSk, type); }
    }
  }
}
