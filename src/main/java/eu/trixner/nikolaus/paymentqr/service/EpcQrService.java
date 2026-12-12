package eu.trixner.nikolaus.paymentqr.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import eu.trixner.nikolaus.paymentqr.api.EpcQrRequest;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class EpcQrService {

    private static final Pattern IBAN_PATTERN = Pattern.compile("^[A-Z]{2}[0-9A-Z]{13,32}$");
    private static final Pattern BIC_PATTERN = Pattern.compile("^[A-Z0-9]{8}([A-Z0-9]{3})?$");
    private static final Pattern PURPOSE_CODE_PATTERN = Pattern.compile("^[A-Z]{4}$");
    private static final Pattern REFERENCE_PATTERN = Pattern.compile("^RF[0-9]{2}[A-Z0-9]{1,31}$");
    private static final Pattern ALLOWED_TEXT_PATTERN =
            Pattern.compile("^[A-Za-z0-9 +*%$\\-/().,'=:;?@]*$");

    public byte[] createEpcQrCode(EpcQrRequest request) {
        String iban = sanitizeAndValidateIban(request.getIban());
        String receiverName = sanitizeAndValidateText(request.getReceiverName(), 70, true, "Receiver name");
        String bic = sanitizeAndValidateBic(request.getBic());
        String purposeCode = sanitizeAndValidatePurposeCode(request.getPurposeCode());
        String remittanceReference = sanitizeAndValidateReference(request.getRemittanceReference());
        String remittanceText = sanitizeAndValidateText(request.getRemittanceText(), 140, false, "Remittance text");
        String paymentInfo = sanitizeAndValidateText(request.getPaymentInformation(), 70, false, "Payment information");
        String amount = sanitizeAndValidateAmount(request.getAmount());

        if (!remittanceReference.isEmpty() && !remittanceText.isEmpty()) {
            throw new InvalidEpcInputException("Provide either remittanceReference or remittanceText, not both");
        }

        String payload = String.join("\n",
                "BCD",
                "002",
                "1",
                "SCT",
                bic,
                receiverName,
                iban,
                amount,
                purposeCode,
                remittanceReference,
                remittanceText,
                paymentInfo);

        return generateQrCodePng(payload);
    }

    private String sanitizeAndValidateAmount(BigDecimal amount) {
        if (amount == null) {
            throw new InvalidEpcInputException("Amount is required");
        }
        if (amount.scale() > 2) {
            throw new InvalidEpcInputException("Amount may contain at most two decimal places");
        }
        BigDecimal sanitized = amount.setScale(2, RoundingMode.HALF_UP);
        if (sanitized.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidEpcInputException("Amount must be greater than zero");
        }
        if (sanitized.compareTo(new BigDecimal("999999999.99")) > 0) {
            throw new InvalidEpcInputException("Amount exceeds maximum EPC value");
        }
        return "EUR" + sanitized.toPlainString();
    }

    private String sanitizeAndValidateIban(String ibanRaw) {
        String cleaned = sanitizeBasic(ibanRaw).replace(" ", "").toUpperCase();
        if (cleaned.isEmpty()) {
            throw new InvalidEpcInputException("IBAN is required");
        }
        if (!IBAN_PATTERN.matcher(cleaned).matches()) {
            throw new InvalidEpcInputException("IBAN has invalid format");
        }
        if (!isValidIbanChecksum(cleaned)) {
            throw new InvalidEpcInputException("IBAN checksum is invalid");
        }
        return cleaned;
    }

    private String sanitizeAndValidateBic(String bicRaw) {
        if (bicRaw == null || bicRaw.isBlank()) {
            return "";
        }
        String cleaned = sanitizeBasic(bicRaw).replace(" ", "").toUpperCase();
        if (!BIC_PATTERN.matcher(cleaned).matches()) {
            throw new InvalidEpcInputException("BIC has invalid format");
        }
        return cleaned;
    }

    private String sanitizeAndValidatePurposeCode(String purposeCodeRaw) {
        if (purposeCodeRaw == null || purposeCodeRaw.isBlank()) {
            return "";
        }
        String cleaned = sanitizeBasic(purposeCodeRaw).replace(" ", "").toUpperCase();
        if (!PURPOSE_CODE_PATTERN.matcher(cleaned).matches()) {
            throw new InvalidEpcInputException("Purpose code must be four letters");
        }
        return cleaned;
    }

    private String sanitizeAndValidateReference(String referenceRaw) {
        if (referenceRaw == null || referenceRaw.isBlank()) {
            return "";
        }
        String cleaned = sanitizeBasic(referenceRaw).replace(" ", "").toUpperCase();
        if (!REFERENCE_PATTERN.matcher(cleaned).matches()) {
            throw new InvalidEpcInputException("Remittance reference must be a valid Creditor Reference");
        }
        if (!isValidCreditorReference(cleaned)) {
            throw new InvalidEpcInputException("Remittance reference checksum is invalid");
        }
        return cleaned;
    }

    private boolean isValidCreditorReference(String reference) {
        String rearranged = reference.substring(4) + reference.substring(0, 4);
        StringBuilder numeric = new StringBuilder();
        for (char c : rearranged.toCharArray()) {
            if (Character.isDigit(c)) {
                numeric.append(c);
            } else if (Character.isLetter(c)) {
                numeric.append((int) c - 55);
            } else {
                return false;
            }
        }
        int remainder = 0;
        for (char c : numeric.toString().toCharArray()) {
            remainder = (remainder * 10 + (c - '0')) % 97;
        }
        return remainder == 1;
    }

    private String sanitizeAndValidateText(String value, int maxLength, boolean required, String fieldName) {
        String cleaned = sanitizeBasic(value);
        if (required && cleaned.isEmpty()) {
            throw new InvalidEpcInputException(fieldName + " is required");
        }
        if (cleaned.length() > maxLength) {
            throw new InvalidEpcInputException(fieldName + " exceeds maximum length");
        }
        if (!ALLOWED_TEXT_PATTERN.matcher(cleaned).matches()) {
            throw new InvalidEpcInputException(fieldName + " contains invalid characters");
        }
        return cleaned;
    }

    private String sanitizeBasic(String raw) {
        if (raw == null) {
            return "";
        }
        String normalized = Normalizer.normalize(raw, Normalizer.Form.NFKC);
        String withoutControl = normalized.replaceAll("[\\p{Cntrl}&&[^\n\t]]", "");
        return withoutControl.trim().replaceAll("\\s{2,}", " ");
    }

    private boolean isValidIbanChecksum(String iban) {
        String rearranged = iban.substring(4) + iban.substring(0, 4);
        StringBuilder numeric = new StringBuilder();
        for (char c : rearranged.toCharArray()) {
            if (Character.isDigit(c)) {
                numeric.append(c);
            } else if (Character.isLetter(c)) {
                numeric.append((int) c - 55);
            } else {
                return false;
            }
        }
        int remainder = 0;
        for (char c : numeric.toString().toCharArray()) {
            remainder = (remainder * 10 + (c - '0')) % 97;
        }
        return remainder == 1;
    }

    private byte[] generateQrCodePng(String payload) {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
            BitMatrix matrix = new QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 400, 400, hints);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            return output.toByteArray();
        } catch (WriterException | IOException e) {
            throw new InvalidEpcInputException("Unable to generate QR code");
        }
    }
}
