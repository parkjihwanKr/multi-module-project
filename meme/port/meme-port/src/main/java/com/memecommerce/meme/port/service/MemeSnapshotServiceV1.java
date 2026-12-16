package com.memecommerce.meme.port.service;

import com.memecommerce.meme.domain.entity.Meme;
import java.util.List;

public interface MemeSnapshotServiceV1 {
  List<Meme> getActiveMemes();
  void publish(List<Meme> memes);
}
