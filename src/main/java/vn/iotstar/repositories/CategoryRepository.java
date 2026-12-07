package vn.iotstar.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import vn.iotstar.entities.Category;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByCategoryNameContaining(String name);

    List<Category> findByCategoryNameContainingIgnoreCase(String name);

    Page<Category> findByCategoryNameContaining(String name, Pageable pageable);

    Page<Category> findByCategoryNameContainingIgnoreCase(String name, Pageable pageable);

    Optional<Category> findByCategoryName(String name);

    Optional<Category> findByCategoryNameIgnoreCase(String name);

    long countByIcon(String icon);
}
