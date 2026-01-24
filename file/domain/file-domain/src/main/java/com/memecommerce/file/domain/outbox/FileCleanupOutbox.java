package com.memecommerce.file.domain.outbox;

import com.memecommerce.common.domain.DomainAssert;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FileCleanupOutbox {

  private final String id;
  private final Status status;
  private final String userSub;
  private final List<String> pkList;
  private final List<String> skList;
  private final Reason reason;
  private final Instant createdAt;
  private final long attempts;

  public enum Status { PENDING, PROCESSING, DONE, FAILED }
  public enum Reason { PRODUCT_CREATE_FAILED }

  public static FileCleanupOutbox pendingProductCreateFailed(
      String userSub, List<String> pkList, List<String> skList, Instant now
  ) {
    DomainAssert.requireNonBlank("userSub", userSub);
    DomainAssert.requireNonNull("pkList", pkList);
    DomainAssert.requireNonNull("skList", skList);
    DomainAssert.requireNonNull("now", now);

    return FileCleanupOutbox.builder()
        .id(UUID.randomUUID().toString())
        .status(Status.PENDING)
        .userSub(userSub)
        .pkList(pkList)
        .skList(skList)
        .reason(Reason.PRODUCT_CREATE_FAILED)
        .createdAt(now)
        .attempts(0L)
        .build();
  }
}
