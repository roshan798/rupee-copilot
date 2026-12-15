package com.roshan798.rupee_copilot.repository;

import com.roshan798.rupee_copilot.entity.Category;
import com.roshan798.rupee_copilot.entity.CategoryType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CategoryRepo extends JpaRepository<Category, Long> {

    @Query("""
            SELECT c FROM Category c
            WHERE c.isSystemDefault = true OR c.user.userId = :userId
            ORDER BY c.isSystemDefault DESC, c.type ASC, c.name ASC
            """)
    List<Category> findAllAvailableForUser(@Param("userId") Long userId);

    @Query("""
            SELECT c FROM Category c
            WHERE c.type = :type AND (c.isSystemDefault = true OR c.user.userId = :userId)
            ORDER BY c.isSystemDefault DESC, c.name ASC
            """)
    List<Category> findAllAvailableForUserByType(
            @Param("userId") Long userId,
            @Param("type") CategoryType type
    );

    @Query("""
            SELECT COUNT(c) > 0 FROM Category c
            WHERE LOWER(c.name) = LOWER(:name)
              AND c.type = :type
              AND (c.isSystemDefault = true OR c.user.userId = :userId)
            """)
    boolean existsDuplicateForUser(
            @Param("userId") Long userId,
            @Param("name") String name,
            @Param("type") CategoryType type
    );
}