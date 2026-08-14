package vn.rikkei.aiintegration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Lớp khởi động ứng dụng Hybrid AI Runtime.
 *
 * Ứng dụng hỗ trợ hai chế độ hoạt động thông qua Spring Profile:
 *   - Profile "local": kết nối tới Ollama chạy trên máy cục bộ.
 *   - Profile "cloud": kết nối tới OpenRouter qua chuẩn tương thích OpenAI.
 *
 * Profile mặc định được đặt là "local" trong file application.properties.
 * Để chuyển sang profile "cloud", truyền tham số khi khởi động ứng dụng
 * hoặc thiết lập biến môi trường SPRING_PROFILES_ACTIVE=cloud.
 */
@SpringBootApplication
public class HybridAiRuntimeApplication {

    public static void main(String[] args) {
        SpringApplication.run(HybridAiRuntimeApplication.class, args);
    }
}
