package vn.iotstar.controllers.api;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import vn.iotstar.dtos.CategoryDTO;
import vn.iotstar.dtos.PageResponse;
import vn.iotstar.entities.Category;
import vn.iotstar.models.Response;
import vn.iotstar.services.ICategoryService;
import vn.iotstar.services.IProductService;
import vn.iotstar.services.IStorageService;

@RestController
@RequestMapping(path = "/api/category")
@Validated
@Tag(name = "Category API", description = "CRUD RESTful API cho bảng Categories (Mục 2, 3, 4)")
public class CategoryAPIController {

    private static final int MAX_CATEGORY_NAME_LEN = 255;

    private final ICategoryService categoryService;
    private final IProductService productService;
    private final IStorageService storageService;

    public CategoryAPIController(ICategoryService categoryService,
                                 IProductService productService,
                                 IStorageService storageService) {
        this.categoryService = categoryService;
        this.productService = productService;
        this.storageService = storageService;
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách Category", description = "Trả về toàn bộ danh sách Category, hỗ trợ tìm kiếm tùy chọn theo keyword.")
    public ResponseEntity<Response> getAllCategory(
            @Parameter(description = "Từ khóa tìm kiếm theo tên danh mục (tùy chọn)")
            @RequestParam(value = "keyword", required = false) String keyword) {
        List<Category> categories = StringUtils.hasText(keyword)
                ? categoryService.findByCategoryNameContainingIgnoreCase(keyword.trim())
                : categoryService.findAll(Sort.by(Sort.Direction.ASC, "categoryId"));
        return ResponseEntity.ok(new Response(true, "Thành công", categories));
    }

    @GetMapping(path = "/page")
    @Operation(summary = "Tìm kiếm và phân trang Category (AJAX)")
    public ResponseEntity<Response> getCategoryPage(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "5") int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "categoryId"));

        Page<Category> entityPage = StringUtils.hasText(keyword)
                ? categoryService.findByCategoryNameContainingIgnoreCase(keyword.trim(), pageable)
                : categoryService.findAll(pageable);

        List<Long> categoryIds = entityPage.getContent().stream()
                .map(Category::getCategoryId)
                .toList();
        Map<Long, Long> productCounts = productService.countGroupByCategoryIds(categoryIds);

        Page<CategoryDTO> dtoPage = entityPage.map(c -> CategoryDTO.builder()
                .categoryId(c.getCategoryId())
                .categoryName(c.getCategoryName())
                .icon(c.getIcon())
                .productCount(productCounts.getOrDefault(c.getCategoryId(), 0L))
                .build());

        return ResponseEntity.ok(new Response(true, "Thành công", PageResponse.from(dtoPage)));
    }

    @GetMapping(path = "/{id}")
    @Operation(summary = "Lấy chi tiết 1 Category theo ID (GET)")
    public ResponseEntity<Response> getCategoryById(@PathVariable("id") Long id) {
        Optional<Category> category = categoryService.findById(id);
        if (category.isPresent()) {
            return ResponseEntity.ok(new Response(true, "Thành công", category.get()));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new Response(false, "Không tìm thấy Category với id = " + id, null));
    }

    @PostMapping(path = "/getCategory")
    @Operation(summary = "Lấy chi tiết 1 Category (POST theo slide Mục 2)")
    public ResponseEntity<Response> getCategory(@RequestParam("id") Long id) {
        Optional<Category> category = categoryService.findById(id);
        if (category.isPresent()) {
            return ResponseEntity.ok(new Response(true, "Thành công", category.get()));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new Response(false, "Thất bại: Không tìm thấy Category với id = " + id, null));
    }

    @PostMapping(path = "/addCategory", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    @Operation(summary = "Thêm mới Category", description = "Thêm Category mới kèm tùy chọn tải lên hình ảnh thật (multipart/form-data).")
    public ResponseEntity<Response> addCategory(
            @RequestParam("categoryName") String categoryName,
            @RequestParam(value = "icon", required = false) MultipartFile icon) {

        if (!StringUtils.hasText(categoryName)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, "Tên Category không được để trống", null));
        }

        String trimmedName = categoryName.trim();
        if (trimmedName.length() > MAX_CATEGORY_NAME_LEN) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, "Tên Category không được vượt quá " + MAX_CATEGORY_NAME_LEN + " ký tự", null));
        }

        Optional<Category> optCategory = categoryService.findByCategoryNameIgnoreCase(trimmedName);
        if (optCategory.isPresent()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, "Category đã tồn tại trong hệ thống", optCategory.get()));
        }

        Category category = new Category();
        category.setCategoryId(null);
        category.setCategoryName(trimmedName);

        String storedFilename = null;
        if (icon != null && !icon.isEmpty()) {
            storedFilename = storageService.getStorageFilename(icon, UUID.randomUUID().toString());
            storageService.store(icon, storedFilename);
            storageService.deleteOnRollback(storedFilename);
            category.setIcon(storedFilename);
        }

        try {
            Category saved = categoryService.save(category);
            return ResponseEntity.ok(new Response(true, "Thêm thành công", saved));
        } catch (RuntimeException ex) {
            if (storedFilename != null) {
                storageService.deleteQuietly(storedFilename);
            }
            throw ex;
        }
    }

    @PutMapping(path = "/updateCategory", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    @Operation(summary = "Cập nhật Category", description = "Cập nhật tên và/hoặc hình ảnh Category. Nếu không chọn ảnh mới sẽ tự giữ lại ảnh cũ.")
    public ResponseEntity<Response> updateCategory(
            @RequestParam("categoryId") Long categoryId,
            @RequestParam("categoryName") String categoryName,
            @RequestParam(value = "icon", required = false) MultipartFile icon) {

        if (!StringUtils.hasText(categoryName)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, "Tên Category không được để trống", null));
        }

        String trimmedName = categoryName.trim();
        if (trimmedName.length() > MAX_CATEGORY_NAME_LEN) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, "Tên Category không được vượt quá " + MAX_CATEGORY_NAME_LEN + " ký tự", null));
        }

        Optional<Category> optCategory = categoryService.findById(categoryId);
        if (optCategory.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new Response(false, "Không tìm thấy Category với id = " + categoryId, null));
        }

        Optional<Category> duplicate = categoryService.findByCategoryNameIgnoreCase(trimmedName);
        if (duplicate.isPresent() && !duplicate.get().getCategoryId().equals(categoryId)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, "Tên Category đã được sử dụng bởi danh mục khác", duplicate.get()));
        }

        Category existing = optCategory.get();
        String oldIcon = existing.getIcon();
        boolean canDeleteOldIcon = StringUtils.hasText(oldIcon) && isSoleReference(oldIcon);
        String newFilename = null;

        if (icon != null && !icon.isEmpty()) {
            newFilename = storageService.getStorageFilename(icon, UUID.randomUUID().toString());
            storageService.store(icon, newFilename);
            storageService.deleteOnRollback(newFilename);
            existing.setIcon(newFilename);
        }

        existing.setCategoryName(trimmedName);

        try {
            Category updated = categoryService.save(existing);
            if (newFilename != null && canDeleteOldIcon && !oldIcon.equals(newFilename)) {
                storageService.deleteAfterCommit(oldIcon);
            }
            return ResponseEntity.ok(new Response(true, "Cập nhật thành công", updated));
        } catch (RuntimeException ex) {
            if (newFilename != null) {
                storageService.deleteQuietly(newFilename);
            }
            throw ex;
        }
    }

    @DeleteMapping(path = "/deleteCategory")
    @Transactional
    @Operation(summary = "Xóa Category", description = "Xóa Category theo categoryId. Chặn xóa nếu danh mục vẫn còn sản phẩm để bảo toàn dữ liệu.")
    public ResponseEntity<Response> deleteCategory(@RequestParam("categoryId") Long categoryId) {
        Optional<Category> optCategory = categoryService.findById(categoryId);
        if (optCategory.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new Response(false, "Không tìm thấy Category với id = " + categoryId, null));
        }

        long linkedProducts = productService.countByCategoryId(categoryId);
        if (linkedProducts > 0) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false,
                            "Không thể xóa danh mục đang có " + linkedProducts + " sản phẩm. Vui lòng xóa hoặc chuyển sản phẩm trước.",
                            null));
        }

        Category target = optCategory.get();
        String oldIcon = target.getIcon();
        boolean canDeleteOldIcon = StringUtils.hasText(oldIcon) && isSoleReference(oldIcon);
        categoryService.delete(target);
        if (canDeleteOldIcon) {
            storageService.deleteAfterCommit(oldIcon);
        }

        return ResponseEntity.ok(new Response(true, "Xóa thành công", target));
    }

    private boolean isSoleReference(String filename) {
        long refs = categoryService.countByIcon(filename) + productService.countByImages(filename);
        return refs <= 1;
    }
}
