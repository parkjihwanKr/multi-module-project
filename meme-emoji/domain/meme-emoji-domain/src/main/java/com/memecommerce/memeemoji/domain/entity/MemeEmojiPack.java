package com.memecommerce.memeemoji.domain.entity;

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
  private final BigDecimal amount;
  private final BigDecimal price;
  private final BigDecimal fee;
  private final MemeEmojiPackStatus status;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final boolean isDeleted;
  private final Instant deletedAt;
  private final Long ver;
  private final String ownerSub;
  private final String emojiIllustrator;
  private final boolean draftApprovedByAdmin;
  private final boolean draftApprovedByIllustrator;
  private final boolean draftRejected;
  private final boolean finalApprovedByAdmin;
  private final boolean finalApprovedByOwner;
  private final boolean finalRejected;
  private final MemeEmojiPackCancelReason reason;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;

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

  @DynamoDbAttribute("amount")
  public BigDecimal getAmount() { return amount; }

  @DynamoDbAttribute("price")
  public BigDecimal getPrice() { return price; }

  @DynamoDbAttribute("fee")
  public BigDecimal getFee() { return fee; }

  @DynamoDbSecondaryPartitionKey(indexNames = STATUS_CREATED_AT_INDEX)
  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(MemeEmojiPackStatusConverter.class)
  public MemeEmojiPackStatus getStatus() { return status; }

  @DynamoDbSecondarySortKey(indexNames = {STATUS_CREATED_AT_INDEX, OWNER_SUB_CREATED_AT_INDEX})
  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getCreatedAt() { return createdAt; }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() { return updatedAt; }

  @DynamoDbAttribute("isDeleted")
  public boolean getIsDeleted() { return isDeleted; }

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
  public boolean getDraftApprovedByAdmin() { return draftApprovedByAdmin; }

  @DynamoDbAttribute("draftApprovedByIllustrator")
  public boolean getDraftApprovedByIllustrator() { return draftApprovedByIllustrator; }

  @DynamoDbAttribute("draftRejected")
  public boolean getDraftRejected() { return draftRejected; }

  @DynamoDbAttribute("finalApprovedByAdmin")
  public boolean getFinalApprovedByAdmin() { return finalApprovedByAdmin; }

  @DynamoDbAttribute("finalApprovedByOwner")
  public boolean getFinalApprovedByOwner() { return finalApprovedByOwner; }

  @DynamoDbAttribute("finalRejected")
  public boolean getFinalRejected() { return finalRejected; }

  @DynamoDbAttribute("reason")
  @DynamoDbConvertedBy(MemeEmojiPackCancelReasonConverter.class)
  public MemeEmojiPackCancelReason getReason() { return reason; }

  public static final class Builder {
    private String id;
    private String memeId;
    private String emojiId;
    private String name;
    private String description;
    private String details;
    private List<MemeEmojiImageRef> memeEmojiImageRefs = List.of();
    private BigDecimal amount;
    private BigDecimal price;
    private BigDecimal fee;
    private MemeEmojiPackStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private boolean isDeleted;
    private Instant deletedAt;
    private Long ver;
    private String ownerSub;
    private String emojiIllustrator;
    private boolean draftApprovedByAdmin;
    private boolean draftApprovedByIllustrator;
    private boolean draftRejected;
    private boolean finalApprovedByAdmin;
    private boolean finalApprovedByOwner;
    private boolean finalRejected;
    private MemeEmojiPackCancelReason reason;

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
    public Builder amount(BigDecimal v) { this.amount = v; return this; }
    public Builder price(BigDecimal v) { this.price = v; return this; }
    public Builder fee(BigDecimal v) { this.fee = v; return this; }
    public Builder status(MemeEmojiPackStatus v) { this.status = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder isDeleted(boolean v) { this.isDeleted = v; return this; }
    public Builder deletedAt(Instant v) { this.deletedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }
    public Builder ownerSub(String v) { this.ownerSub = v; return this; }
    public Builder emojiIllustrator(String v) { this.emojiIllustrator = v; return this; }
    public Builder draftApprovedByAdmin(boolean v) { this.draftApprovedByAdmin = v; return this; }
    public Builder draftApprovedByIllustrator(boolean v) { this.draftApprovedByIllustrator = v; return this; }
    public Builder draftRejected(boolean v) { this.draftRejected = v; return this; }
    public Builder finalApprovedByAdmin(boolean v) { this.finalApprovedByAdmin = v; return this; }
    public Builder finalApprovedByOwner(boolean v) { this.finalApprovedByOwner = v; return this; }
    public Builder finalRejected(boolean v) { this.finalRejected = v; return this; }
    public Builder reason(MemeEmojiPackCancelReason v) { this.reason = v; return this; }

    public MemeEmojiPack build() {
      return new MemeEmojiPack(
          id, memeId, emojiId, name, description, details, amount, price, fee,
          status, createdAt, updatedAt,
          isDeleted, deletedAt, ver, ownerSub, emojiIllustrator,
          draftApprovedByAdmin, draftApprovedByIllustrator, draftRejected,
          finalApprovedByAdmin, finalApprovedByOwner, finalRejected, reason,
          memeEmojiImageRefs);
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
        .amount(amount)
        .price(price)
        .fee(fee)
        .status(status)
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
        .reason(reason);
  }
}
