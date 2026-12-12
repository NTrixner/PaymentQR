package eu.trixner.nikolaus.paymentqr.api;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "ErrorResponse", description = "Readable API error response")
public record ErrorResponse(
        @Schema(example = "Provide either remittanceReference or remittanceText, not both")
        String error) {
}
