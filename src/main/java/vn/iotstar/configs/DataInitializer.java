package vn.iotstar.configs;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import vn.iotstar.entities.Category;
import vn.iotstar.repositories.CategoryRepository;

@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;

    public DataInitializer(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Override
    public void run(String... args) {
        if (categoryRepository.count() > 0) {
            return;
        }
        List<Category> seeds = List.of(
                create("Điện thoại thông minh", "cat_phone.jpg"),
                create("Laptop & Ultrabook", "cat_laptop.jpg"),
                create("Máy tính bảng", "cat_tablet.jpg"),
                create("Đồng hồ thông minh", "cat_watch.jpg"),
                create("Âm thanh & Tai nghe", "cat_audio.jpg"),
                create("Máy ảnh & Ống kính", "cat_camera.jpg"),
                create("Màn hình máy tính", "cat_monitor.jpg"),
                create("Nhà thông minh", "cat_smarthome.jpg"),
                create("Phụ kiện & Sạc nhanh", "cat_accessory.jpg"),
                create("Thiết bị mạng Wi-Fi", "cat_network.jpg")
        );
        categoryRepository.saveAll(seeds);
    }

    private Category create(String name, String icon) {
        Category c = new Category();
        c.setCategoryName(name);
        c.setIcon(icon);
        return c;
    }
}
