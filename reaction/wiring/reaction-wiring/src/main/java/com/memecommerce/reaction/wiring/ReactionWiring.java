package com.memecommerce.reaction.wiring;

import com.memecommerce.platform.core.time.PlatformClocks;
import java.time.Clock;

public class ReactionWiring {
  private ReactionWiring(){}
  
  public static Clock clock(){
    return PlatformClocks.utc();
  }
}
