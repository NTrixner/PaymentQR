package eu.trixner.nikolaus.paymentqr.api;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class EpcQrRequest {

    @NotBlank
    @Size(max = 34)
    private String iban;

    @NotBlank
    @Size(max = 70)
    private String receiverName;

    @NotNull
    @DecimalMin(value = "0.01")
    @Digits(integer = 9, fraction = 2)
    private BigDecimal amount;

    @Size(max = 11)
    private String bic;

    @Size(max = 4)
    private String purposeCode;

    @Size(max = 35)
    private String remittanceReference;

    @Size(max = 140)
    private String remittanceText;

    @Size(max = 70)
    private String paymentInformation;
    
}
