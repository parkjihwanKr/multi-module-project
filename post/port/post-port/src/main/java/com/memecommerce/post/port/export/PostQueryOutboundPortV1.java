package com.memecommerce.post.port.export;

import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;

public interface PostQueryOutboundPortV1 {
  PostSnapshot getSnapshotById(String id);
}
