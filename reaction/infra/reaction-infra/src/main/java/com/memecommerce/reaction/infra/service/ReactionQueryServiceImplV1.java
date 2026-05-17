package com.memecommerce.reaction.infra.service;

import com.memecommerce.reaction.port.respository.ReactionQueryRepositoryV1;
import com.memecommerce.reaction.port.service.ReactionQueryServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionQueryServiceImplV1 implements ReactionQueryServiceV1 {

  private final ReactionQueryRepositoryV1 queryRepository;
}
