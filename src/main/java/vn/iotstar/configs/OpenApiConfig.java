package vn.iotstar.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("BaiTap08 - Spring Boot 3 RESTful API (Category & Product)")
                        .version("1.0.0")
                        .description("Tài liệu Swagger 3 (OpenAPI 3) cho RESTful API CRUD Category & Product + AJAX (Mục 2, 3, 4) - Học phần Lập trình Web (WEBPR330479).")
                        .contact(new Contact()
                                .name("Lê Đàm Nguyên - MSSV: 24110040")
                                .email("ledamnguyen01@gmail.com")));
    }
}
