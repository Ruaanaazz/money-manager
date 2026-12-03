package com.moneymanager.repository;
import com.moneymanager.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface Categories extends JpaRepository<Category, Long> {
    Optional<Category> findByIdAndOwnerId(long id, long ownerId);
    List<Category> findByOwnerIdOrderByNameAsc(long ownerId);
}
