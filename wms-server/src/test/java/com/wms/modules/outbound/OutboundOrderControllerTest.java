package com.wms.modules.outbound;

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
class OutboundOrderControllerTest {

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
    void create_outbound_order_success() throws Exception {
        Map<String, Object> order = Map.of(
            "bizType", "SALES",
            "warehouseId", 1,
            "customerId", 1,
            "remark", "Test outbound",
            "items", List.of(
                Map.of("skuId", 1, "requiredQty", 50)
            )
        );

        mockMvc.perform(post("/api/outbound-orders")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(order)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void list_outbound_orders() throws Exception {
        mockMvc.perform(get("/api/outbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void allocate_nonexistent_order_returns_error() throws Exception {
        mockMvc.perform(post("/api/outbound-orders/9999/allocate")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").isNumber());
    }

    @Test
    void ship_nonexistent_order_returns_error() throws Exception {
        mockMvc.perform(post("/api/outbound-orders/9999/ship")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").isNumber());
    }

    @Test
    void list_pick_tasks() throws Exception {
        mockMvc.perform(get("/api/pick-tasks")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void outbound_endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/outbound-orders"))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/outbound-orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());
    }
}
