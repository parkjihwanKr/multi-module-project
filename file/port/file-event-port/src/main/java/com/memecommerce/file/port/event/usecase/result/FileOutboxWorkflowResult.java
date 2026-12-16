package com.memecommerce.file.port.event.usecase.result;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** File outbox event consumer가 처리에 필요한 최소 snapshot 계약이다. */
@Getter
@Builder(toBuilder = true)
public final class FileOutboxWorkflowResult {

  private final String id;
  private final String userSub;
  private final String eventType;
  private final String workflowPayload;
  private final List<String> expectedObjectKeys;
  private final long attempts;
}
