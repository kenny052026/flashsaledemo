package com.core.kenny.demo.flashsaledemo.repository;

import com.core.kenny.demo.flashsaledemo.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for User management.
 * Provides specialized locking mechanisms for balance updates.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    /**
     * Allows login via either Email or Phone number.
     */
    @Query("SELECT u FROM User u WHERE u.email = :identity OR u.phone = :identity")
    Optional<User> findByIdentity(@Param("identity") String identity);

    /**
     * Retrieves a user and places a PESSIMISTIC_WRITE lock on the row.
     * This translates to "SELECT ... FOR UPDATE" in MySQL/PostgreSQL.
     *
     * It prevents other transactions from reading or modifying the user's balance
     * until this current transaction is committed or rolled back.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdWithLock(@Param("id") Long id);
}