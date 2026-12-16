package com.memecommerce.meme.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.meme.port.service.MemeSnapshotApplicationServiceV1;
import com.memecommerce.meme.wiring.MemeWiring;
import java.util.Map;
import java.util.Objects;

public final class RefreshMemeSnapshotHandler implements RequestHandler<Map<String, Object>, Void> {
  private final MemeSnapshotApplicationServiceV1 service;

  public RefreshMemeSnapshotHandler() {
    this(MemeWiring.snapshotService());
  }

  public RefreshMemeSnapshotHandler(MemeSnapshotApplicationServiceV1 service) {
    this.service = Objects.requireNonNull(service);
  }

  @Override
  public Void handleRequest(Map<String, Object> event, Context context) {
    service.refresh();
    return null;
  }
}
