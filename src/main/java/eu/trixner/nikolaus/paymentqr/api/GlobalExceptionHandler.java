package eu.trixner.nikolaus.paymentqr.api;

import eu.trixner.nikolaus.paymentqr.service.InvalidEpcInputException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationException(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        err -> err.getDefaultMessage() == null ? "Invalid value" : err.getDefaultMessage(),
                        (first, _) -> first));

        Map<String, String> globalErrors = ex.getBindingResult()
                .getGlobalErrors()
                .stream()
                .collect(Collectors.toMap(
                        ObjectError::getObjectName,
                        err -> err.getDefaultMessage() == null ? "Invalid value" : err.getDefaultMessage(),
                        (first, _) -> first));

        if (fieldErrors.size() == 1 && fieldErrors.containsKey("remittanceChoiceValid")) {
            return ResponseEntity.badRequest().body(new ErrorResponse(fieldErrors.get("remittanceChoiceValid")));
        }

        if (fieldErrors.isEmpty() && globalErrors.size() == 1) {
            return ResponseEntity.badRequest().body(new ErrorResponse(globalErrors.values().iterator().next()));
        }

        Map<String, String> details = new LinkedHashMap<>();
        details.putAll(fieldErrors);
        details.putAll(globalErrors);

        return ResponseEntity.badRequest().body(new ValidationErrorResponse("Validation failed", details));
    }

    @ExceptionHandler(InvalidEpcInputException.class)
    public ResponseEntity<ErrorResponse> handleInvalidInput(InvalidEpcInputException ex) {
        return ResponseEntity.badRequest().body(new ErrorResponse(ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse(ex.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableMessage(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("Malformed JSON request"));
    }
}
