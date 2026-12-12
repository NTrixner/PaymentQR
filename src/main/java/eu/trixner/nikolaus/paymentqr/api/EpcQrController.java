package eu.trixner.nikolaus.paymentqr.api;

import eu.trixner.nikolaus.paymentqr.service.EpcQrService;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/epc-qr")
@RequiredArgsConstructor
public class EpcQrController {

    private final EpcQrService epcQrService;

    @Operation(summary = "Create and download an EPC QR code")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200",
                    description = "PNG QR code image",
                    content = @Content(
                            mediaType = MediaType.IMAGE_PNG_VALUE,
                            schema = @Schema(type = "string", format = "binary")
                    )),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid input data",
                    content = @Content(
                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                            schema = @Schema(oneOf = {ErrorResponse.class, ValidationErrorResponse.class}),
                            examples = {
                                    @ExampleObject(
                                            name = "remittanceChoiceError",
                                            value = "{\"error\":\"Provide either remittanceReference or remittanceText, not both\"}"),
                                    @ExampleObject(
                                            name = "fieldValidationError",
                                            value = "{\"error\":\"Validation failed\",\"details\":{\"iban\":\"size must be between 0 and 34\"}}")
                            }))
    })
    @PostMapping(value = "/download", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> createAndDownload(@Valid @RequestBody EpcQrRequest request) {
        byte[] qrImage = epcQrService.createEpcQrCode(request);

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("epc-qr.png").build().toString())
                .contentType(MediaType.IMAGE_PNG)
                .contentLength(qrImage.length)
                .body(qrImage);
    }

    @PostMapping(
            value = "/download-form",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.IMAGE_PNG_VALUE
    )
    @Hidden
    public ResponseEntity<byte[]> createAndDownloadFromForm(@Valid @ModelAttribute EpcQrRequest request) {
        byte[] qrImage = epcQrService.createEpcQrCode(request);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("epc-qr.png").build().toString())
                .contentType(MediaType.IMAGE_PNG)
                .contentLength(qrImage.length)
                .body(qrImage);
    }
}
