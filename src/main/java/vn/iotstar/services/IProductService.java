package vn.iotstar.services;

import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import vn.iotstar.dtos.ProductDTO;
import vn.iotstar.entities.Product;

public interface IProductService {

    List<Product> findAll();

    Page<Product> findAll(Pageable pageable);

    Optional<Product> findById(Long id);

    Optional<Product> findByProductName(String name);

    Optional<Product> findByProductNameIgnoreCase(String name);

    Optional<Product> findByCreateDate(Date createDate);

    List<Product> searchList(String keyword, Long categoryId);

    Page<Product> searchPage(String keyword, Long categoryId, Pageable pageable);

    long countByCategoryId(Long categoryId);

    Map<Long, Long> countGroupByCategoryIds(Collection<Long> categoryIds);

    long countByImages(String images);

    long count();

    Product save(Product entity);

    void delete(Product entity);

    void deleteById(Long id);

    ProductDTO toDTO(Product product);
}
