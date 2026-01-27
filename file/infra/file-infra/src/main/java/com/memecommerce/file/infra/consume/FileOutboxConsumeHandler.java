package com.memecommerce.file.infra.consume;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.file.infra.service.FileOutboxProcessorServiceImplV1;

public class FileOutboxConsumeHandler implements RequestHandler<DynamodbEvent, Void> {
  private final FileOutboxProcessorServiceImplV1 fileCleanupWorkerService;

  public FileOutboxConsumeHandler(FileOutboxProcessorServiceImplV1 fileCleanupWorkerService){
    this.fileCleanupWorkerService = fileCleanupWorkerService;
  }
  @Override
  public Void handleRequest(DynamodbEvent event, Context context){
    fileCleanupWorkerService.consume();
    return null;
  }
}
