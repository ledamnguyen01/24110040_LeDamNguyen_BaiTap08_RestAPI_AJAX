package vn.iotstar.repositories;

import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import vn.iotstar.entities.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByProductNameContaining(String name);

    List<Product> findByProductNameContainingIgnoreCase(String name);

    Page<Product> findByProductNameContaining(String name, Pageable pageable);

    Optional<Product> findByProductName(String name);

    Optional<Product> findByProductNameIgnoreCase(String name);

    Optional<Product> findByCreateDate(Date createAt);

    List<Product> findByCategoryCategoryId(Long categoryId);

    long countByCategoryCategoryId(Long categoryId);

    long countByImages(String images);

    @Query("SELECT p FROM Product p LEFT JOIN FETCH p.category WHERE p.productId = :id")
    Optional<Product> findByIdWithCategory(@Param("id") Long id);

    @Query("SELECT p.category.categoryId, COUNT(p) FROM Product p WHERE p.category.categoryId IN :categoryIds GROUP BY p.category.categoryId")
    List<Object[]> countGroupByCategoryIds(@Param("categoryIds") Collection<Long> categoryIds);

    @Query("""
            SELECT p FROM Product p LEFT JOIN FETCH p.category c
            WHERE (:keyword IS NULL OR :keyword = '' OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:categoryId IS NULL OR c.categoryId = :categoryId)
            """)
    List<Product> searchList(@Param("keyword") String keyword, @Param("categoryId") Long categoryId);

    @Query(value = """
            SELECT p FROM Product p LEFT JOIN FETCH p.category c
            WHERE (:keyword IS NULL OR :keyword = '' OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:categoryId IS NULL OR c.categoryId = :categoryId)
            """,
            countQuery = """
            SELECT COUNT(p) FROM Product p LEFT JOIN p.category c
            WHERE (:keyword IS NULL OR :keyword = '' OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:categoryId IS NULL OR c.categoryId = :categoryId)
            """)
    Page<Product> searchPage(@Param("keyword") String keyword, @Param("categoryId") Long categoryId, Pageable pageable);
}
