package com.memecommerce.domain.user.repository;


import com.memecommerce.domain.user.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepositoryV1 extends JpaRepository<User, UUID> {

}
