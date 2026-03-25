package com.memecommerce.file.infra.outbox;

import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;

@Getter
@Builder
public class FileOutbox {

  private final String id;
  private final FileOutboxStatus status;
  private final String userSub;
  private final List<String> pkList;
  private final List<String> skList;
  private final FileOutboxReason reason;
  private final Instant createdAt;
  private final long attempts;

  @DynamoDbAttribute("status")
  @DynamoDbConvertedBy(FileOutboxStatusConverter.class)
  public FileOutboxStatus getStatus() { return status; }

  @DynamoDbAttribute("reason")
  @DynamoDbConvertedBy(FileOutboxReasonConverter.class)
  public FileOutboxReason getReason() { return reason; }

}
