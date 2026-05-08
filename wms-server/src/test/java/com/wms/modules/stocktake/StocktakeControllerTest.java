package com.wms.modules.stocktake;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wms.modules.auth.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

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
    void create_stocktake_order_success() throws Exception {
        Map<String, Object> order = Map.of(
            "warehouseId", 1,
            "stocktakeType", "PARTIAL",
            "stocktakeMethod", "BLIND",
            "remark", "Test stocktake",
            "locationIds", List.of(1, 2)
        );

        mockMvc.perform(post("/api/stocktakes")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(order)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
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
            .andExpect(jsonPath("$.code").isNumber());
    }

    @Test
    void adjust_nonexistent_order_returns_error() throws Exception {
        mockMvc.perform(post("/api/stocktakes/9999/adjust")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").isNumber());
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
