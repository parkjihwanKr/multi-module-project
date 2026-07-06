package com.memecommerce.post.port.export.service;

import com.memecommerce.post.port.export.snapshot.PostSnapshot;

public interface PostQueryOutboundPortV1 {
  PostSnapshot getSnapshotById(String id);
}
