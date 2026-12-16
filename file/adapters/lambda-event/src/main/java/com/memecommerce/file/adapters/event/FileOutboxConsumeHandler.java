package com.memecommerce.file.adapters.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.file.adapters.event.converter.FileOutboxConsumeConverter;
import com.memecommerce.file.contract.app.FileEventApplicationServiceV1;
import com.memecommerce.file.contract.event.FileOutboxQueueMessage;
import com.memecommerce.file.wiring.event.FileEventWiring;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class FileOutboxConsumeHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final FileEventApplicationServiceV1 applicationService;

  public FileOutboxConsumeHandler() {
    this(FileEventWiring.fileEventApplicationService());
  }

  public FileOutboxConsumeHandler(FileEventApplicationServiceV1 applicationService) {
    if (applicationService == null) {
      throw new IllegalArgumentException("fileEventApplicationService is required");
    }
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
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
        applicationService.consumeFileOutbox(message);
      } catch (BusinessException exception) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        logFailure(context, record.getMessageId(), exception);
      } catch (Exception exception) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        logFailure(context, record.getMessageId(), exception);
      }
    }

    return new SQSBatchResponse(failures);
  }

  private static void logFailure(Context context, String messageId, Exception e) {
    String logMessage = "File outbox consume failed. messageId=" + messageId + "\n" + stackTrace(e);

    if (context != null && context.getLogger() != null) {
      context.getLogger().log(logMessage);
      return;
    }

    System.err.println(logMessage);
  }

  private static String stackTrace(Exception exception) {
    StringWriter writer = new StringWriter();
    exception.printStackTrace(new PrintWriter(writer));
    return writer.toString();
  }
}
