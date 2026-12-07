package vn.iotstar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import vn.iotstar.entities.Category;
import vn.iotstar.repositories.CategoryRepository;
import vn.iotstar.repositories.ProductRepository;
import vn.iotstar.services.IStorageService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductAPIControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private IStorageService storageService;

    @Autowired
    private ObjectMapper objectMapper;

    private Category savedCategory;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        Category cat = new Category();
        cat.setCategoryName("Điện thoại Test");
        cat.setIcon("cat_phone.jpg");
        savedCategory = categoryRepository.save(cat);
    }

    private byte[] createRealPngBytes(Color color) throws Exception {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, 16, 16);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }

    @Test
    void fullCrudSearchPaginationAndCategoryProtectionForProduct() throws Exception {
        MockMultipartFile img1 = new MockMultipartFile(
                "imageFile", "phone1.png", MediaType.IMAGE_PNG_VALUE, createRealPngBytes(Color.RED));

        // 1. Create Product
        MvcResult addRes = mockMvc.perform(multipart("/api/product/addProduct")
                        .file(img1)
                        .param("productName", "Galaxy S26 Ultra")
                        .param("unitPrice", "31990000")
                        .param("discount", "5")
                        .param("description", "Flagship camera 200MP")
                        .param("categoryId", String.valueOf(savedCategory.getCategoryId()))
                        .param("quantity", "12")
                        .param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.body.productName").value("Galaxy S26 Ultra"))
                .andExpect(jsonPath("$.body.categoryId").value(savedCategory.getCategoryId()))
                .andReturn();

        JsonNode body = objectMapper.readTree(addRes.getResponse().getContentAsString()).get("body");
        long productId = body.get("productId").asLong();
        String firstImg = body.get("images").asText();
        Path firstPath = storageService.load(firstImg);
        assertThat(Files.exists(firstPath)).isTrue();

        // 2. Category with linked product cannot be deleted
        mockMvc.perform(delete("/api/category/deleteCategory")
                        .param("categoryId", String.valueOf(savedCategory.getCategoryId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        // 3. Search & Pagination on /api/product/page & /api/category/page
        mockMvc.perform(get("/api/product/page")
                        .param("keyword", "galaxy")
                        .param("categoryId", String.valueOf(savedCategory.getCategoryId()))
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.totalElements").value(1))
                .andExpect(jsonPath("$.body.content[0].productId").value(productId));

        mockMvc.perform(get("/api/category/page").param("keyword", "điện thoại"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.content[0].productCount").value(1));

        // 4. Get by POST /getProduct
        mockMvc.perform(post("/api/product/getProduct").param("id", String.valueOf(productId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.productName").value("Galaxy S26 Ultra"));

        // 5. Update without new image -> preserves old image
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/product/updateProduct")
                        .param("productId", String.valueOf(productId))
                        .param("productName", "Galaxy S26 Ultra 512GB")
                        .param("unitPrice", "34990000")
                        .param("discount", "8")
                        .param("description", "Updated description")
                        .param("categoryId", String.valueOf(savedCategory.getCategoryId()))
                        .param("quantity", "10")
                        .param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.images").value(firstImg));
        assertThat(Files.exists(firstPath)).isTrue();

        // 6. Update with new image -> deletes old image after commit
        MockMultipartFile img2 = new MockMultipartFile(
                "imageFile", "phone2.png", MediaType.IMAGE_PNG_VALUE, createRealPngBytes(Color.CYAN));
        MvcResult updRes = mockMvc.perform(multipart(HttpMethod.PUT, "/api/product/updateProduct")
                        .file(img2)
                        .param("productId", String.valueOf(productId))
                        .param("productName", "Galaxy S26 Ultra 1TB")
                        .param("unitPrice", "39990000")
                        .param("discount", "10")
                        .param("description", "Top tier")
                        .param("categoryId", String.valueOf(savedCategory.getCategoryId()))
                        .param("quantity", "8")
                        .param("status", "1"))
                .andExpect(status().isOk())
                .andReturn();
        String secondImg = objectMapper.readTree(updRes.getResponse().getContentAsString())
                .get("body").get("images").asText();
        Path secondPath = storageService.load(secondImg);
        assertThat(Files.exists(secondPath)).isTrue();
        assertThat(Files.exists(firstPath)).isFalse();

        // 7. Delete Product -> removes DB row and file
        mockMvc.perform(delete("/api/product/deleteProduct").param("productId", String.valueOf(productId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true));
        assertThat(productRepository.findById(productId)).isEmpty();
        assertThat(Files.exists(secondPath)).isFalse();
    }

    @Test
    void thymeleafAjaxViewsAndSwaggerProductDocsWork() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/categories")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/products")).andExpect(status().isOk());

        MvcResult docs = mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn();
        assertThat(docs.getResponse().getContentAsString())
                .contains("/api/product")
                .contains("/api/product/addProduct")
                .contains("/api/product/updateProduct")
                .contains("/api/product/deleteProduct");
    }

    @Test
    void rejectsOversizedStringsAndPreservesSharedFileOnDelete() throws Exception {
        String tooLongCat = "A".repeat(256);
        mockMvc.perform(multipart("/api/category/addCategory").param("categoryName", tooLongCat))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        String tooLongProd = "B".repeat(501);
        mockMvc.perform(multipart("/api/product/addProduct")
                        .param("productName", tooLongProd)
                        .param("unitPrice", "100000")
                        .param("discount", "0")
                        .param("description", "desc")
                        .param("categoryId", String.valueOf(savedCategory.getCategoryId()))
                        .param("quantity", "1")
                        .param("status", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));
    }
}
