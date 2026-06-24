package com.memecommerce.memeemoji.infra.ddb.entity;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackCancelReason;
import com.memecommerce.memeemoji.infra.ddb.converter.CatalogTagListConverter;
import com.memecommerce.memeemoji.infra.ddb.converter.MemeEmojiPackCancelReasonConverter;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.infra.ddb.converter.MemeEmojiPackStatusConverter;
import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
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

@DynamoDbImmutable(builder = MemeEmojiPackDdbEntity.Builder.class)
public final class MemeEmojiPackDdbEntity {

  public static final String STATUS_CREATED_AT_INDEX = "StatusCreatedAtIndex";
  public static final String OWNER_SUB_CREATED_AT_INDEX = "OwnerSubCreatedAtIndex";

  private final String id;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final String details;
  private final BigDecimal price;
  private final BigDecimal fee;
  private final MemeEmojiPackStatus status;
  private final MemeEmojiPackStatus previousStatus;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Boolean isDeleted;
  private final Instant deletedAt;
  private final Long ver;
  private final String ownerSub;
  private final String emojiIllustrator;
  private final Boolean draftApprovedByAdmin;
  private final Boolean draftApprovedByIllustrator;
  private final Boolean draftRejected;
  private final Boolean finalApprovedByAdmin;
  private final Boolean finalApprovedByOwner;
  private final Boolean finalRejected;
  private final MemeEmojiPackCancelReason reason;
  private final List<MemeEmojiImageRefDdbEntity> memeEmojiImageRefs;
  private final List<CatalogTag> tags;
  private final Boolean searchable;
  private final Long searchBoostScore;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final Integer requestLimit;

  private MemeEmojiPackDdbEntity(
      String id,
      String memeId,
      String emojiId,
      String name,
      String description,
      String details,
      BigDecimal price,
      BigDecimal fee,
      MemeEmojiPackStatus status,
      MemeEmojiPackStatus previousStatus,
      Instant createdAt,
      Instant updatedAt,
      Boolean isDeleted,
      Instant deletedAt,
      Long ver,
      String ownerSub,
      String emojiIllustrator,
      Boolean draftApprovedByAdmin,
      Boolean draftApprovedByIllustrator,
      Boolean draftRejected,
      Boolean finalApprovedByAdmin,
      Boolean finalApprovedByOwner,
      Boolean finalRejected,
      MemeEmojiPackCancelReason reason,
      List<MemeEmojiImageRefDdbEntity> memeEmojiImageRefs,
      List<CatalogTag> tags,
      Boolean searchable,
      Long searchBoostScore,
      Instant saleStartAt,
      Instant saleEndAt,
      Integer requestLimit
  ) {
    this.id = id;
    this.memeId = memeId;
    this.emojiId = emojiId;
    this.name = name;
    this.description = description;
    this.details = details;
    this.price = price;
    this.fee = fee;
    this.status = status;
    this.previousStatus = previousStatus;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.isDeleted = isDeleted;
    this.deletedAt = deletedAt;
    this.ver = ver;
    this.ownerSub = ownerSub;
    this.emojiIllustrator = emojiIllustrator;
    this.draftApprovedByAdmin = draftApprovedByAdmin;
    this.draftApprovedByIllustrator = draftApprovedByIllustrator;
    this.draftRejected = draftRejected;
    this.finalApprovedByAdmin = finalApprovedByAdmin;
    this.finalApprovedByOwner = finalApprovedByOwner;
    this.finalRejected = finalRejected;
    this.reason = reason;
    this.memeEmojiImageRefs = immutableList(memeEmojiImageRefs);
    this.tags = immutableList(tags);
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.requestLimit = requestLimit;
  }

