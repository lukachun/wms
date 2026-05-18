package com.wms.modules.inventory;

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
class InventoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String token;

    @BeforeAll
    void seedInventory() {
        jdbcTemplate.execute(
            "INSERT INTO inventory (id, warehouse_id, owner_id, sku_id, location_id, batch_no, stock_status, " +
            "qty_on_hand, qty_available, qty_locked, qty_in_transit, version) " +
            "VALUES (9001, 1, 1, 1, 1, 'CTRL-B001', 'QUALIFIED', 100, 80, 20, 0, 0)");
    }

    @BeforeEach
    void setUp() {
        token = jwtService.generateAccessToken(1L, "admin");
    }

    @Test
    void list_inventory_returns_seeded_data() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("batchNo", "CTRL-B001"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andReturn();

        JsonNode records = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records");
        Assertions.assertTrue(records.size() > 0, "Should find inventory with batch CTRL-B001");
        Assertions.assertEquals(100.0, records.get(0).get("qtyOnHand").asDouble());
        Assertions.assertEquals(80.0, records.get(0).get("qtyAvailable").asDouble());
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
    void freeze_then_verify_qty_changed_in_db() throws Exception {
        Map<String, Object> request = Map.of(
            "inventoryId", 9001,
            "qty", 10,
            "remark", "test freeze"
        );

        mockMvc.perform(post("/api/inventory/freeze")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult result = mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("batchNo", "CTRL-B001"))
            .andReturn();

        JsonNode record = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records/0");
        Assertions.assertEquals(70.0, record.get("qtyAvailable").asDouble(),
            "Available should decrease by 10 after freeze");
        Assertions.assertEquals(30.0, record.get("qtyLocked").asDouble(),
            "Locked should increase by 10 after freeze");

        MvcResult txResult = mockMvc.perform(get("/api/inventory/transactions")
                .header("Authorization", "Bearer " + token)
                .param("bizType", "FREEZE"))
            .andReturn();

        JsonNode txRecords = objectMapper.readTree(txResult.getResponse().getContentAsString())
            .at("/data/records");
        Assertions.assertTrue(txRecords.size() > 0,
            "Freeze should create an inventory transaction record");
    }

    @Test
    void freeze_stock_with_invalid_inventory_returns_404() throws Exception {
        Map<String, Object> request = Map.of(
            "inventoryId", 99999,
            "qty", 10,
            "remark", "test freeze"
        );

        mockMvc.perform(post("/api/inventory/freeze")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(404));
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
