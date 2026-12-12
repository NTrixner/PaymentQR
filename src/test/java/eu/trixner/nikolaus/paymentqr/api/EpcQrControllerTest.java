package eu.trixner.nikolaus.paymentqr.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EpcQrControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldCreateQrCodePng() throws Exception {
        String payload = """
                {
                  "iban": "DE89370400440532013000",
                  "receiverName": "Max Mustermann",
                  "amount": 12.34,
                  "remittanceText": "Invoice 2026-001"
                }
                """;

        mockMvc.perform(post("/api/epc-qr/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"epc-qr.png\""));
    }

    @Test
    void shouldRejectInvalidIban() throws Exception {
        String payload = """
                {
                  "iban": "DE123",
                  "receiverName": "Max Mustermann",
                  "amount": 12.34,
                  "remittanceText": "Invoice 2026-001"
                }
                """;

        mockMvc.perform(post("/api/epc-qr/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectBothRemittanceReferenceAndText() throws Exception {
        String payload = """
                {
                  "iban": "DE89370400440532013000",
                  "receiverName": "Max Mustermann",
                  "amount": 12.34,
                  "remittanceReference": "RF18539007547034",
                  "remittanceText": "Invoice 2026-001"
                }
                """;

        mockMvc.perform(post("/api/epc-qr/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.error").value("Provide either remittanceReference or remittanceText, not both"));
    }

    @Test
    void shouldRejectInvalidCreditorReferenceChecksum() throws Exception {
        String payload = """
                {
                  "iban": "DE89370400440532013000",
                  "receiverName": "Max Mustermann",
                  "amount": 12.34,
                  "remittanceReference": "RF00AAAA"
                }
                """;

        mockMvc.perform(post("/api/epc-qr/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Remittance reference checksum is invalid"));
    }

    @Test
    void shouldRejectMalformedJson() throws Exception {
        mockMvc.perform(post("/api/epc-qr/download")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Malformed JSON request"));
    }
}