  public static MemeEmojiPackDdbEntity from(MemeEmojiPack domain) {
    return builder()
        .id(domain.getId())
        .memeId(domain.getMemeId())
        .emojiId(domain.getEmojiId())
        .name(domain.getName())
        .description(domain.getDescription())
        .details(domain.getDetails())
        .price(domain.getPrice())
        .fee(domain.getFee())
        .status(domain.getStatus())
        .previousStatus(domain.getPreviousStatus())
        .createdAt(domain.getCreatedAt())
        .updatedAt(domain.getUpdatedAt())
        .isDeleted(domain.getIsDeleted())
        .deletedAt(domain.getDeletedAt())
        .ver(domain.getVer())
        .ownerSub(domain.getOwnerSub())
        .emojiIllustrator(domain.getEmojiIllustrator())
        .draftApprovedByAdmin(domain.getDraftApprovedByAdmin())
        .draftApprovedByIllustrator(domain.getDraftApprovedByIllustrator())
        .draftRejected(domain.getDraftRejected())
        .finalApprovedByAdmin(domain.getFinalApprovedByAdmin())
        .finalApprovedByOwner(domain.getFinalApprovedByOwner())
        .finalRejected(domain.getFinalRejected())
        .reason(domain.getReason())
        .memeEmojiImageRefs(toDdbImageRefs(domain.getMemeEmojiImageRefs()))
        .tags(domain.getTags())
        .searchable(domain.isSearchable())
        .searchBoostScore(domain.getSearchBoostScore())
        .saleStartAt(domain.getSaleStartAt())
        .saleEndAt(domain.getSaleEndAt())
        .requestLimit(domain.getRequestLimit())
        .build();
  }

