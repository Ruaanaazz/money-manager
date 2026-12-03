package com.moneymanager;

import com.fasterxml.jackson.databind.*;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ApiTest {
    @Autowired MockMvc http;
    @Autowired ObjectMapper json;

    @Test
    void activationAuthenticationAndLedgerWithOwnerIsolation() throws Exception {
        String alice = register("alice@example.com");
        String bob = register("bob@example.com");
        http.perform(get("/dashboard")).andExpect(status().isUnauthorized());
        http.perform(get("/profile").header("Authorization", alice)).andExpect(jsonPath("$.email").value("alice@example.com"));

        var category = http.perform(post("/categories").header("Authorization", alice)
            .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Salary\",\"kind\":\"INCOME\"}"))
            .andExpect(status().isCreated()).andReturn();
        long id = read(category).path("id").asLong();
        var input = Map.of("title", "Monthly salary", "kind", "INCOME", "categoryId", id, "amount", "1500.50", "date", "2026-01-15");
        http.perform(post("/transactions").header("Authorization", bob)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(input)))
            .andExpect(status().isNotFound());

        var result = http.perform(post("/transactions").header("Authorization", alice)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(input)))
            .andExpect(status().isCreated()).andReturn();
        long transaction = read(result).path("id").asLong();

        http.perform(get("/transactions/" + transaction).header("Authorization", bob)).andExpect(status().isNotFound());
        http.perform(get("/filter").param("search", "salary").param("kind", "INCOME").param("from", "2026-01-01")
            .header("Authorization", alice)).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1));
        http.perform(get("/transactions").param("from", "2026-02-01").param("to", "2026-01-01")
            .header("Authorization", alice)).andExpect(status().isBadRequest());
        http.perform(get("/dashboard").param("month", "2026-01").header("Authorization", alice))
            .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(1500.50))
            .andExpect(jsonPath("$.current.savingsRate").value(100.0));
        http.perform(delete("/categories/" + id).header("Authorization", alice)).andExpect(status().isConflict());

        var file = http.perform(get("/transactions/export").header("Authorization", alice))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            assertThat(workbook.getSheetAt(0).getRow(1).getCell(4).getNumericCellValue()).isEqualTo(1500.50);
        }
        http.perform(post("/transactions/export/email").header("Authorization", alice)).andExpect(status().isServiceUnavailable());
        http.perform(put("/profile").header("Authorization", alice).contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Updated Name\"}")).andExpect(jsonPath("$.name").value("Updated Name"));
        http.perform(delete("/transactions/" + transaction).header("Authorization", alice)).andExpect(status().isNoContent());
        http.perform(delete("/categories/" + id).header("Authorization", alice)).andExpect(status().isNoContent());
    }

    @Test
    void updatesDescriptionWithoutChangingIncomeCategory() throws Exception {
        String token = register("editor@example.com");
        var salary = http.perform(post("/categories").header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(Map.of("name", "Salary", "kind", "INCOME"))))
            .andExpect(status().isCreated()).andReturn();
        long categoryId = read(salary).path("id").asLong();
        var entry = new java.util.HashMap<String, Object>(Map.of(
            "title", "1st month", "kind", "INCOME", "categoryId", categoryId, "amount", "35000", "date", "2026-12-03"));
        var created = http.perform(post("/transactions").header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(entry)))
            .andExpect(status().isCreated()).andReturn();
        String path = "/transactions/" + read(created).path("id").asLong();

        entry.put("title", "First month salary");
        http.perform(put(path).header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(entry)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("First month salary"))
            .andExpect(jsonPath("$.category.id").value(categoryId));
        http.perform(get(path).header("Authorization", token))
            .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("First month salary"));

        entry.put("kind", "EXPENSE");
        http.perform(put(path).header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(entry)))
            .andExpect(status().isBadRequest());
    }

    private String register(String email) throws Exception {
        var credentials = Map.of("email", email, "password", "test-only-strong-password");
        var registration = http.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(Map.of("name", "Test Account", "email", email, "password", credentials.get("password")))))
            .andExpect(status().isCreated()).andReturn();
        String token = URI.create(read(registration).path("activationUrl").asText()).getFragment().substring("token=".length());
        var login = post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(credentials));
        http.perform(login).andExpect(status().isForbidden());
        var activation = post("/auth/activate").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsBytes(Map.of("token", token, "password", credentials.get("password"))));
        http.perform(activation).andExpect(status().isNoContent());
        http.perform(activation).andExpect(status().isBadRequest());
        var session = http.perform(login).andExpect(status().isOk()).andReturn();
        return "Bearer " + read(session).path("token").asText();
    }

    private JsonNode read(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsByteArray());
    }
}
