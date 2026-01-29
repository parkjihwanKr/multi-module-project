package com.memecomerce.platform.adapters.lambda.file.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecomerce.file.wiring.FileWiring;
import com.memecommerce.file.port.service.FileOutboxProcessorServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class FileOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  // wiring으로 처리
  // private final FileOutboxProcessorServiceImplV1 fileCleanupWorkerService;
  private final FileOutboxProcessorServiceV1 fileOutboxProcessorService =
      FileWiring.fileOutboxProcessorService();

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    // fileCleanupWorkerService.stream(event);
    return null;
  }
}