  public MemeEmojiPack toDomain() {
    return MemeEmojiPack.builder()
        .id(id)
        .memeId(memeId)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .details(details)
        .price(price)
        .fee(fee)
        .status(status)
        .previousStatus(previousStatus)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .isDeleted(isDeleted)
        .deletedAt(deletedAt)
        .ver(ver)
        .ownerSub(ownerSub)
        .emojiIllustrator(emojiIllustrator)
        .draftApprovedByAdmin(draftApprovedByAdmin)
        .draftApprovedByIllustrator(draftApprovedByIllustrator)
        .draftRejected(draftRejected)
        .finalApprovedByAdmin(finalApprovedByAdmin)
        .finalApprovedByOwner(finalApprovedByOwner)
        .finalRejected(finalRejected)
        .reason(reason)
        .memeEmojiImageRefs(toDomainImageRefs(memeEmojiImageRefs))
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .requestLimit(requestLimit)
        .build();
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("memeId")
  public String getMemeId() {
    return memeId;
  }

  @DynamoDbAttribute("emojiId")
  public String getEmojiId() {
    return emojiId;
  }

  @DynamoDbAttribute("name")
  public String getName() {
    return name;
  }

  @DynamoDbAttribute("description")
  public String getDescription() {
    return description;
  }

  @DynamoDbAttribute("details")
  public String getDetails() {
    return details;
  }

  @DynamoDbAttribute("price")
  public BigDecimal getPrice() {
    return price;
  }

  @DynamoDbAttribute("fee")
  public BigDecimal getFee() {
    return fee;
  }

  @DynamoDbSecondaryPartitionKey(indexNames = STATUS_CREATED_AT_INDEX)
  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(MemeEmojiPackStatusConverter.class)
  public MemeEmojiPackStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("previousStatus")
  @DynamoDbConvertedBy(MemeEmojiPackStatusConverter.class)
  public MemeEmojiPackStatus getPreviousStatus() {
    return previousStatus;
  }

  @DynamoDbSecondarySortKey(indexNames = {
      STATUS_CREATED_AT_INDEX,
      OWNER_SUB_CREATED_AT_INDEX
  })
  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbAttribute("isDeleted")
  public Boolean getIsDeleted() {
    return isDeleted;
  }

  @DynamoDbAttribute("deletedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getDeletedAt() {
    return deletedAt;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
  }

  @DynamoDbSecondaryPartitionKey(indexNames = OWNER_SUB_CREATED_AT_INDEX)
  @DynamoDbAttribute("ownerSub")
  public String getOwnerSub() {
    return ownerSub;
  }

  @DynamoDbAttribute("emojiIllustrator")
  public String getEmojiIllustrator() {
    return emojiIllustrator;
  }

  @DynamoDbAttribute("draftApprovedByAdmin")
  public Boolean getDraftApprovedByAdmin() {
    return draftApprovedByAdmin;
  }

  @DynamoDbAttribute("draftApprovedByIllustrator")
  public Boolean getDraftApprovedByIllustrator() {
    return draftApprovedByIllustrator;
  }

  @DynamoDbAttribute("draftRejected")
  public Boolean getDraftRejected() {
    return draftRejected;
  }

  @DynamoDbAttribute("finalApprovedByAdmin")
  public Boolean getFinalApprovedByAdmin() {
    return finalApprovedByAdmin;
  }

  @DynamoDbAttribute("finalApprovedByOwner")
  public Boolean getFinalApprovedByOwner() {
    return finalApprovedByOwner;
  }

  @DynamoDbAttribute("finalRejected")
  public Boolean getFinalRejected() {
    return finalRejected;
  }

  @DynamoDbAttribute("reason")
  @DynamoDbConvertedBy(MemeEmojiPackCancelReasonConverter.class)
  public MemeEmojiPackCancelReason getReason() {
    return reason;
  }

  @DynamoDbAttribute("memeEmojiImageRefs")
  public List<MemeEmojiImageRefDdbEntity> getMemeEmojiImageRefs() {
    return memeEmojiImageRefs;
  }

  @DynamoDbAttribute("tags")
  @DynamoDbConvertedBy(CatalogTagListConverter.class)
  public List<CatalogTag> getTags() {
    return tags;
  }

  @DynamoDbAttribute("searchable")
  public Boolean isSearchable() {
    return searchable;
  }

  @DynamoDbAttribute("searchBoostScore")
  public Long getSearchBoostScore() {
    return searchBoostScore;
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

  @DynamoDbAttribute("requestLimit")
  public Integer getRequestLimit() {
    return requestLimit;
  }

  public static Builder builder() {
    return new Builder();
  }

  private static List<MemeEmojiImageRefDdbEntity> toDdbImageRefs(
      List<MemeEmojiImageRef> values
  ) {
    if (values == null) {
      return List.of();
    }

    return values.stream()
        .map(MemeEmojiImageRefDdbEntity::from)
        .toList();
  }

  private static List<MemeEmojiImageRef> toDomainImageRefs(
      List<MemeEmojiImageRefDdbEntity> values
  ) {
    if (values == null) {
      return List.of();
    }

    return values.stream()
        .map(MemeEmojiImageRefDdbEntity::toDomain)
        .toList();
  }

  private static <T> List<T> immutableList(List<T> values) {
    return values == null ? List.of() : List.copyOf(values);
  }

  public static final class Builder {

    private String id;
    private String memeId;
    private String emojiId;
    private String name;
    private String description;
    private String details;
    private BigDecimal price;
    private BigDecimal fee;
    private MemeEmojiPackStatus status;
    private MemeEmojiPackStatus previousStatus;
    private Instant createdAt;
    private Instant updatedAt;
    private Boolean isDeleted;
    private Instant deletedAt;
    private Long ver;
    private String ownerSub;
    private String emojiIllustrator;
    private Boolean draftApprovedByAdmin;
    private Boolean draftApprovedByIllustrator;
    private Boolean draftRejected;
    private Boolean finalApprovedByAdmin;
    private Boolean finalApprovedByOwner;
    private Boolean finalRejected;
    private MemeEmojiPackCancelReason reason;
    private List<MemeEmojiImageRefDdbEntity> memeEmojiImageRefs;
    private List<CatalogTag> tags;
    private Boolean searchable;
    private Long searchBoostScore;
    private Instant saleStartAt;
    private Instant saleEndAt;
    private Integer requestLimit;

    public Builder() {
    }

    public Builder id(String value) {
      this.id = value;
      return this;
    }

    public Builder memeId(String value) {
      this.memeId = value;
      return this;
    }

    public Builder emojiId(String value) {
      this.emojiId = value;
      return this;
    }

    public Builder name(String value) {
      this.name = value;
      return this;
    }

    public Builder description(String value) {
      this.description = value;
      return this;
    }

    public Builder details(String value) {
      this.details = value;
      return this;
    }

    public Builder price(BigDecimal value) {
      this.price = value;
      return this;
    }

    public Builder fee(BigDecimal value) {
      this.fee = value;
      return this;
    }

    public Builder status(MemeEmojiPackStatus value) {
      this.status = value;
      return this;
    }

    public Builder previousStatus(MemeEmojiPackStatus value) {
      this.previousStatus = value;
      return this;
    }

    public Builder createdAt(Instant value) {
      this.createdAt = value;
      return this;
    }

    public Builder updatedAt(Instant value) {
      this.updatedAt = value;
      return this;
    }

    public Builder isDeleted(Boolean value) {
      this.isDeleted = value;
      return this;
    }

    public Builder deletedAt(Instant value) {
      this.deletedAt = value;
      return this;
    }

    public Builder ver(Long value) {
      this.ver = value;
      return this;
    }

    public Builder ownerSub(String value) {
      this.ownerSub = value;
      return this;
    }

    public Builder emojiIllustrator(String value) {
      this.emojiIllustrator = value;
      return this;
    }

    public Builder draftApprovedByAdmin(Boolean value) {
      this.draftApprovedByAdmin = value;
      return this;
    }

    public Builder draftApprovedByIllustrator(Boolean value) {
      this.draftApprovedByIllustrator = value;
      return this;
    }

    public Builder draftRejected(Boolean value) {
      this.draftRejected = value;
      return this;
    }

    public Builder finalApprovedByAdmin(Boolean value) {
      this.finalApprovedByAdmin = value;
      return this;
    }

    public Builder finalApprovedByOwner(Boolean value) {
      this.finalApprovedByOwner = value;
      return this;
    }

    public Builder finalRejected(Boolean value) {
      this.finalRejected = value;
      return this;
    }

    public Builder reason(MemeEmojiPackCancelReason value) {
      this.reason = value;
      return this;
    }

    public Builder memeEmojiImageRefs(List<MemeEmojiImageRefDdbEntity> values) {
      this.memeEmojiImageRefs = values;
      return this;
    }

    public Builder tags(List<CatalogTag> values) {
      this.tags = values;
      return this;
    }

    public Builder searchable(Boolean value) {
      this.searchable = value;
      return this;
    }

    public Builder searchBoostScore(Long value) {
      this.searchBoostScore = value;
      return this;
    }

    public Builder saleStartAt(Instant value) {
      this.saleStartAt = value;
      return this;
    }

    public Builder saleEndAt(Instant value) {
      this.saleEndAt = value;
      return this;
    }

    public Builder requestLimit(Integer value) {
      this.requestLimit = value;
      return this;
    }

    public MemeEmojiPackDdbEntity build() {
      return new MemeEmojiPackDdbEntity(
          id,
          memeId,
          emojiId,
          name,
          description,
          details,
          price,
          fee,
          status,
          previousStatus,
          createdAt,
          updatedAt,
          isDeleted,
          deletedAt,
          ver,
          ownerSub,
          emojiIllustrator,
          draftApprovedByAdmin,
          draftApprovedByIllustrator,
          draftRejected,
          finalApprovedByAdmin,
          finalApprovedByOwner,
          finalRejected,
          reason,
          memeEmojiImageRefs,
          tags,
          searchable,
          searchBoostScore,
          saleStartAt,
          saleEndAt,
          requestLimit
      );
    }
  }
}