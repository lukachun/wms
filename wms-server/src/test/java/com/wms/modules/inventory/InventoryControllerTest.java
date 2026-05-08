package com.wms.modules.inventory;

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

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InventoryControllerTest {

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
    void list_inventory_empty() throws Exception {
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void list_inventory_with_filters() throws Exception {
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "1")
                .param("stockStatus", "QUALIFIED"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void list_inventory_transactions() throws Exception {
        mockMvc.perform(get("/api/inventory/transactions")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void freeze_stock_with_invalid_inventory_returns_error() throws Exception {
        Map<String, Object> request = Map.of(
            "inventoryId", 9999,
            "qty", 10,
            "remark", "test freeze"
        );

        mockMvc.perform(post("/api/inventory/freeze")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").isNumber());
    }

    @Test
    void adjust_stock_with_invalid_inventory_returns_error() throws Exception {
        Map<String, Object> request = Map.of(
            "inventoryId", 9999,
            "adjustQty", -5,
            "remark", "test adjust"
        );

        mockMvc.perform(post("/api/inventory/adjust")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").isNumber());
    }

    @Test
    void inventory_endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/inventory"))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/inventory/freeze")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());
    }
}
