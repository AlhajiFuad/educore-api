package com.educore.educore_api.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.educore.educore_api.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPlatformRole(
            com.educore.educore_api.enums.PlatformRole platformRole);
}