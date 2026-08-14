# Bài 4: Dựng dự án Spring Boot chuyển đổi giữa Ollama và OpenRouter bằng Profiles

## 1. Cấu trúc dự án

```
hybrid-ai-runtime/
|-- build.gradle
|-- settings.gradle
|-- .gitignore
`-- src/
    `-- main/
        |-- java/
        |   `-- vn/
        |       `-- rikkei/
        |           `-- aiintegration/
        |               `-- HybridAiRuntimeApplication.java
        `-- resources/
            |-- application.properties
            |-- application-local.properties
            `-- application-cloud.properties
```

## 2. build.gradle

```groovy
plugins {
    id 'java'
    id 'org.springframework.boot' version '3.4.5'
    id 'io.spring.dependency-management' version '1.1.7'
}

group = 'vn.rikkei.aiintegration'
version = '0.0.1-SNAPSHOT'

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

repositories {
    mavenCentral()
}

ext {
    springAiVersion = '1.0.0'
}

dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-web'
    implementation 'org.springframework.ai:spring-ai-starter-model-ollama'
    implementation 'org.springframework.ai:spring-ai-starter-model-openai'
    testImplementation 'org.springframework.boot:spring-boot-starter-test'
}

dependencyManagement {
    imports {
        mavenBom "org.springframework.ai:spring-ai-bom:${springAiVersion}"
    }
}
```

Plugin `org.springframework.boot` cung cấp các task `bootRun` và `bootJar`, đồng thời kích hoạt cơ chế auto-configuration của Spring Boot. Plugin `io.spring.dependency-management` cho phép import BOM vào khối `dependencyManagement`.

Khối `dependencyManagement` import `org.springframework.ai:spring-ai-bom:1.0.0`. BOM là một file POM đặc biệt chứa danh sách toàn bộ artifact Spring AI kèm phiên bản tương thích. Nhờ đó, các starter trong khối `dependencies` không cần khai báo version riêng - Gradle tự tra từ BOM và đảm bảo mọi artifact Spring AI đồng bộ với nhau, tránh xung đột.

Tên starter thay đổi kể từ bản 1.0.0 GA so với các bản milestone trước:

| Tên thời milestone | Tên từ GA 1.0.0 |
|---|---|
| `spring-ai-ollama-spring-boot-starter` | `spring-ai-starter-model-ollama` |
| `spring-ai-openai-spring-boot-starter` | `spring-ai-starter-model-openai` |

Starter `spring-ai-starter-model-openai` trong dự án này được dùng để kết nối OpenRouter chứ không phải OpenAI trực tiếp. OpenRouter tương thích hoàn toàn với chuẩn API OpenAI - cùng định dạng endpoint, cùng cấu trúc request/response - nên chỉ cần đổi `base-url` trỏ sang OpenRouter là đủ, không cần thêm code tích hợp nào khác.

## 3. application.properties

```properties
spring.application.name=hybrid-ai-runtime
spring.profiles.active=local
```

`spring.profiles.active=local` xác định profile mặc định khi ứng dụng khởi động mà không có chỉ định nào từ bên ngoài. Spring Boot nạp file gốc trước, sau đó nạp thêm file properties của profile đang active và ghi đè lên các thuộc tính trùng tên. Giá trị đặt ở đây chỉ có hiệu lực khi không có override nào từ dòng lệnh hay biến môi trường.

## 4. application-local.properties

```properties
spring.ai.model.chat=ollama
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.ollama.chat.options.model=qwen2.5-coder:7b
```

`spring.ai.model.chat=ollama` chỉ định rõ provider nào được auto-configure cho bean `ChatModel`. Khi classpath có cả hai starter Ollama và OpenAI, Spring AI có thể khởi tạo cả hai bean và ném lỗi `NoUniqueBeanDefinitionException`. Đặt thuộc tính này về `ollama` ở profile local đảm bảo chỉ bean Ollama được tạo, auto-configuration của OpenAI bị bỏ qua.

Cổng `11434` là cổng mặc định Ollama lắng nghe sau khi cài đặt trên mọi hệ điều hành. Model `qwen2.5-coder:7b` là model lập trình 7 tỷ tham số của Alibaba, phù hợp cho các tác vụ xử lý code khi chạy offline trên máy cục bộ.

## 5. application-cloud.properties

```properties
spring.ai.model.chat=openai
spring.ai.openai.base-url=https://openrouter.ai/api/v1
spring.ai.openai.api-key=${OPENROUTER_API_KEY}
spring.ai.openai.chat.options.model=google/gemini-2.5-flash
```

`spring.ai.model.chat=openai` đóng vai trò tương tự như ở profile local - chỉ định rõ chỉ bean OpenAI ChatModel được khởi tạo khi chạy ở profile cloud, tránh xung đột với bean Ollama.

`base-url` ghi đè endpoint mặc định của starter, trỏ sang `https://openrouter.ai/api/v1` thay vì `api.openai.com`. Vì OpenRouter tương thích chuẩn API OpenAI nên starter không cần điều chỉnh gì thêm ở tầng code.

`api-key` dùng cú pháp placeholder `${OPENROUTER_API_KEY}`. Lúc khởi động, Spring Boot tra biến môi trường cùng tên và thay thế giá trị vào đây. Cách này đảm bảo không có secret nào nằm trong mã nguồn hay file cấu hình, an toàn khi công khai repo lên GitHub.

`google/gemini-2.5-flash` theo định dạng `{nhà-cung-cấp}/{tên-model}` là chuẩn của OpenRouter để định danh model từ nhiều nhà cung cấp khác nhau.

## 6. Chạy ứng dụng với profile cloud

**Linux / macOS:**

```bash
export OPENROUTER_API_KEY=sk-or-xxxxxxxx
./gradlew bootRun --args='--spring.profiles.active=cloud'
```

Hoặc build JAR rồi chạy:

```bash
./gradlew bootJar
export OPENROUTER_API_KEY=sk-or-xxxxxxxx
java -jar build/libs/hybrid-ai-runtime-0.0.1-SNAPSHOT.jar --spring.profiles.active=cloud
```

Hoặc truyền profile qua biến môi trường:

```bash
export OPENROUTER_API_KEY=sk-or-xxxxxxxx
export SPRING_PROFILES_ACTIVE=cloud
java -jar build/libs/hybrid-ai-runtime-0.0.1-SNAPSHOT.jar
```

**Windows PowerShell:**

```powershell
$env:OPENROUTER_API_KEY = "sk-or-xxxxxxxx"
$env:SPRING_PROFILES_ACTIVE = "cloud"
.\gradlew.bat bootRun
```

Hoặc truyền profile qua tham số dòng lệnh:

```powershell
$env:OPENROUTER_API_KEY = "sk-or-xxxxxxxx"
.\gradlew.bat bootRun --args="--spring.profiles.active=cloud"
```

Spring Boot áp dụng thứ tự ưu tiên cấu hình từ cao đến thấp: tham số dòng lệnh, biến môi trường hệ điều hành, file `application-{profile}.properties`, rồi mới đến `application.properties`. Nhờ đó khi triển khai lên server hay container, chỉ cần đặt biến môi trường từ bên ngoài mà không cần chỉnh sửa file trong mã nguồn.

Nếu máy chưa có Gradle Wrapper, thay `./gradlew` bằng lệnh `gradle` (yêu cầu đã cài Gradle toàn cục trên hệ thống).
