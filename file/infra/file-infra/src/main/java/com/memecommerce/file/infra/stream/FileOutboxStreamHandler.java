package com.memecommerce.file.infra.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.file.infra.service.FileOutboxProcessorServiceImplV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final FileOutboxProcessorServiceImplV1 fileCleanupWorkerService;

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    fileCleanupWorkerService.stream(event);
    return null;
  }
}
