package vn.iotstar;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import vn.iotstar.configs.StorageProperties;
import vn.iotstar.services.IStorageService;

@SpringBootApplication
@EnableConfigurationProperties(StorageProperties.class)
public class BaiTap08RestApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(BaiTap08RestApiApplication.class, args);
    }

    @Bean
    CommandLineRunner initStorage(IStorageService storageService) {
        return args -> storageService.init();
    }
}
