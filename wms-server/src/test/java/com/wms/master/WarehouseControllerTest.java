package com.wms.master;

import com.fasterxml.jackson.databind.JsonNode;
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
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WarehouseControllerTest {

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
    void create_warehouse_then_verify_persisted() throws Exception {
        mockMvc.perform(post("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH-PERSIST-01",
                    "warehouseName", "Persist Test Warehouse",
                    "warehouseType", "NORMAL",
                    "address", "Shanghai",
                    "contact", "John",
                    "phone", "13800000001"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        MvcResult listResult = mockMvc.perform(get("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .param("warehouseCode", "WH-PERSIST-01"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode records = objectMapper.readTree(listResult.getResponse().getContentAsString())
            .at("/data/records");
        boolean found = false;
        for (int i = 0; i < records.size(); i++) {
            if ("WH-PERSIST-01".equals(records.get(i).get("warehouseCode").asText())) {
                assertEquals("Persist Test Warehouse", records.get(i).get("warehouseName").asText());
                assertEquals("NORMAL", records.get(i).get("warehouseType").asText());
                found = true;
                break;
            }
        }
        assertTrue(found, "Created warehouse should be found in list query");
    }

    @Test
    void create_warehouse_duplicate_code_returns_400() throws Exception {
        mockMvc.perform(post("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH-DUP-01",
                    "warehouseName", "First Warehouse"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(post("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH-DUP-01",
                    "warehouseName", "Duplicate Warehouse"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void list_warehouses_with_pagination() throws Exception {
        mockMvc.perform(post("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH-PAGE-01",
                    "warehouseName", "Page Test Warehouse"
                ))))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .param("page", "1")
                .param("size", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data.records").isArray());
    }

    @Test
    void update_warehouse_then_verify_updated() throws Exception {
        mockMvc.perform(post("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH-UPD-01",
                    "warehouseName", "Before Update"
                ))))
            .andExpect(status().isOk());

        MvcResult listResult = mockMvc.perform(get("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .param("warehouseCode", "WH-UPD-01"))
            .andReturn();

        JsonNode records = objectMapper.readTree(listResult.getResponse().getContentAsString())
            .at("/data/records");
        long id = records.get(0).get("id").asLong();

        mockMvc.perform(put("/api/warehouses/" + id)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseName", "After Update"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/warehouses/" + id)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.warehouseName").value("After Update"));
    }

    @Test
    void delete_warehouse_then_verify_gone() throws Exception {
        mockMvc.perform(post("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH-DEL-01",
                    "warehouseName", "To Delete"
                ))))
            .andExpect(status().isOk());

        MvcResult listResult = mockMvc.perform(get("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .param("warehouseCode", "WH-DEL-01"))
            .andReturn();

        JsonNode records = objectMapper.readTree(listResult.getResponse().getContentAsString())
            .at("/data/records");
        long id = records.get(0).get("id").asLong();

        mockMvc.perform(delete("/api/warehouses/" + id)
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));

        // Logical delete: getById still returns the record but list with filter shouldn't
        MvcResult afterDelete = mockMvc.perform(get("/api/warehouses")
                .header("Authorization", "Bearer " + token)
                .param("warehouseCode", "WH-DEL-01"))
            .andReturn();

        JsonNode afterRecords = objectMapper.readTree(afterDelete.getResponse().getContentAsString())
            .at("/data/records");
        boolean found = false;
        for (int i = 0; i < afterRecords.size(); i++) {
            if ("WH-DEL-01".equals(afterRecords.get(i).get("warehouseCode").asText())) {
                found = true;
                break;
            }
        }
        assertFalse(found, "Deleted warehouse should not appear in list query");
    }

    @Test
    void create_warehouse_without_auth_returns_403() throws Exception {
        mockMvc.perform(post("/api/warehouses")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "warehouseCode", "WH999",
                    "warehouseName", "No Auth"
                ))))
            .andExpect(status().isForbidden());
    }

    private static void assertEquals(String expected, String actual) {
        org.junit.jupiter.api.Assertions.assertEquals(expected, actual);
    }

    private static void assertTrue(boolean condition, String message) {
        org.junit.jupiter.api.Assertions.assertTrue(condition, message);
    }

    private static void assertFalse(boolean condition, String message) {
        org.junit.jupiter.api.Assertions.assertFalse(condition, message);
    }
}
