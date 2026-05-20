package com.wms.master;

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

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MasterDataControllerTest {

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

    // ======== SKU ========

    @Test
    void sku_create_then_verify_persisted() throws Exception {
        mockMvc.perform(post("/api/skus")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "skuCode", "SKU-P-001",
                    "skuName", "Persist Widget",
                    "category", "Electronics",
                    "unit", "PCS"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult result = mockMvc.perform(get("/api/skus")
                .header("Authorization", "Bearer " + token)
                .param("skuCode", "SKU-P-001"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode records = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records");
        assertContainsField(records, "skuCode", "SKU-P-001");
        JsonNode sku = findByField(records, "skuCode", "SKU-P-001");
        Assertions.assertEquals("Persist Widget", sku.get("skuName").asText());
        Assertions.assertEquals("Electronics", sku.get("category").asText());
        Assertions.assertEquals("PCS", sku.get("unit").asText());
    }

    @Test
    void sku_create_duplicate_code_returns_400() throws Exception {
        mockMvc.perform(post("/api/skus")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "skuCode", "SKU-DUP-001",
                    "skuName", "First SKU",
                    "unit", "PCS"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(post("/api/skus")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "skuCode", "SKU-DUP-001",
                    "skuName", "Duplicate SKU",
                    "unit", "PCS"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void sku_list_with_filters() throws Exception {
        mockMvc.perform(get("/api/skus")
                .header("Authorization", "Bearer " + token)
                .param("skuCode", "SKU001")
                .param("skuName", "Widget")
                .param("category", "Electronics"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void sku_endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/skus"))
            .andExpect(status().isForbidden());
    }

    // ======== Owner ========

    @Test
    void owner_create_then_verify_persisted() throws Exception {
        mockMvc.perform(post("/api/owners")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "ownerCode", "OWN-P-001",
                    "ownerName", "Persist Owner",
                    "contact", "John"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult result = mockMvc.perform(get("/api/owners")
                .header("Authorization", "Bearer " + token)
                .param("ownerCode", "OWN-P-001"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode records = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records");
        assertContainsField(records, "ownerCode", "OWN-P-001");
        JsonNode owner = findByField(records, "ownerCode", "OWN-P-001");
        Assertions.assertEquals("Persist Owner", owner.get("ownerName").asText());
    }

    @Test
    void owner_endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/owners"))
            .andExpect(status().isForbidden());
    }

    // ======== Supplier ========

    @Test
    void supplier_create_then_verify_persisted() throws Exception {
        mockMvc.perform(post("/api/suppliers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "supplierCode", "SUP-P-001",
                    "supplierName", "Persist Supplier",
                    "contact", "Jane"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult result = mockMvc.perform(get("/api/suppliers")
                .header("Authorization", "Bearer " + token)
                .param("supplierCode", "SUP-P-001"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode records = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records");
        assertContainsField(records, "supplierCode", "SUP-P-001");
        JsonNode supplier = findByField(records, "supplierCode", "SUP-P-001");
        Assertions.assertEquals("Persist Supplier", supplier.get("supplierName").asText());
    }

    @Test
    void supplier_endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/suppliers"))
            .andExpect(status().isForbidden());
    }

    // ======== Customer ========

    @Test
    void customer_create_then_verify_persisted() throws Exception {
        mockMvc.perform(post("/api/customers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "customerCode", "CUS-P-001",
                    "customerName", "Persist Customer",
                    "contact", "Bob"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult result = mockMvc.perform(get("/api/customers")
                .header("Authorization", "Bearer " + token)
                .param("customerCode", "CUS-P-001"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode records = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records");
        assertContainsField(records, "customerCode", "CUS-P-001");
        JsonNode customer = findByField(records, "customerCode", "CUS-P-001");
        Assertions.assertEquals("Persist Customer", customer.get("customerName").asText());
    }

    @Test
    void customer_endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/customers"))
            .andExpect(status().isForbidden());
    }

    // ======== Warehouse Zone ========

    @Test
    void zone_create_then_verify_persisted() throws Exception {
        mockMvc.perform(post("/api/warehouse-zones")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseId", 1,
                    "zoneCode", "Z-P-01",
                    "zoneName", "Persist Zone",
                    "zoneType", "STORAGE"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult result = mockMvc.perform(get("/api/warehouse-zones")
                .header("Authorization", "Bearer " + token)
                .param("zoneCode", "Z-P-01"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode records = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records");
        assertContainsField(records, "zoneCode", "Z-P-01");
        JsonNode zone = findByField(records, "zoneCode", "Z-P-01");
        Assertions.assertEquals("Persist Zone", zone.get("zoneName").asText());
    }

    @Test
    void zone_endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/warehouse-zones"))
            .andExpect(status().isForbidden());
    }

    // ======== Warehouse Location ========

    @Test
    void location_create_then_verify_persisted() throws Exception {
        mockMvc.perform(post("/api/warehouse-locations")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseId", 1,
                    "zoneId", 1,
                    "locationCode", "LOC-P-01",
                    "locationType", "BIN"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult result = mockMvc.perform(get("/api/warehouse-locations")
                .header("Authorization", "Bearer " + token)
                .param("locationCode", "LOC-P-01"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode records = objectMapper.readTree(result.getResponse().getContentAsString())
            .at("/data/records");
        assertContainsField(records, "locationCode", "LOC-P-01");
        JsonNode loc = findByField(records, "locationCode", "LOC-P-01");
        Assertions.assertEquals("BIN", loc.get("locationType").asText());
    }

    @Test
    void location_list_with_all_filters() throws Exception {
        mockMvc.perform(get("/api/warehouse-locations")
                .header("Authorization", "Bearer " + token)
                .param("warehouseId", "1")
                .param("zoneId", "1")
                .param("locationCode", "A-01"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    void location_endpoints_require_auth() throws Exception {
        mockMvc.perform(get("/api/warehouse-locations"))
            .andExpect(status().isForbidden());
    }

    // ======== Helpers ========

    private void assertContainsField(JsonNode records, String field, String value) {
        Assertions.assertNotNull(findByField(records, field, value),
            "Expected to find record with " + field + "=" + value + " but none found in " + records);
    }

    private JsonNode findByField(JsonNode records, String field, String value) {
        for (int i = 0; i < records.size(); i++) {
            JsonNode node = records.get(i);
            if (node.has(field) && value.equals(node.get(field).asText())) {
                return node;
            }
        }
        return null;
    }
}
