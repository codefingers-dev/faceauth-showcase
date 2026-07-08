package com.codefingers.FaceAuth.repository;

import com.codefingers.FaceAuth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByEmail(String email);
    Optional<User> findByUsername(String username);
    Optional<User> findByFaceId(String faceId);
    boolean existsByEmail(String email);
    boolean existsByUsername(String username);
    // updateLastFaceAuth METHODE GELÖSCHT
}