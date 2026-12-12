# PaymentQR

Spring Boot service to create and download EPC QR codes (SEPA Credit Transfer format) as PNG files.

## Features

- REST endpoint to generate EPC QR code images
- Input sanitization and validation (including IBAN checksum and EPC field rules)
- Browser form at `/` to try the API without Swagger
- OpenAPI documentation via Swagger UI
- Docker build and archive export (`.tar.gz`) for VPS/Plesk deployment

## Requirements

- Java 25+
- Maven 3.9+
- Docker (optional, for image build/export)

## Run locally

```bash
mvn spring-boot:run
```

Then open:

- App/info page: `http://localhost:8080/`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`

## API

### Generate and download EPC QR code

- **Endpoint:** `POST /api/epc-qr/download`
- **Content-Type:** `application/json`
- **Response:** `image/png` (download)

Example request:

```json
{
  "iban": "DE89370400440532013000",
  "receiverName": "Max Mustermann",
  "amount": 12.34,
  "remittanceText": "Invoice 2026-001"
}
```

Important rule:

- Use **either** `remittanceReference` **or** `remittanceText`, not both.

## Docker

### Build image and export `.tar.gz` archive

```bash
mvn -Pdocker-archive -DskipTests verify
```

Generated artifact:

- `target/paymentqr-<version>.tar.gz`

This archive can be uploaded/imported for Docker-based deployment (e.g., on Plesk).

## Testing

```bash
mvn test
```

## Versioning

The release workflow increments the patch version in `pom.xml` when a push to `master` does not explicitly change it. Increase the version yourself when a minor or major release is intended.
