package com.wms.modules.outbound;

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
    void create_outbound_order_then_verify_persisted() throws Exception {
        mockMvc.perform(post("/api/outbound-orders")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "bizType", "SALES",
                    "warehouseId", 1,
                    "customerId", 1,
                    "remark", "Persist test outbound",
                    "items", List.of(
                        Map.of("skuId", 1, "requiredQty", 50)
                    )
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult listResult = mockMvc.perform(get("/api/outbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("status", "NEW"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode records = objectMapper.readTree(listResult.getResponse().getContentAsString())
            .at("/data/records");
        Assertions.assertTrue(records.size() > 0, "Should have at least one NEW outbound order");

        JsonNode order = records.get(0);
        Assertions.assertTrue(order.get("orderNo").asText().startsWith("OUT"),
            "Order number should start with OUT");
        Assertions.assertEquals("NEW", order.get("status").asText());
        Assertions.assertEquals("SALES", order.get("bizType").asText());

        long orderId = order.get("id").asLong();
        MvcResult detailResult = mockMvc.perform(get("/api/outbound-orders/" + orderId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode detail = objectMapper.readTree(detailResult.getResponse().getContentAsString());
        JsonNode items = detail.at("/data/items");
        Assertions.assertTrue(items.size() > 0, "Order should have items");
        Assertions.assertEquals(50.0, items.get(0).get("requiredQty").asDouble());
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
            .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void ship_nonexistent_order_returns_error() throws Exception {
        mockMvc.perform(post("/api/outbound-orders/9999/ship")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(404));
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
