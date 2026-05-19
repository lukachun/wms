package com.wms.inventory.interfaces.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wms.modules.auth.service.JwtService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class InventoryControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;
    @Autowired private JdbcTemplate jdbcTemplate;

    private String token;

    @BeforeAll
    void seedInventory() {
        // Use unique IDs (99) to avoid conflicts with EndToEndFlowTest which uses warehouse/sku/location 1
        jdbcTemplate.execute(
            "INSERT INTO inventory (id, warehouse_id, owner_id, sku_id, location_id, batch_no, stock_status, " +
            "qty_on_hand, qty_available, qty_locked, qty_in_transit, version) " +
            "VALUES (8001, 99, 99, 99, 99, 'DDD-B001', 'QUALIFIED', 100, 80, 20, 0, 0)");
    }

    @BeforeEach
    void setUp() {
        token = jwtService.generateAccessToken(1L, "admin");
    }

    @Test
    @Order(1)
    void list_inventory_returns_seeded_data() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("batchNo", "DDD-B001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).at("/data");
        Assertions.assertTrue(data.get("records").size() > 0, "Should find inventory with batch DDD-B001");
        Assertions.assertEquals(100.0, data.get("records").get(0).get("qtyOnHand").asDouble());
        Assertions.assertEquals(80.0, data.get("records").get(0).get("qtyAvailable").asDouble());
    }

    @Test
    @Order(2)
    void list_inventory_with_pagination() throws Exception {
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("size", "5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.records").isArray())
            .andExpect(jsonPath("$.data.total").isNumber());
    }

    @Test
    @Order(3)
    void list_transactions() throws Exception {
        mockMvc.perform(get("/api/inventory/transactions")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.records").isArray());
    }

    @Test
    @Order(4)
    void freeze_then_verify_qty_changed() throws Exception {
        Map<String, Object> request = Map.of(
            "inventoryId", 8001,
            "qty", 10,
            "remark", "test freeze"
        );

        mockMvc.perform(post("/api/inventory/freeze")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        // Verify persistence
        MvcResult result = mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("batchNo", "DDD-B001"))
            .andReturn();

        JsonNode record = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records/0");
        Assertions.assertEquals(70.0, record.get("qtyAvailable").asDouble(),
            "Available should decrease by 10 after freeze");
        Assertions.assertEquals(30.0, record.get("qtyLocked").asDouble(),
            "Locked should increase by 10 after freeze");
    }

    @Test
    @Order(5)
    void freeze_invalid_inventory_returns_404() throws Exception {
        Map<String, Object> request = Map.of("inventoryId", 99999, "qty", 10);

        mockMvc.perform(post("/api/inventory/freeze")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    @Order(6)
    void unfreeze_success() throws Exception {
        // Unfreeze the 10 that was frozen in order 4
        Map<String, Object> unfreezeReq = Map.of("inventoryId", 8001, "qty", 10);
        mockMvc.perform(post("/api/inventory/unfreeze")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(unfreezeReq)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        // Verify available is restored to 80
        MvcResult result = mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("batchNo", "DDD-B001"))
            .andReturn();

        JsonNode record = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records/0");
        Assertions.assertEquals(80.0, record.get("qtyAvailable").asDouble(),
            "Available should be restored to 80 after unfreeze");
    }

    @Test
    @Order(7)
    void adjust_positive() throws Exception {
        Map<String, Object> request = Map.of("inventoryId", 8001, "adjustQty", 5);

        mockMvc.perform(post("/api/inventory/adjust")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        // Verify persistence: qtyOnHand should be 105, qtyAvailable should be 85
        MvcResult result = mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("batchNo", "DDD-B001"))
            .andReturn();

        JsonNode record = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records/0");
        Assertions.assertEquals(105.0, record.get("qtyOnHand").asDouble(),
            "On-hand should increase by 5 after positive adjust");
        Assertions.assertEquals(85.0, record.get("qtyAvailable").asDouble(),
            "Available should increase by 5 after positive adjust");
    }

    @Test
    @Order(8)
    void endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/inventory"))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/inventory/freeze")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());
    }
}
