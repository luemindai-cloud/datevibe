package com.aivideochat.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.aivideochat.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    List<User> findByLastActiveAtAfter(LocalDateTime cutoff);

}