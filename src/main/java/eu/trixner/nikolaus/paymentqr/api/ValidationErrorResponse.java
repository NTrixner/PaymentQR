package eu.trixner.nikolaus.paymentqr.api;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

@Schema(name = "ValidationErrorResponse", description = "Validation error details for one or more request fields")
public record ValidationErrorResponse(
        @Schema(example = "Validation failed")
        String error,
        @Schema(
                example = "{\"iban\":\"size must be between 0 and 34\",\"receiverName\":\"must not be blank\"}")
        Map<String, String> details) {
}
