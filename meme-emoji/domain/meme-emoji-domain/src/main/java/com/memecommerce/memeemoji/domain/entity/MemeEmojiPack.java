package com.memecommerce.memeemoji.domain.entity;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.domain.catalog.CatalogTagListConverter;
import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@AllArgsConstructor
@DynamoDbImmutable(builder = MemeEmojiPack.Builder.class)
public final class MemeEmojiPack {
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
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;
  private final List<CatalogTag> tags;
  private final Boolean searchable;
  private final Long searchBoostScore;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final Integer requestCount;

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() { return id; }

  @DynamoDbAttribute("memeId")
  public String getMemeId() { return memeId; }

  @DynamoDbAttribute("emojiId")
  public String getEmojiId() { return emojiId; }

  @DynamoDbAttribute("name")
  public String getName() { return name; }

  @DynamoDbAttribute("description")
  public String getDescription() { return description; }

  @DynamoDbAttribute("details")
  public String getDetails() { return details; }

  @DynamoDbAttribute("memeEmojiImageRefs")
  public List<MemeEmojiImageRef> getMemeEmojiImageRefs() {
    return memeEmojiImageRefs == null ? List.of() : List.copyOf(memeEmojiImageRefs);
  }

  public MemeEmojiImageRef getPrimaryImageRef() {
    if (memeEmojiImageRefs == null || memeEmojiImageRefs.isEmpty()) {
      return null;
    }

    return memeEmojiImageRefs.stream()
        .filter(MemeEmojiImageRef::isPrimary)
        .findFirst()
        .orElse(null);
  }

  @DynamoDbAttribute("price")
  public BigDecimal getPrice() { return price; }

  @DynamoDbAttribute("fee")
  public BigDecimal getFee() { return fee; }

  @DynamoDbSecondaryPartitionKey(indexNames = STATUS_CREATED_AT_INDEX)
  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(MemeEmojiPackStatusConverter.class)
  public MemeEmojiPackStatus getStatus() { return status; }

  @DynamoDbAttribute("previousStatus")
  @DynamoDbConvertedBy(MemeEmojiPackStatusConverter.class)
  public MemeEmojiPackStatus getPreviousStatus() { return previousStatus; }

  @DynamoDbSecondarySortKey(indexNames = {STATUS_CREATED_AT_INDEX, OWNER_SUB_CREATED_AT_INDEX})
  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbAttribute("isDeleted")
  public Boolean getIsDeleted() { return isDeleted; }

