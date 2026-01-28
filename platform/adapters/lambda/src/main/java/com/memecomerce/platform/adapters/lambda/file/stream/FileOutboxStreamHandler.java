package com.memecomerce.platform.adapters.lambda.file.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  // wiring으로 처리
  // private final FileOutboxProcessorServiceImplV1 fileCleanupWorkerService;

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    // fileCleanupWorkerService.stream(event);
    return null;
  }
}
