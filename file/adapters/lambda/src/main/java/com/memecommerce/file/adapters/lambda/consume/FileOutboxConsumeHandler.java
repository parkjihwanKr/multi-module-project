package com.memecommerce.file.adapters.lambda.consume;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.file.adapters.lambda.converter.FileOutboxConsumeConverter;
import com.memecommerce.file.port.service.FileEventApplicationServiceV1;
import com.memecommerce.file.port.usecase.sqs.event.FileOutboxQueueMessage;
import com.memecommerce.file.wiring.FileWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class FileOutboxConsumeHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final FileEventApplicationServiceV1 fileEventApplicationService;

  public FileOutboxConsumeHandler() {
    this(FileWiring.fileEventApplicationService());
  }

  public FileOutboxConsumeHandler(FileEventApplicationServiceV1 fileEventApplicationService) {
    this.fileEventApplicationService = Objects.requireNonNull(fileEventApplicationService);
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    List<BatchItemFailure> failures = new ArrayList<>();

    for (SQSEvent.SQSMessage record : event.getRecords()) {
      if (record == null) continue;

      try {
        FileOutboxQueueMessage message = FileOutboxConsumeConverter.toMessage(record);
        fileEventApplicationService.consumeCleanupOutbox(message);
      } catch (Exception e) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        context.getLogger().log(
            "FAILED messageId=" + record.getMessageId() + " err=" + e.getMessage()
        );
      }
    }

    return new SQSBatchResponse(failures);
  }
}
