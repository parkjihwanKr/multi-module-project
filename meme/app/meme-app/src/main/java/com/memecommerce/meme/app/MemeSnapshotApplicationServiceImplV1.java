package com.memecommerce.meme.app;

import com.memecommerce.meme.port.service.MemeSnapshotServiceV1;
import com.memecommerce.meme.port.service.MemeSnapshotApplicationServiceV1;
import java.util.Objects;

public final class MemeSnapshotApplicationServiceImplV1 implements
    MemeSnapshotApplicationServiceV1 {
  private final MemeSnapshotServiceV1 service;

  public MemeSnapshotApplicationServiceImplV1(MemeSnapshotServiceV1 service) {
    this.service = Objects.requireNonNull(service);
  }

  @Override
  public void refresh() {
    service.publish(service.getActiveMemes());
  }
}
