package com.memecommerce.file.adapters.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.file.adapters.event.converter.FileOutboxStreamCommandConverter;
import com.memecommerce.file.contract.app.FileEventApplicationServiceV1;
import com.memecommerce.file.contract.request.PublishFileOutboxToQueueRequest;
import com.memecommerce.file.wiring.event.FileEventWiring;

public class FileOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final FileEventApplicationServiceV1 fileEventApplicationService;

  public FileOutboxStreamHandler() {
    this(FileEventWiring.fileEventApplicationService());
  }

  public FileOutboxStreamHandler(FileEventApplicationServiceV1 fileEventApplicationService) {
    if (fileEventApplicationService == null) {
      throw new IllegalArgumentException("fileEventApplicationService is required");
    }
    this.fileEventApplicationService = fileEventApplicationService;
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return null;
    }

    PublishFileOutboxToQueueRequest cmd = FileOutboxStreamCommandConverter.toCommand(event);
    fileEventApplicationService.publishFileOutbox(cmd);
    return null;
  }
}
