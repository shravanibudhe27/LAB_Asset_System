package com.college.labasset.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.college.labasset.model.User;

public interface UserRepository extends JpaRepository<User, Long> {
    User findByUsername(String username);
}