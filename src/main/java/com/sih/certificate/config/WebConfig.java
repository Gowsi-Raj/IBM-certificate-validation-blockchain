package com.sih.certificate.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        // ✅ existing mapping (keep)
        // ✅ added mapping (src/main/resources/static/qrcodes) to match your QRCodeUtil output
        String projectDir = System.getProperty("user.dir").replace("\\", "/");
        String srcQrPath = "file:" + projectDir + "/src/main/resources/static/qrcodes/";

        registry.addResourceHandler("/qrcodes/**")
                .addResourceLocations("file:qrcodes/")        // existing (keep)
                .addResourceLocations(srcQrPath);             // ✅ added (needed)
    }
}