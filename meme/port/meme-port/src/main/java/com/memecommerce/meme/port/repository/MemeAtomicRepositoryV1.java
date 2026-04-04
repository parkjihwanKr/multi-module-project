package com.memecommerce.meme.port.repository;

import com.memecommerce.meme.domain.entity.Meme;
import com.memecommerce.meme.port.usecase.command.DeleteMemeCommand;
import com.memecommerce.meme.port.usecase.command.PatchMemeCommand;
import java.time.Instant;

public interface MemeAtomicRepositoryV1 {
  void create(Meme meme);
  Meme patch(PatchMemeCommand command, Instant now);
  Meme softDelete(DeleteMemeCommand command, Instant now);
  Meme restore(DeleteMemeCommand command, Instant now);
}
