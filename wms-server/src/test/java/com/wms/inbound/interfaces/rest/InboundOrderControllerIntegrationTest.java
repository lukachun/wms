package com.wms.inbound.interfaces.rest;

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
class InboundOrderControllerIntegrationTest {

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
    void create_inbound_order_then_verify_persisted() throws Exception {
        mockMvc.perform(post("/api/inbound-orders")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "bizType", "PURCHASE",
                    "warehouseId", 1,
                    "supplierId", 1,
                    "remark", "DDD persist test",
                    "items", List.of(
                        Map.of("skuId", 1, "expectedQty", 100, "batchNo", "B-DDD")
                    )
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        // Verify persisted via list
        MvcResult listResult = mockMvc.perform(get("/api/inbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("status", "NEW"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode records = objectMapper.readTree(listResult.getResponse().getContentAsString())
            .at("/data/records");
        Assertions.assertTrue(records.size() > 0, "Should have at least one NEW inbound order");

        JsonNode order = records.get(0);
        Assertions.assertTrue(order.get("orderNo").asText().startsWith("IN"),
            "Order number should start with IN");
        Assertions.assertEquals("NEW", order.get("status").asText());
        Assertions.assertEquals("PURCHASE", order.get("bizType").asText());

        // Verify detail endpoint
        long orderId = order.get("id").asLong();
        MvcResult detailResult = mockMvc.perform(get("/api/inbound-orders/" + orderId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode detail = objectMapper.readTree(detailResult.getResponse().getContentAsString());
        JsonNode items = detail.at("/data/items");
        Assertions.assertTrue(items.size() > 0, "Order should have items");
        Assertions.assertEquals(100.0, items.get(0).get("expectedQty").asDouble());
    }

    @Test
    void list_inbound_orders_with_status_filter() throws Exception {
        mockMvc.perform(get("/api/inbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("status", "NEW"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void cancel_nonexistent_order_returns_error() throws Exception {
        mockMvc.perform(post("/api/inbound-orders/9999/cancel")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void create_order_without_auth() throws Exception {
        mockMvc.perform(post("/api/inbound-orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void list_putaway_tasks() throws Exception {
        mockMvc.perform(get("/api/putaway-tasks")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void list_putaway_tasks_with_status_filter() throws Exception {
        mockMvc.perform(get("/api/putaway-tasks")
                .header("Authorization", "Bearer " + token)
                .param("status", "PENDING"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void confirm_nonexistent_putaway_task_returns_error() throws Exception {
        Map<String, Object> request = Map.of(
            "toLocationId", 2,
            "operatorId", 1
        );

        mockMvc.perform(post("/api/putaway-tasks/9999/confirm")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void putaway_endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/putaway-tasks"))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/putaway-tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());
    }
}
