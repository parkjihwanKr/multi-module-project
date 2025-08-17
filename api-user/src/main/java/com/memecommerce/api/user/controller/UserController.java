package com.memecommerce.api.user.controller;

import com.memecommerce.api.user.service.UserServiceImplV1;
import com.memecommerce.api.user.dto.UserResponseDto;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
  private final UserServiceImplV1 userServiceV1;

  @GetMapping("/{userId}")
  public ResponseEntity<UserResponseDto> getUserInfo(
      @PathVariable UUID userId){
    UserResponseDto responseDto
        = userServiceV1.getUserInfo(userId);
    return ResponseEntity.status(HttpStatus.OK).body(responseDto);
  }
}
