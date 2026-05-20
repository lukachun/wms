package com.wms.modules;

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

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end integration test covering the complete WMS business flow:
 * 1. Inbound: create order → receive goods → inventory increases
 * 2. Outbound: create order → allocate → pick → ship → inventory decreases
 * 3. Stocktake: create order → count → review → adjust inventory
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EndToEndFlowTest {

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
    void seedMasterData() {
        jdbcTemplate.execute("MERGE INTO warehouse (id, warehouse_code, warehouse_name, status) KEY(id) VALUES (1, 'WH01', 'Main Warehouse', 1)");
        jdbcTemplate.execute("MERGE INTO warehouse_zone (id, warehouse_id, zone_code, zone_name, status) KEY(id) VALUES (1, 1, 'Z01', 'Zone A', 1)");
        jdbcTemplate.execute("MERGE INTO warehouse_location (id, warehouse_id, zone_id, location_code, status) KEY(id) VALUES (1, 1, 1, 'A-01-01', 1)");
        jdbcTemplate.execute("MERGE INTO warehouse_location (id, warehouse_id, zone_id, location_code, status) KEY(id) VALUES (2, 1, 1, 'A-01-02', 1)");
        jdbcTemplate.execute("MERGE INTO owner (id, owner_code, owner_name, status) KEY(id) VALUES (1, 'OWN01', 'Owner One', 1)");
        jdbcTemplate.execute("MERGE INTO supplier (id, supplier_code, supplier_name, status) KEY(id) VALUES (1, 'SUP01', 'Supplier One', 1)");
        jdbcTemplate.execute("MERGE INTO customer (id, customer_code, customer_name, status) KEY(id) VALUES (1, 'CUS01', 'Customer One', 1)");
        jdbcTemplate.execute("MERGE INTO sku (id, sku_code, sku_name, unit, status) KEY(id) VALUES (1, 'SKU001', 'Widget A', 'PCS', 1)");
        jdbcTemplate.execute("MERGE INTO sku (id, sku_code, sku_name, unit, status) KEY(id) VALUES (2, 'SKU002', 'Widget B', 'PCS', 1)");
    }

    @BeforeEach
    void setUp() {
        token = jwtService.generateAccessToken(1L, "admin");
    }

    // ==================== Flow 1: Inbound → Inventory ====================

    @Test
    @Order(1)
    void step1_create_inbound_order() throws Exception {
        Map<String, Object> request = Map.of(
            "bizType", "PURCHASE",
            "warehouseId", 1,
            "ownerId", 1,
            "supplierId", 1,
            "remark", "E2E test inbound",
            "items", List.of(
                Map.of("skuId", 1, "expectedQty", 100, "batchNo", "BATCH001"),
                Map.of("skuId", 2, "expectedQty", 50, "batchNo", "BATCH002")
            )
        );

        mockMvc.perform(post("/api/inbound-orders")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(2)
    void step2_verify_inbound_order_created() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/inbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("status", "NEW"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.records").isArray())
            .andExpect(jsonPath("$.data.records[0].status").value("NEW"))
            .andReturn();

        // Verify order has 'IN' prefix
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String orderNo = json.at("/data/records/0/orderNo").asText();
        Assertions.assertTrue(orderNo.startsWith("IN"));
    }

    @Test
    @Order(3)
    void step3_receive_inbound_item1() throws Exception {
        // Get the order detail to find orderId and itemId
        MvcResult listResult = mockMvc.perform(get("/api/inbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("status", "NEW"))
            .andReturn();

        JsonNode json = objectMapper.readTree(listResult.getResponse().getContentAsString());
        long orderId = json.at("/data/records/0/id").asLong();

        // Get order detail to find item IDs
        MvcResult detailResult = mockMvc.perform(get("/api/inbound-orders/" + orderId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode detail = objectMapper.readTree(detailResult.getResponse().getContentAsString());
        long itemId = detail.at("/data/items/0/id").asLong();

        // Receive full quantity for item 1
        Map<String, Object> receiveRequest = Map.of(
            "itemId", itemId,
            "qty", 100,
            "batchNo", "BATCH001",
            "operatorId", 1
        );

        mockMvc.perform(post("/api/inbound-orders/" + orderId + "/receive")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(receiveRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(4)
    void step4_receive_inbound_item2() throws Exception {
        MvcResult listResult = mockMvc.perform(get("/api/inbound-orders")
                .header("Authorization", "Bearer " + token))
            .andReturn();

        JsonNode json = objectMapper.readTree(listResult.getResponse().getContentAsString());
        long orderId = json.at("/data/records/0/id").asLong();

        MvcResult detailResult = mockMvc.perform(get("/api/inbound-orders/" + orderId)
                .header("Authorization", "Bearer " + token))
            .andReturn();

        JsonNode detail = objectMapper.readTree(detailResult.getResponse().getContentAsString());
        long itemId = detail.at("/data/items/1/id").asLong();

        // Receive full quantity for item 2
        Map<String, Object> receiveRequest = Map.of(
            "itemId", itemId,
            "qty", 50,
            "batchNo", "BATCH002",
            "operatorId", 1
        );

        mockMvc.perform(post("/api/inbound-orders/" + orderId + "/receive")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(receiveRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(5)
    void step5_verify_inbound_order_fully_received() throws Exception {
        MvcResult listResult = mockMvc.perform(get("/api/inbound-orders")
                .header("Authorization", "Bearer " + token))
            .andReturn();

        JsonNode json = objectMapper.readTree(listResult.getResponse().getContentAsString());
        String status = json.at("/data/records/0/status").asText();
        Assertions.assertEquals("RECEIVED", status);
    }

    @Test
    @Order(6)
    void step6_verify_inventory_created_after_inbound() throws Exception {
        // Check inventory for SKU1 - should have 100
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.records[0].qtyOnHand").value(100))
            .andExpect(jsonPath("$.data.records[0].qtyAvailable").value(100))
            .andExpect(jsonPath("$.data.records[0].qtyLocked").value(0));

        // Check inventory for SKU2 - should have 50
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.records[0].qtyOnHand").value(50))
            .andExpect(jsonPath("$.data.records[0].qtyAvailable").value(50));
    }

    @Test
    @Order(7)
    void step7_verify_inventory_transactions_recorded() throws Exception {
        mockMvc.perform(get("/api/inventory/transactions")
                .header("Authorization", "Bearer " + token)
                .param("bizType", "INBOUND"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.records").isArray())
            .andExpect(jsonPath("$.data.total").value(2));
    }

    // ==================== Flow 2: Outbound (allocate → pick → ship) ====================

    @Test
    @Order(10)
    void step10_create_outbound_order() throws Exception {
        Map<String, Object> request = Map.of(
            "bizType", "SALES",
            "warehouseId", 1,
            "ownerId", 1,
            "customerId", 1,
            "remark", "E2E test outbound",
            "items", List.of(
                Map.of("skuId", 1, "requiredQty", 30)
            )
        );

        mockMvc.perform(post("/api/outbound-orders")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(11)
    void step11_allocate_outbound_order() throws Exception {
        // Find the outbound order
        MvcResult result = mockMvc.perform(get("/api/outbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("status", "NEW"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        long orderId = json.at("/data/records/0/id").asLong();

        // Allocate
        mockMvc.perform(post("/api/outbound-orders/" + orderId + "/allocate")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(12)
    void step12_verify_inventory_locked_after_allocation() throws Exception {
        // After allocating 30 of SKU1: available should be 70, locked should be 30
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.records[0].qtyOnHand").value(100))
            .andExpect(jsonPath("$.data.records[0].qtyAvailable").value(70))
            .andExpect(jsonPath("$.data.records[0].qtyLocked").value(30));
    }

    @Test
    @Order(13)
    void step13_verify_pick_tasks_created() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/pick-tasks")
                .header("Authorization", "Bearer " + token)
                .param("status", "PENDING"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.records").isArray())
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        Assertions.assertTrue(json.at("/data/total").asInt() > 0);
    }

    @Test
    @Order(14)
    void step14_confirm_pick() throws Exception {
        // Get pick tasks
        MvcResult result = mockMvc.perform(get("/api/pick-tasks")
                .header("Authorization", "Bearer " + token)
                .param("status", "PENDING"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        long taskId = json.at("/data/records/0/id").asLong();

        // Confirm pick
        Map<String, Object> confirmRequest = Map.of(
            "pickedQty", 30,
            "operatorId", 1
        );

        mockMvc.perform(post("/api/pick-tasks/" + taskId + "/confirm")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(confirmRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(15)
    void step15_verify_outbound_order_picked() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/outbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("status", "PICKED"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        Assertions.assertTrue(json.at("/data/total").asInt() > 0);
    }

    @Test
    @Order(16)
    void step16_ship_outbound_order() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/outbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("status", "PICKED"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        long orderId = json.at("/data/records/0/id").asLong();

        mockMvc.perform(post("/api/outbound-orders/" + orderId + "/ship")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(17)
    void step17_verify_inventory_deducted_after_ship() throws Exception {
        // After shipping 30 of SKU1: onHand=70, available=70, locked=0
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.records[0].qtyOnHand").value(70))
            .andExpect(jsonPath("$.data.records[0].qtyAvailable").value(70))
            .andExpect(jsonPath("$.data.records[0].qtyLocked").value(0));
    }

    @Test
    @Order(18)
    void step18_verify_outbound_order_shipped() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/outbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("status", "SHIPPED"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        Assertions.assertTrue(json.at("/data/total").asInt() > 0);
    }

    // ==================== Flow 3: Stocktake ====================

    @Test
    @Order(20)
    void step20_create_stocktake_order() throws Exception {
        // Create a stocktake for location 1 (which has SKU1 inventory from inbound)
        Map<String, Object> request = Map.of(
            "warehouseId", 1,
            "stocktakeType", "PARTIAL",
            "stocktakeMethod", "BLIND",
            "remark", "E2E stocktake test",
            "locationIds", List.of(1)
        );

        mockMvc.perform(post("/api/stocktakes")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.orderNo").exists());
    }

    @Test
    @Order(21)
    void step21_verify_stocktake_items_snapshot_inventory() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/stocktakes")
                .header("Authorization", "Bearer " + token)
                .param("status", "CREATED"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        long orderId = json.at("/data/records/0/id").asLong();

        // Get stocktake detail - should have items for inventory at location 1
        MvcResult detailResult = mockMvc.perform(get("/api/stocktakes/" + orderId)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items").isArray())
            .andReturn();

        JsonNode detail = objectMapper.readTree(detailResult.getResponse().getContentAsString());
        JsonNode items = detail.at("/data/items");
        // Should have items (at least SKU1 with qty 70 after outbound shipped 30)
        Assertions.assertTrue(items.size() > 0, "Stocktake should have at least one item");
        // Find SKU1 item and verify system qty
        boolean foundSku1 = false;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).get("skuId").asLong() == 1) {
                Assertions.assertEquals(70.0, items.get(i).get("systemQty").asDouble());
                foundSku1 = true;
            }
        }
        Assertions.assertTrue(foundSku1, "Should find SKU1 in stocktake items");
    }

    @Test
    @Order(22)
    void step22_count_stocktake_items() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/stocktakes")
                .header("Authorization", "Bearer " + token)
                .param("status", "CREATED"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        long orderId = json.at("/data/records/0/id").asLong();

        // Get ALL item IDs - there may be multiple (SKU1 + SKU2 at location 1)
        MvcResult detailResult = mockMvc.perform(get("/api/stocktakes/" + orderId)
                .header("Authorization", "Bearer " + token))
            .andReturn();

        JsonNode detail = objectMapper.readTree(detailResult.getResponse().getContentAsString());
        JsonNode items = detail.at("/data/items");

        // Count all items - for SKU1 report 65 (was 70, diff=-5), for others report system qty (no diff)
        var countItems = new java.util.ArrayList<Map<String, Object>>();
        for (int i = 0; i < items.size(); i++) {
            long itemId = items.get(i).get("id").asLong();
            double sysQty = items.get(i).get("systemQty").asDouble();
            long skuId = items.get(i).get("skuId").asLong();
            // SKU1 has diff, others report exact system qty
            double actualQty = (skuId == 1) ? sysQty - 5 : sysQty;
            countItems.add(Map.of("itemId", itemId, "actualQty", actualQty));
        }

        Map<String, Object> countRequest = Map.of("items", countItems);

        mockMvc.perform(post("/api/stocktakes/" + orderId + "/count")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(countRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(23)
    void step23_verify_stocktake_pending_review() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/stocktakes")
                .header("Authorization", "Bearer " + token)
                .param("status", "PENDING_REVIEW"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        Assertions.assertTrue(json.at("/data/total").asInt() > 0);
    }

    @Test
    @Order(24)
    void step24_review_stocktake_order() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/stocktakes")
                .header("Authorization", "Bearer " + token)
                .param("status", "PENDING_REVIEW"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        long orderId = json.at("/data/records/0/id").asLong();

        mockMvc.perform(post("/api/stocktakes/" + orderId + "/review")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(25)
    void step25_adjust_inventory_from_stocktake() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/stocktakes")
                .header("Authorization", "Bearer " + token)
                .param("status", "REVIEWED"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        long orderId = json.at("/data/records/0/id").asLong();

        mockMvc.perform(post("/api/stocktakes/" + orderId + "/adjust")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @Order(26)
    void step26_verify_inventory_adjusted_after_stocktake() throws Exception {
        // After stocktake adjustment: SKU1 should be 65 (was 70, diff = -5)
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.records[0].qtyOnHand").value(65))
            .andExpect(jsonPath("$.data.records[0].qtyAvailable").value(65));
    }

    @Test
    @Order(27)
    void step27_verify_stocktake_order_completed() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/stocktakes")
                .header("Authorization", "Bearer " + token)
                .param("status", "COMPLETED"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        Assertions.assertTrue(json.at("/data/total").asInt() > 0);
    }

    // ==================== Flow 4: Cancel scenarios ====================

    @Test
    @Order(30)
    void step30_cancel_outbound_after_allocation_releases_stock() throws Exception {
        // Get current inventory state for SKU1 before this test
        MvcResult beforeResult = mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "1"))
            .andReturn();
        JsonNode beforeJson = objectMapper.readTree(beforeResult.getResponse().getContentAsString());
        double availableBefore = beforeJson.at("/data/records/0/qtyAvailable").asDouble();
        double onHandBefore = beforeJson.at("/data/records/0/qtyOnHand").asDouble();

        // Create another outbound order
        Map<String, Object> request = Map.of(
            "bizType", "SALES",
            "warehouseId", 1,
            "ownerId", 1,
            "customerId", 1,
            "remark", "E2E cancel test",
            "items", List.of(
                Map.of("skuId", 1, "requiredQty", 20)
            )
        );

        mockMvc.perform(post("/api/outbound-orders")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

        // Get the NEW order (filter by status)
        MvcResult listResult = mockMvc.perform(get("/api/outbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("status", "NEW"))
            .andReturn();

        JsonNode json = objectMapper.readTree(listResult.getResponse().getContentAsString());
        long orderId = json.at("/data/records/0/id").asLong();

        // Allocate
        mockMvc.perform(post("/api/outbound-orders/" + orderId + "/allocate")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());

        // Verify locked: available reduced by 20, locked increased by 20
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "1"))
            .andExpect(jsonPath("$.data.records[0].qtyAvailable").value(availableBefore - 20))
            .andExpect(jsonPath("$.data.records[0].qtyLocked").value(20));

        // Cancel the allocated order
        mockMvc.perform(post("/api/outbound-orders/" + orderId + "/cancel")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        // Verify stock released back to original state
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "1"))
            .andExpect(jsonPath("$.data.records[0].qtyOnHand").value(onHandBefore))
            .andExpect(jsonPath("$.data.records[0].qtyAvailable").value(availableBefore))
            .andExpect(jsonPath("$.data.records[0].qtyLocked").value(0));
    }

    @Test
    @Order(31)
    void step31_cancel_inbound_order_in_new_status() throws Exception {
        // Create a new inbound order
        Map<String, Object> request = Map.of(
            "bizType", "PURCHASE",
            "warehouseId", 1,
            "ownerId", 1,
            "supplierId", 1,
            "remark", "To be cancelled",
            "items", List.of(
                Map.of("skuId", 1, "expectedQty", 200, "batchNo", "BATCH_CANCEL")
            )
        );

        mockMvc.perform(post("/api/inbound-orders")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

        // Get the NEW inbound order
        MvcResult listResult = mockMvc.perform(get("/api/inbound-orders")
                .header("Authorization", "Bearer " + token)
                .param("status", "NEW"))
            .andReturn();

        JsonNode json = objectMapper.readTree(listResult.getResponse().getContentAsString());
        long orderId = json.at("/data/records/0/id").asLong();

        // Cancel
        mockMvc.perform(post("/api/inbound-orders/" + orderId + "/cancel")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        // Verify order is cancelled
        MvcResult detailResult = mockMvc.perform(get("/api/inbound-orders/" + orderId)
                .header("Authorization", "Bearer " + token))
            .andReturn();

        JsonNode detail = objectMapper.readTree(detailResult.getResponse().getContentAsString());
        Assertions.assertEquals("CANCELLED", detail.at("/data/order/status").asText());
    }

    // ==================== Flow 5: Inventory freeze/unfreeze ====================

    @Test
    @Order(40)
    void step40_freeze_and_unfreeze_inventory() throws Exception {
        // Get current inventory for SKU1
        MvcResult invResult = mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "1"))
            .andReturn();

        JsonNode invJson = objectMapper.readTree(invResult.getResponse().getContentAsString());
        long inventoryId = invJson.at("/data/records/0/id").asLong();
        double availableBefore = invJson.at("/data/records/0/qtyAvailable").asDouble();
        double lockedBefore = invJson.at("/data/records/0/qtyLocked").asDouble();

        // Freeze 10 units
        Map<String, Object> freezeRequest = Map.of(
            "inventoryId", inventoryId,
            "qty", 10,
            "remark", "E2E freeze test"
        );

        mockMvc.perform(post("/api/inventory/freeze")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(freezeRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        // Verify frozen: available reduced by 10, locked increased by 10
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "1"))
            .andExpect(jsonPath("$.data.records[0].qtyAvailable").value(availableBefore - 10))
            .andExpect(jsonPath("$.data.records[0].qtyLocked").value(lockedBefore + 10));

        // Unfreeze
        Map<String, Object> unfreezeRequest = Map.of(
            "inventoryId", inventoryId,
            "qty", 10,
            "remark", "E2E unfreeze test"
        );

        mockMvc.perform(post("/api/inventory/unfreeze")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(unfreezeRequest)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        // Verify unfrozen: back to original state
        mockMvc.perform(get("/api/inventory")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("skuId", "1"))
            .andExpect(jsonPath("$.data.records[0].qtyAvailable").value(availableBefore))
            .andExpect(jsonPath("$.data.records[0].qtyLocked").value(lockedBefore));
    }
}
