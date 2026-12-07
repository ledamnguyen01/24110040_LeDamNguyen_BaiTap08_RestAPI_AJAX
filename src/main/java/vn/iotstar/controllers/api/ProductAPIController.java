package vn.iotstar.controllers.api;

import java.sql.Timestamp;
import java.util.List;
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
import io.swagger.v3.oas.annotations.tags.Tag;
import vn.iotstar.dtos.PageResponse;
import vn.iotstar.dtos.ProductDTO;
import vn.iotstar.entities.Category;
import vn.iotstar.entities.Product;
import vn.iotstar.models.Response;
import vn.iotstar.services.ICategoryService;
import vn.iotstar.services.IProductService;
import vn.iotstar.services.IStorageService;

@RestController
@RequestMapping(path = "/api/product")
@Validated
@Tag(name = "Product API", description = "CRUD RESTful API cho bảng Products (Mục 4 - AJAX & Swagger 3)")
public class ProductAPIController {

    private static final int MAX_PRODUCT_TEXT_LEN = 500;

    private final IProductService productService;
    private final ICategoryService categoryService;
    private final IStorageService storageService;

    public ProductAPIController(IProductService productService,
                                ICategoryService categoryService,
                                IStorageService storageService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.storageService = storageService;
    }

    @GetMapping
    @Operation(summary = "Lấy danh sách Product", description = "Trả về toàn bộ danh sách sản phẩm, hỗ trợ lọc tùy chọn theo keyword và categoryId.")
    public ResponseEntity<Response> getAllProducts(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "categoryId", required = false) Long categoryId) {
        List<ProductDTO> products = productService.searchList(keyword, categoryId)
                .stream()
                .map(productService::toDTO)
                .toList();
        return ResponseEntity.ok(new Response(true, "Thành công", products));
    }

    @GetMapping(path = "/page")
    @Operation(summary = "Tìm kiếm, lọc danh mục và phân trang Product (AJAX)")
    public ResponseEntity<Response> getProductPage(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "6") int size,
            @RequestParam(value = "sortBy", defaultValue = "productId") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "desc") String sortDir) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);

        String allowedSort = switch (sortBy) {
            case "productName", "unitPrice", "quantity", "discount", "createDate", "status" -> sortBy;
            default -> "productId";
        };
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, allowedSort));

        Page<ProductDTO> dtoPage = productService.searchPage(keyword, categoryId, pageable)
                .map(productService::toDTO);

        return ResponseEntity.ok(new Response(true, "Thành công", PageResponse.from(dtoPage)));
    }

    @GetMapping(path = "/{id}")
    @Operation(summary = "Lấy chi tiết 1 Product theo ID (GET)")
    public ResponseEntity<Response> getProductById(@PathVariable("id") Long id) {
        Optional<Product> product = productService.findById(id);
        if (product.isPresent()) {
            return ResponseEntity.ok(new Response(true, "Thành công", productService.toDTO(product.get())));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new Response(false, "Không tìm thấy Product với id = " + id, null));
    }

    @PostMapping(path = "/getProduct")
    @Operation(summary = "Lấy chi tiết 1 Product (POST)")
    public ResponseEntity<Response> getProduct(@RequestParam("id") Long id) {
        return getProductById(id);
    }

    @PostMapping(path = "/addProduct", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    @Operation(summary = "Thêm mới Product", description = "Thêm sản phẩm mới kèm upload ảnh thật (multipart/form-data).")
    public ResponseEntity<Response> addProduct(
            @RequestParam("productName") String productName,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            @RequestParam("unitPrice") Double unitPrice,
            @RequestParam(value = "discount", defaultValue = "0") Double discount,
            @RequestParam("description") String description,
            @RequestParam("categoryId") Long categoryId,
            @RequestParam("quantity") Integer quantity,
            @RequestParam(value = "status", defaultValue = "1") Short status) {

        String validationError = validateProductInputs(productName, unitPrice, discount, description, quantity, status);
        if (validationError != null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, validationError, null));
        }

        String trimmedName = productName.trim();
        Optional<Product> duplicate = productService.findByProductNameIgnoreCase(trimmedName);
        if (duplicate.isPresent()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, "Sản phẩm này đã tồn tại trong hệ thống", null));
        }

        Optional<Category> optCategory = categoryService.findById(categoryId);
        if (optCategory.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, "Không tìm thấy Category với id = " + categoryId, null));
        }

        Product product = new Product();
        product.setProductId(null);
        product.setProductName(trimmedName);
        product.setUnitPrice(unitPrice);
        product.setDiscount(discount);
        product.setDescription(description.trim());
        product.setQuantity(quantity);
        product.setStatus(status);
        product.setCategory(optCategory.get());
        product.setCreateDate(new Timestamp(System.currentTimeMillis()));

        String storedFilename = null;
        if (imageFile != null && !imageFile.isEmpty()) {
            storedFilename = storageService.getStorageFilename(imageFile, UUID.randomUUID().toString());
            storageService.store(imageFile, storedFilename);
            storageService.deleteOnRollback(storedFilename);
            product.setImages(storedFilename);
        }

        try {
            Product saved = productService.save(product);
            return ResponseEntity.ok(new Response(true, "Thêm sản phẩm thành công", productService.toDTO(saved)));
        } catch (RuntimeException ex) {
            if (storedFilename != null) {
                storageService.deleteQuietly(storedFilename);
            }
            throw ex;
        }
    }

    @PutMapping(path = "/updateProduct", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Transactional
    @Operation(summary = "Cập nhật Product", description = "Cập nhật thông tin sản phẩm. Nếu không chọn ảnh mới sẽ giữ nguyên ảnh cũ.")
    public ResponseEntity<Response> updateProduct(
            @RequestParam("productId") Long productId,
            @RequestParam("productName") String productName,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            @RequestParam("unitPrice") Double unitPrice,
            @RequestParam(value = "discount", defaultValue = "0") Double discount,
            @RequestParam("description") String description,
            @RequestParam("categoryId") Long categoryId,
            @RequestParam("quantity") Integer quantity,
            @RequestParam(value = "status", defaultValue = "1") Short status) {

        String validationError = validateProductInputs(productName, unitPrice, discount, description, quantity, status);
        if (validationError != null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, validationError, null));
        }

        Optional<Product> optProduct = productService.findById(productId);
        if (optProduct.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new Response(false, "Không tìm thấy Product với id = " + productId, null));
        }

        String trimmedName = productName.trim();
        Optional<Product> duplicate = productService.findByProductNameIgnoreCase(trimmedName);
        if (duplicate.isPresent() && !duplicate.get().getProductId().equals(productId)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, "Tên sản phẩm đã được sử dụng bởi sản phẩm khác", null));
        }

        Optional<Category> optCategory = categoryService.findById(categoryId);
        if (optCategory.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new Response(false, "Không tìm thấy Category với id = " + categoryId, null));
        }

        Product existing = optProduct.get();
        String oldImage = existing.getImages();
        boolean canDeleteOldImage = StringUtils.hasText(oldImage) && isSoleReference(oldImage);
        String newFilename = null;

        if (imageFile != null && !imageFile.isEmpty()) {
            newFilename = storageService.getStorageFilename(imageFile, UUID.randomUUID().toString());
            storageService.store(imageFile, newFilename);
            storageService.deleteOnRollback(newFilename);
            existing.setImages(newFilename);
        }

        existing.setProductName(trimmedName);
        existing.setUnitPrice(unitPrice);
        existing.setDiscount(discount);
        existing.setDescription(description.trim());
        existing.setQuantity(quantity);
        existing.setStatus(status);
        existing.setCategory(optCategory.get());

        try {
            Product updated = productService.save(existing);
            if (newFilename != null && canDeleteOldImage && !oldImage.equals(newFilename)) {
                storageService.deleteAfterCommit(oldImage);
            }
            return ResponseEntity.ok(new Response(true, "Cập nhật sản phẩm thành công", productService.toDTO(updated)));
        } catch (RuntimeException ex) {
            if (newFilename != null) {
                storageService.deleteQuietly(newFilename);
            }
            throw ex;
        }
    }

    @DeleteMapping(path = "/deleteProduct")
    @Transactional
    @Operation(summary = "Xóa Product", description = "Xóa Product theo productId và tự động xóa tệp ảnh vật lý sau khi commit nếu không còn bản ghi nào khác dùng chung.")
    public ResponseEntity<Response> deleteProduct(@RequestParam("productId") Long productId) {
        Optional<Product> optProduct = productService.findById(productId);
        if (optProduct.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new Response(false, "Không tìm thấy Product với id = " + productId, null));
        }

        Product target = optProduct.get();
        ProductDTO dto = productService.toDTO(target);
        String oldImage = target.getImages();
        boolean canDeleteOldImage = StringUtils.hasText(oldImage) && isSoleReference(oldImage);

        productService.delete(target);
        if (canDeleteOldImage) {
            storageService.deleteAfterCommit(oldImage);
        }

        return ResponseEntity.ok(new Response(true, "Xóa sản phẩm thành công", dto));
    }

    private boolean isSoleReference(String filename) {
        long refs = categoryService.countByIcon(filename) + productService.countByImages(filename);
        return refs <= 1;
    }

    private String validateProductInputs(String productName, Double unitPrice, Double discount,
                                         String description, Integer quantity, Short status) {
        if (!StringUtils.hasText(productName)) {
            return "Tên sản phẩm không được để trống";
        }
        if (productName.trim().length() > MAX_PRODUCT_TEXT_LEN) {
            return "Tên sản phẩm không được vượt quá " + MAX_PRODUCT_TEXT_LEN + " ký tự";
        }
        if (!StringUtils.hasText(description)) {
            return "Mô tả sản phẩm không được để trống";
        }
        if (description.trim().length() > MAX_PRODUCT_TEXT_LEN) {
            return "Mô tả sản phẩm không được vượt quá " + MAX_PRODUCT_TEXT_LEN + " ký tự";
        }
        if (unitPrice == null || unitPrice < 0) {
            return "Đơn giá phải lớn hơn hoặc bằng 0";
        }
        if (discount == null || discount < 0 || discount > 100) {
            return "Giảm giá (%) phải nằm trong khoảng 0 đến 100";
        }
        if (quantity == null || quantity < 0) {
            return "Số lượng tồn kho phải lớn hơn hoặc bằng 0";
        }
        if (status == null || (status != 0 && status != 1)) {
            return "Trạng thái sản phẩm chỉ nhận 1 (Đang bán) hoặc 0 (Ngừng bán)";
        }
        return null;
    }
}