  @DynamoDbAttribute("deletedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getDeletedAt() { return deletedAt; }

  @DynamoDbVersionAttribute
  public Long getVer() { return ver; }

  @DynamoDbSecondaryPartitionKey(indexNames = OWNER_SUB_CREATED_AT_INDEX)
  @DynamoDbAttribute("ownerSub")
  public String getOwnerSub() { return ownerSub; }

  @DynamoDbAttribute("emojiIllustrator")
  public String getEmojiIllustrator() { return emojiIllustrator; }

  @DynamoDbAttribute("draftApprovedByAdmin")
  public Boolean getDraftApprovedByAdmin() { return draftApprovedByAdmin; }

  @DynamoDbAttribute("draftApprovedByIllustrator")
  public Boolean getDraftApprovedByIllustrator() { return draftApprovedByIllustrator; }

  @DynamoDbAttribute("draftRejected")
  public Boolean getDraftRejected() { return draftRejected; }

  @DynamoDbAttribute("finalApprovedByAdmin")
  public Boolean getFinalApprovedByAdmin() { return finalApprovedByAdmin; }

  @DynamoDbAttribute("finalApprovedByOwner")
  public Boolean getFinalApprovedByOwner() { return finalApprovedByOwner; }

  @DynamoDbAttribute("finalRejected")
  public Boolean getFinalRejected() { return finalRejected; }

  @DynamoDbAttribute("reason")
  @DynamoDbConvertedBy(MemeEmojiPackCancelReasonConverter.class)
  public MemeEmojiPackCancelReason getReason() { return reason; }

  @DynamoDbAttribute("tags")
  @DynamoDbConvertedBy(CatalogTagListConverter.class)
  public List<CatalogTag> getTags() {
    return tags == null ? List.of() : List.copyOf(tags);
  };

  @DynamoDbAttribute("searchable")
  public Boolean isSearchable(){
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

  @DynamoDbAttribute("requestCount")
  public Integer getRequestCount() {
    return requestCount;
  }
  
  public static final class Builder {
    private String id;
    private String memeId;
    private String emojiId;
    private String name;
    private String description;
    private String details;
    private List<MemeEmojiImageRef> memeEmojiImageRefs = List.of();
    private BigDecimal price;
    private BigDecimal fee;
    private MemeEmojiPackStatus status, previousStatus;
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
    private List<CatalogTag> tags;
    private Boolean searchable;
    private Long searchBoostScore;
    private Instant saleStartAt;
    private Instant saleEndAt;
    private Integer requestCount;

    public Builder() {}
    public static Builder builder() { return new Builder(); }
    public Builder id(String v) { this.id = v; return this; }
    public Builder memeId(String v) { this.memeId = v; return this; }
    public Builder emojiId(String v) { this.emojiId = v; return this; }
    public Builder name(String v) { this.name = v; return this; }
    public Builder description(String v) { this.description = v; return this; }
    public Builder details(String v) { this.details = v; return this; }
    public Builder memeEmojiImageRefs(List<MemeEmojiImageRef> v) {
      this.memeEmojiImageRefs = v == null ? List.of() : List.copyOf(v);
      return this;
    }
    public Builder price(BigDecimal v) { this.price = v; return this; }
    public Builder fee(BigDecimal v) { this.fee = v; return this; }
    public Builder status(MemeEmojiPackStatus v) { this.status = v; return this; }
    public Builder previousStatus(MemeEmojiPackStatus v) { this.previousStatus = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder isDeleted(Boolean v) { this.isDeleted = v; return this; }
    public Builder deletedAt(Instant v) { this.deletedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }
    public Builder ownerSub(String v) { this.ownerSub = v; return this; }
    public Builder emojiIllustrator(String v) { this.emojiIllustrator = v; return this; }
    public Builder draftApprovedByAdmin(Boolean v) { this.draftApprovedByAdmin = v; return this; }
    public Builder draftApprovedByIllustrator(Boolean v) { this.draftApprovedByIllustrator = v; return this; }
    public Builder draftRejected(Boolean v) { this.draftRejected = v; return this; }
    public Builder finalApprovedByAdmin(Boolean v) { this.finalApprovedByAdmin = v; return this; }
    public Builder finalApprovedByOwner(Boolean v) { this.finalApprovedByOwner = v; return this; }
    public Builder finalRejected(Boolean v) { this.finalRejected = v; return this; }
    public Builder reason(MemeEmojiPackCancelReason v) { this.reason = v; return this; }
    public Builder tags(List<CatalogTag> v){ this.tags = v; return this; }
    public Builder searchable(Boolean v){ this.searchable = v; return this; }
    public Builder searchBoostScore(Long v){ this.searchBoostScore = v; return this; }
    public Builder saleStartAt(Instant v){ this.saleStartAt = v; return this; }
    public Builder saleEndAt(Instant v){ this.saleEndAt = v; return this; }
    public Builder requestCount(Integer v){ this.requestCount = v; return this; }
    public MemeEmojiPack build() {
      return new MemeEmojiPack(
          id, memeId, emojiId, name, description, details, price, fee,
          status, previousStatus, createdAt, updatedAt,
          isDeleted, deletedAt, ver, ownerSub, emojiIllustrator,
          draftApprovedByAdmin, draftApprovedByIllustrator, draftRejected,
          finalApprovedByAdmin, finalApprovedByOwner, finalRejected, reason,
          memeEmojiImageRefs, tags, searchable, searchBoostScore,
          saleStartAt, saleEndAt, requestCount);
    }
  }

  public Builder toBuilder() {
    return Builder.builder()
        .id(id)
        .memeId(memeId)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .details(details)
        .memeEmojiImageRefs(memeEmojiImageRefs)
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
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .requestCount(requestCount)
        ;
  }
}
