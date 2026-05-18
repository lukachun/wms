package com.wms.modules.stocktake;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wms.modules.auth.service.JwtService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StocktakeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    private String token;

    @BeforeEach
    void setUp() {
        token = jwtService.generateAccessToken(1L, "admin");
    }

    @Test
    void create_stocktake_order_then_verify_persisted() throws Exception {
        MvcResult createResult = mockMvc.perform(post("/api/stocktakes")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseId", 1,
                    "stocktakeType", "PARTIAL",
                    "stocktakeMethod", "BLIND",
                    "remark", "Persist test stocktake",
                    "locationIds", List.of(1, 2)
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.orderNo").exists())
            .andReturn();

        JsonNode createData = objectMapper.readTree(createResult.getResponse().getContentAsString())
            .at("/data");
        String orderNo = createData.get("orderNo").asText();
        Assertions.assertTrue(orderNo.startsWith("ST"), "Stocktake order no should start with ST");

        MvcResult listResult = mockMvc.perform(get("/api/stocktakes")
                .header("Authorization", "Bearer " + token)
                .param("status", "CREATED"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode records = objectMapper.readTree(listResult.getResponse().getContentAsString())
            .at("/data/records");
        boolean found = false;
        for (int i = 0; i < records.size(); i++) {
            if (orderNo.equals(records.get(i).get("orderNo").asText())) {
                Assertions.assertEquals("CREATED", records.get(i).get("status").asText());
                Assertions.assertEquals("PARTIAL", records.get(i).get("stocktakeType").asText());
                found = true;
                break;
            }
        }
        Assertions.assertTrue(found, "Created stocktake order should be found in list");
    }

    @Test
    void list_stocktake_orders() throws Exception {
        mockMvc.perform(get("/api/stocktakes")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void review_nonexistent_order_returns_error() throws Exception {
        mockMvc.perform(post("/api/stocktakes/9999/review")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void adjust_nonexistent_order_returns_error() throws Exception {
        mockMvc.perform(post("/api/stocktakes/9999/adjust")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void stocktake_endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/stocktakes"))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/stocktakes")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());
    }
}
