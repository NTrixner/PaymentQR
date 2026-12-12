package eu.trixner.nikolaus.paymentqr.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI paymentQrOpenApi() {
        return new OpenAPI().info(new Info()
                .title("PaymentQR API")
                .version("1.0")
                .description("Create EPC payment QR codes as downloadable PNG files."));
    }
}
