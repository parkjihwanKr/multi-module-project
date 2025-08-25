package com.memecommerce.user.infra.config;

import com.memecommerce.user.domain.repository.UserRepositoryV1;
import com.memecommerce.user.domain.service.UserServiceImplV1;
import com.memecommerce.user.domain.service.UserServiceV1;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UserConfig {
  @Bean
  public UserServiceV1 userService(UserRepositoryV1 userRepository) {
    return new UserServiceImplV1(userRepository);
  }
}
