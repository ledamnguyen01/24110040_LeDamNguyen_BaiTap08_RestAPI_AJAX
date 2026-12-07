package vn.iotstar.configs;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import vn.iotstar.entities.Category;
import vn.iotstar.entities.Product;
import vn.iotstar.repositories.CategoryRepository;
import vn.iotstar.repositories.ProductRepository;

@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public DataInitializer(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Override
    public void run(String... args) {
        if (categoryRepository.count() == 0) {
            List<Category> seeds = List.of(
                    createCategory("Điện thoại thông minh", "cat_phone.jpg"),
                    createCategory("Laptop & Ultrabook", "cat_laptop.jpg"),
                    createCategory("Máy tính bảng", "cat_tablet.jpg"),
                    createCategory("Đồng hồ thông minh", "cat_watch.jpg"),
                    createCategory("Âm thanh & Tai nghe", "cat_audio.jpg"),
                    createCategory("Máy ảnh & Ống kính", "cat_camera.jpg"),
                    createCategory("Màn hình máy tính", "cat_monitor.jpg"),
                    createCategory("Nhà thông minh", "cat_smarthome.jpg"),
                    createCategory("Phụ kiện & Sạc nhanh", "cat_accessory.jpg"),
                    createCategory("Thiết bị mạng Wi-Fi", "cat_network.jpg")
            );
            categoryRepository.saveAll(seeds);
        }

        if (productRepository.count() == 0) {
            Map<String, Category> byName = categoryRepository.findAll().stream()
                    .collect(Collectors.toMap(Category::getCategoryName, Function.identity(), (a, b) -> a));

            long now = System.currentTimeMillis();
            List<Product> productSeeds = List.of(
                    createProduct("iPhone 16 Pro Max 256GB Titan Tự Nhiên", 24, 34990000, 5.0, "cat_phone.jpg",
                            "Màn hình Super Retina XDR 6.9 inch, chip A18 Pro, camera 48MP Fusion chụp đêm sắc nét.",
                            (short) 1, byName.get("Điện thoại thông minh"), now - 10_000),
                    createProduct("MacBook Pro 14 M4 Pro 24GB/512GB", 15, 49990000, 4.0, "cat_laptop.jpg",
                            "Màn hình Liquid Retina XDR 120Hz, hiệu năng vượt trội cho lập trình viên và thiết kế đồ họa.",
                            (short) 1, byName.get("Laptop & Ultrabook"), now - 9_000),
                    createProduct("iPad Pro M4 11 inch Wi-Fi 256GB", 18, 28990000, 6.0, "cat_tablet.jpg",
                            "Màn hình Tandem OLED siêu mỏng, hỗ trợ Apple Pencil Pro mượt mà cho học tập và sáng tạo.",
                            (short) 1, byName.get("Máy tính bảng"), now - 8_000),
                    createProduct("Apple Watch Ultra 2 Titanium 49mm", 20, 21990000, 5.0, "cat_watch.jpg",
                            "Khung viền Titan siêu bền, GPS băng tần kép, pin 36 giờ phù hợp thể thao ngoài trời.",
                            (short) 1, byName.get("Đồng hồ thông minh"), now - 7_000),
                    createProduct("Tai nghe Sony WH-1000XM5 Chống Ồn Chủ Động", 35, 7990000, 10.0, "cat_audio.jpg",
                            "Công nghệ chống ồn 8 micro hàng đầu, âm thanh Hi-Res LDAC, thời lượng pin 30 giờ liên tục.",
                            (short) 1, byName.get("Âm thanh & Tai nghe"), now - 6_000),
                    createProduct("Máy ảnh Sony Alpha A7 IV Mirrorless Full-Frame", 9, 54990000, 3.0, "cat_camera.jpg",
                            "Cảm biến 33MP Exmor R, quay phim 4K 60p 10-bit 4:2:2, lấy nét theo mắt thời gian thực.",
                            (short) 1, byName.get("Máy ảnh & Ống kính"), now - 5_000),
                    createProduct("Màn hình Dell UltraSharp U2723QE 27 inch 4K IPS Black", 14, 13490000, 8.0, "cat_monitor.jpg",
                            "Độ phủ màu 98% DCI-P3, tỷ lệ tương phản 2000:1, tích hợp Hub USB-C sạc 90W tiện lợi.",
                            (short) 1, byName.get("Màn hình máy tính"), now - 4_000),
                    createProduct("Bộ Điều Khiển Nhà Thông Minh Hub, Camera & Đèn LED", 40, 2490000, 12.0, "cat_smarthome.jpg",
                            "Màn hình trung tâm điều khiển nhiệt độ/phòng, camera an ninh Wi-Fi trong nhà và bóng đèn LED thông minh chuẩn Matter.",
                            (short) 1, byName.get("Nhà thông minh"), now - 3_000),
                    createProduct("Bộ Sạc Nhanh Anker GaN 100W & Pin Dự Phòng 20.000mAh", 60, 1890000, 15.0, "cat_accessory.jpg",
                            "Công nghệ GaN nhỏ gọn 3 cổng USB-C/USB-A, sạc nhanh cùng lúc cho laptop và điện thoại.",
                            (short) 1, byName.get("Phụ kiện & Sạc nhanh"), now - 2_000),
                    createProduct("Bộ Phát Wi-Fi 6E Router 4 Ăng-ten Tốc Độ Cao", 16, 9490000, 7.0, "cat_network.jpg",
                            "Băng tần 6GHz tốc độ AXE11000, 4 ăng-ten công suất cao và cổng Dual 2.5G LAN/WAN phủ sóng ổn định.",
                            (short) 1, byName.get("Thiết bị mạng Wi-Fi"), now - 1_000)
            );
            productRepository.saveAll(productSeeds);
        }
    }

    private Category createCategory(String name, String icon) {
        Category c = new Category();
        c.setCategoryName(name);
        c.setIcon(icon);
        return c;
    }

    private Product createProduct(String name, int qty, double price, double discount, String img,
                                  String desc, short status, Category cat, long timeMs) {
        Product p = new Product();
        p.setProductName(name);
        p.setQuantity(qty);
        p.setUnitPrice(price);
        p.setDiscount(discount);
        p.setImages(img);
        p.setDescription(desc);
        p.setStatus(status);
        p.setCategory(cat);
        p.setCreateDate(new Timestamp(timeMs));
        return p;
    }
}
