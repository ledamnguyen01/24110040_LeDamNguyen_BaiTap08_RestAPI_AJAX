package vn.iotstar.services.impl;

import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import vn.iotstar.dtos.ProductDTO;
import vn.iotstar.entities.Product;
import vn.iotstar.repositories.ProductRepository;
import vn.iotstar.services.IProductService;

@Service
public class ProductServiceImpl implements IProductService {

    private final ProductRepository productRepository;

    public ProductServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public List<Product> findAll() {
        return productRepository.searchList(null, null);
    }

    @Override
    public Page<Product> findAll(Pageable pageable) {
        return productRepository.searchPage(null, null, pageable);
    }

    @Override
    public Optional<Product> findById(Long id) {
        return productRepository.findByIdWithCategory(id);
    }

    @Override
    public Optional<Product> findByProductName(String name) {
        return productRepository.findByProductName(name);
    }

    @Override
    public Optional<Product> findByProductNameIgnoreCase(String name) {
        return productRepository.findByProductNameIgnoreCase(name);
    }

    @Override
    public Optional<Product> findByCreateDate(Date createDate) {
        return productRepository.findByCreateDate(createDate);
    }

    @Override
    public List<Product> searchList(String keyword, Long categoryId) {
        String cleanKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return productRepository.searchList(cleanKeyword, categoryId);
    }

    @Override
    public Page<Product> searchPage(String keyword, Long categoryId, Pageable pageable) {
        String cleanKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return productRepository.searchPage(cleanKeyword, categoryId, pageable);
    }

    @Override
    public long countByCategoryId(Long categoryId) {
        return productRepository.countByCategoryCategoryId(categoryId);
    }

    @Override
    public Map<Long, Long> countGroupByCategoryIds(Collection<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Long> result = new HashMap<>();
        for (Object[] row : productRepository.countGroupByCategoryIds(categoryIds)) {
            Long catId = ((Number) row[0]).longValue();
            Long cnt = ((Number) row[1]).longValue();
            result.put(catId, cnt);
        }
        return result;
    }

    @Override
    public long countByImages(String images) {
        return productRepository.countByImages(images);
    }

    @Override
    public long count() {
        return productRepository.count();
    }

    @Override
    @Transactional
    public Product save(Product entity) {
        if (entity.getProductId() != null) {
            Optional<Product> opt = productRepository.findById(entity.getProductId());
            if (opt.isPresent() && !StringUtils.hasText(entity.getImages())) {
                entity.setImages(opt.get().getImages());
            }
        }
        return productRepository.save(entity);
    }

    @Override
    @Transactional
    public void delete(Product entity) {
        productRepository.delete(entity);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        productRepository.deleteById(id);
    }

    @Override
    public ProductDTO toDTO(Product product) {
        return ProductDTO.builder()
                .productId(product.getProductId())
                .productName(product.getProductName())
                .quantity(product.getQuantity())
                .unitPrice(product.getUnitPrice())
                .images(product.getImages())
                .description(product.getDescription())
                .discount(product.getDiscount())
                .createDate(product.getCreateDate())
                .status(product.getStatus())
                .categoryId(product.getCategory() != null ? product.getCategory().getCategoryId() : null)
                .categoryName(product.getCategory() != null ? product.getCategory().getCategoryName() : null)
                .build();
    }
}
