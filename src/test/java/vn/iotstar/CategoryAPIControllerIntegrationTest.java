package vn.iotstar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import java.nio.charset.StandardCharsets;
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

import vn.iotstar.exceptions.StorageException;
import vn.iotstar.repositories.CategoryRepository;
import vn.iotstar.services.IStorageService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CategoryAPIControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private IStorageService storageService;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        categoryRepository.deleteAll();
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
    void crudCategoryFlowWithRealImageUploadAndCleanup() throws Exception {
        MockMultipartFile firstImage = new MockMultipartFile(
                "icon", "laptop.png", MediaType.IMAGE_PNG_VALUE, createRealPngBytes(Color.BLUE));

        // 1. Add Category
        MvcResult addResult = mockMvc.perform(multipart("/api/category/addCategory")
                        .file(firstImage)
                        .param("categoryName", "Laptop Gaming"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.body.categoryName").value("Laptop Gaming"))
                .andExpect(jsonPath("$.body.icon").isNotEmpty())
                .andReturn();

        JsonNode addBody = objectMapper.readTree(addResult.getResponse().getContentAsString()).get("body");
        long categoryId = addBody.get("categoryId").asLong();
        String firstFilename = addBody.get("icon").asText();
        Path firstFilePath = storageService.load(firstFilename);
        assertThat(Files.exists(firstFilePath)).isTrue();

        // 2. Duplicate name rejected
        mockMvc.perform(multipart("/api/category/addCategory")
                        .param("categoryName", "laptop gaming"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        // 3. Get all & getCategory (POST) & getById (GET)
        mockMvc.perform(get("/api/category"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.body.length()").value(1));

        mockMvc.perform(post("/api/category/getCategory").param("id", String.valueOf(categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.categoryName").value("Laptop Gaming"));

        mockMvc.perform(get("/api/category/" + categoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.categoryId").value(categoryId));

        // 4. Serve uploaded file
        mockMvc.perform(get("/api/files/" + firstFilename))
                .andExpect(status().isOk());

        // 5. Update without icon -> keeps old icon
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/category/updateCategory")
                        .param("categoryId", String.valueOf(categoryId))
                        .param("categoryName", "Laptop Gaming Pro"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.categoryName").value("Laptop Gaming Pro"))
                .andExpect(jsonPath("$.body.icon").value(firstFilename));
        assertThat(Files.exists(firstFilePath)).isTrue();

        // 6. Update with new icon -> deletes old icon after commit
        MockMultipartFile secondImage = new MockMultipartFile(
                "icon", "laptop2.png", MediaType.IMAGE_PNG_VALUE, createRealPngBytes(Color.GREEN));
        MvcResult updateResult = mockMvc.perform(multipart(HttpMethod.PUT, "/api/category/updateCategory")
                        .file(secondImage)
                        .param("categoryId", String.valueOf(categoryId))
                        .param("categoryName", "Laptop Workstation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body.categoryName").value("Laptop Workstation"))
                .andReturn();

        String secondFilename = objectMapper.readTree(updateResult.getResponse().getContentAsString())
                .get("body").get("icon").asText();
        Path secondFilePath = storageService.load(secondFilename);
        assertThat(secondFilename).isNotEqualTo(firstFilename);
        assertThat(Files.exists(secondFilePath)).isTrue();
        assertThat(Files.exists(firstFilePath)).isFalse();

        // 7. Delete category -> removes DB row and physical file
        mockMvc.perform(delete("/api/category/deleteCategory").param("categoryId", String.valueOf(categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true));
        assertThat(categoryRepository.findById(categoryId)).isEmpty();
        assertThat(Files.exists(secondFilePath)).isFalse();

        // 8. Get non-existing category -> 404
        mockMvc.perform(post("/api/category/getCategory").param("id", String.valueOf(categoryId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(false));
    }

    @Test
    void uploadRejectsFakeImageAndInvalidExtension() throws Exception {
        MockMultipartFile fakePng = new MockMultipartFile(
                "icon", "evil.png", MediaType.IMAGE_PNG_VALUE, "not-an-image".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/category/addCategory")
                        .file(fakePng)
                        .param("categoryName", "Fake Image Category"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));

        MockMultipartFile scriptFile = new MockMultipartFile(
                "icon", "shell.txt", MediaType.TEXT_PLAIN_VALUE, "hello".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/category/addCategory")
                        .file(scriptFile)
                        .param("categoryName", "Invalid Ext Category"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(false));
    }

    @Test
    void storageBlocksPathTraversal() {
        assertThatThrownBy(() -> storageService.load("../secret.txt"))
                .isInstanceOf(StorageException.class);
        assertThatThrownBy(() -> storageService.load("."))
                .isInstanceOf(StorageException.class);
        assertThatThrownBy(() -> storageService.delete("../secret.txt"))
                .isInstanceOf(StorageException.class);
    }

    @Test
    void swagger3OpenApiDocsAndUiAreAccessible() throws Exception {
        MvcResult docsResult = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn();
        String json = docsResult.getResponse().getContentAsString();
        assertThat(json)
                .contains("/api/category")
                .contains("/api/category/addCategory")
                .contains("/api/category/updateCategory")
                .contains("/api/category/deleteCategory")
                .contains("/api/category/getCategory");

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }
}
