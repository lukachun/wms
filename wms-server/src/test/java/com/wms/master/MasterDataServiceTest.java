package com.wms.master;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.master.mapper.*;
import com.wms.master.model.entity.*;
import com.wms.master.service.*;
import com.wms.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MasterDataServiceTest {

    // ======== SkuService tests ========

    @Nested
    @ExtendWith(MockitoExtension.class)
    class SkuServiceTests {
        @Mock private SkuMapper skuMapper;
        @InjectMocks private SkuService skuService;

        @Test
        void sku_list_with_filters() {
            when(skuMapper.selectPage(any(), any())).thenReturn(new Page<>());

            Page<Sku> result = skuService.list(new Page<>(1, 10), "SKU001", "Widget", "Electronics");

            assertNotNull(result);
            verify(skuMapper).selectPage(any(), any());
        }

        @Test
        void sku_list_with_null_filters() {
            when(skuMapper.selectPage(any(), any())).thenReturn(new Page<>());

            skuService.list(new Page<>(1, 10), null, null, null);

            verify(skuMapper).selectPage(any(), any());
        }

        @Test
        void sku_getById() {
            Sku sku = new Sku();
            sku.setId(1L);
            when(skuMapper.selectById(1L)).thenReturn(sku);

            Sku result = skuService.getById(1L);

            assertEquals(1L, result.getId());
        }

        @Test
        void sku_create_success() {
            Sku sku = new Sku();
            sku.setSkuCode("SKU001");
            when(skuMapper.selectCount(any())).thenReturn(0L);
            when(skuMapper.insert(any())).thenReturn(1);

            skuService.create(sku);

            verify(skuMapper).selectCount(any());
            verify(skuMapper).insert(sku);
        }

        @Test
        void sku_create_duplicate_code_throws_400() {
            Sku sku = new Sku();
            sku.setSkuCode("SKU001");
            when(skuMapper.selectCount(any())).thenReturn(1L);

            BusinessException ex = assertThrows(BusinessException.class, () -> skuService.create(sku));

            assertEquals(400, ex.getCode());
            assertTrue(ex.getMessage().contains("SKU001"));
            verify(skuMapper, never()).insert(any());
        }

        @Test
        void sku_update() {
            Sku sku = new Sku();
            sku.setId(1L);
            when(skuMapper.updateById(any())).thenReturn(1);

            skuService.update(sku);

            verify(skuMapper).updateById(sku);
        }

        @Test
        void sku_delete() {
            when(skuMapper.deleteById(1L)).thenReturn(1);

            skuService.delete(1L);

            verify(skuMapper).deleteById(1L);
        }
    }

    // ======== WarehouseService tests ========

    @Nested
    @ExtendWith(MockitoExtension.class)
    class WarehouseServiceTests {
        @Mock private WarehouseMapper warehouseMapper;
        @Mock private WarehouseZoneMapper warehouseZoneMapper;
        @Mock private WarehouseLocationMapper warehouseLocationMapper;
        @InjectMocks private WarehouseService warehouseService;

        @Test
        void warehouse_list_with_filters() {
            when(warehouseMapper.selectPage(any(), any())).thenReturn(new Page<>());

            warehouseService.list(new Page<>(1, 10), "WH01", "Main");

            verify(warehouseMapper).selectPage(any(), any());
        }

        @Test
        void warehouse_create_success() {
            Warehouse warehouse = new Warehouse();
            warehouse.setWarehouseCode("WH01");
            when(warehouseMapper.selectCount(any())).thenReturn(0L);
            when(warehouseMapper.insert(any())).thenReturn(1);

            warehouseService.create(warehouse);

            verify(warehouseMapper).selectCount(any());
            verify(warehouseMapper).insert(warehouse);
        }

        @Test
        void warehouse_create_duplicate_code_throws_400() {
            Warehouse warehouse = new Warehouse();
            warehouse.setWarehouseCode("WH01");
            when(warehouseMapper.selectCount(any())).thenReturn(1L);

            BusinessException ex = assertThrows(BusinessException.class, () -> warehouseService.create(warehouse));

            assertEquals(400, ex.getCode());
            assertTrue(ex.getMessage().contains("WH01"));
            verify(warehouseMapper, never()).insert(any());
        }

        @Test
        void warehouse_getById() {
            Warehouse warehouse = new Warehouse();
            warehouse.setId(1L);
            when(warehouseMapper.selectById(1L)).thenReturn(warehouse);

            assertEquals(warehouse, warehouseService.getById(1L));
        }

        @Test
        void warehouse_update() {
            Warehouse warehouse = new Warehouse();
            warehouse.setId(1L);
            when(warehouseMapper.updateById(any())).thenReturn(1);

            warehouseService.update(warehouse);

            verify(warehouseMapper).updateById(warehouse);
        }

        @Test
        void warehouse_delete_success() {
            when(warehouseZoneMapper.selectCount(any())).thenReturn(0L);
            when(warehouseLocationMapper.selectCount(any())).thenReturn(0L);
            when(warehouseMapper.deleteById(1L)).thenReturn(1);

            warehouseService.delete(1L);

            verify(warehouseMapper).deleteById(1L);
        }

        @Test
        void warehouse_delete_with_zones_throws_400() {
            when(warehouseZoneMapper.selectCount(any())).thenReturn(2L);

            BusinessException ex = assertThrows(BusinessException.class, () -> warehouseService.delete(1L));

            assertEquals(400, ex.getCode());
            assertTrue(ex.getMessage().contains("库区"));
            verify(warehouseMapper, never()).deleteById(anyLong());
        }

        @Test
        void warehouse_delete_with_locations_throws_400() {
            when(warehouseZoneMapper.selectCount(any())).thenReturn(0L);
            when(warehouseLocationMapper.selectCount(any())).thenReturn(3L);

            BusinessException ex = assertThrows(BusinessException.class, () -> warehouseService.delete(1L));

            assertEquals(400, ex.getCode());
            assertTrue(ex.getMessage().contains("库位"));
            verify(warehouseMapper, never()).deleteById(anyLong());
        }
    }

    // ======== OwnerService tests ========

    @Nested
    @ExtendWith(MockitoExtension.class)
    class OwnerServiceTests {
        @Mock private OwnerMapper ownerMapper;
        @InjectMocks private OwnerService ownerService;

        @Test
        void owner_list_and_crud() {
            when(ownerMapper.selectPage(any(), any())).thenReturn(new Page<>());
            Owner owner = new Owner();
            owner.setId(1L);
            owner.setOwnerCode("OWN01");
            when(ownerMapper.selectById(1L)).thenReturn(owner);
            when(ownerMapper.selectCount(any())).thenReturn(0L);
            when(ownerMapper.insert(any())).thenReturn(1);
            when(ownerMapper.updateById(any())).thenReturn(1);
            when(ownerMapper.deleteById(1L)).thenReturn(1);

            ownerService.list(new Page<>(1, 10), "OWN01", "Owner");
            assertEquals(owner, ownerService.getById(1L));
            ownerService.create(owner);
            ownerService.update(owner);
            ownerService.delete(1L);

            verify(ownerMapper).selectPage(any(), any());
            verify(ownerMapper).insert(owner);
            verify(ownerMapper).updateById(owner);
            verify(ownerMapper).deleteById(1L);
        }

        @Test
        void owner_create_duplicate_code_throws_400() {
            Owner owner = new Owner();
            owner.setOwnerCode("OWN01");
            when(ownerMapper.selectCount(any())).thenReturn(1L);

            BusinessException ex = assertThrows(BusinessException.class, () -> ownerService.create(owner));

            assertEquals(400, ex.getCode());
            assertTrue(ex.getMessage().contains("OWN01"));
            verify(ownerMapper, never()).insert(any());
        }
    }

    // ======== SupplierService tests ========

    @Nested
    @ExtendWith(MockitoExtension.class)
    class SupplierServiceTests {
        @Mock private SupplierMapper supplierMapper;
        @InjectMocks private SupplierService supplierService;

        @Test
        void supplier_list_and_crud() {
            when(supplierMapper.selectPage(any(), any())).thenReturn(new Page<>());
            Supplier supplier = new Supplier();
            supplier.setId(1L);
            supplier.setSupplierCode("SUP01");
            when(supplierMapper.selectById(1L)).thenReturn(supplier);
            when(supplierMapper.selectCount(any())).thenReturn(0L);
            when(supplierMapper.insert(any())).thenReturn(1);
            when(supplierMapper.updateById(any())).thenReturn(1);
            when(supplierMapper.deleteById(1L)).thenReturn(1);

            supplierService.list(new Page<>(1, 10), "SUP01", "Supplier");
            assertEquals(supplier, supplierService.getById(1L));
            supplierService.create(supplier);
            supplierService.update(supplier);
            supplierService.delete(1L);

            verify(supplierMapper).selectPage(any(), any());
            verify(supplierMapper).insert(supplier);
        }

        @Test
        void supplier_create_duplicate_code_throws_400() {
            Supplier supplier = new Supplier();
            supplier.setSupplierCode("SUP01");
            when(supplierMapper.selectCount(any())).thenReturn(1L);

            BusinessException ex = assertThrows(BusinessException.class, () -> supplierService.create(supplier));

            assertEquals(400, ex.getCode());
            assertTrue(ex.getMessage().contains("SUP01"));
            verify(supplierMapper, never()).insert(any());
        }
    }

    // ======== CustomerService tests ========

    @Nested
    @ExtendWith(MockitoExtension.class)
    class CustomerServiceTests {
        @Mock private CustomerMapper customerMapper;
        @InjectMocks private CustomerService customerService;

        @Test
        void customer_list_and_crud() {
            when(customerMapper.selectPage(any(), any())).thenReturn(new Page<>());
            Customer customer = new Customer();
            customer.setId(1L);
            customer.setCustomerCode("CUS01");
            when(customerMapper.selectById(1L)).thenReturn(customer);
            when(customerMapper.selectCount(any())).thenReturn(0L);
            when(customerMapper.insert(any())).thenReturn(1);
            when(customerMapper.updateById(any())).thenReturn(1);
            when(customerMapper.deleteById(1L)).thenReturn(1);

            customerService.list(new Page<>(1, 10), "CUS01", "Customer");
            assertEquals(customer, customerService.getById(1L));
            customerService.create(customer);
            customerService.update(customer);
            customerService.delete(1L);

            verify(customerMapper).selectPage(any(), any());
            verify(customerMapper).insert(customer);
        }

        @Test
        void customer_create_duplicate_code_throws_400() {
            Customer customer = new Customer();
            customer.setCustomerCode("CUS01");
            when(customerMapper.selectCount(any())).thenReturn(1L);

            BusinessException ex = assertThrows(BusinessException.class, () -> customerService.create(customer));

            assertEquals(400, ex.getCode());
            assertTrue(ex.getMessage().contains("CUS01"));
            verify(customerMapper, never()).insert(any());
        }
    }

    // ======== WarehouseZoneService tests ========

    @Nested
    @ExtendWith(MockitoExtension.class)
    class WarehouseZoneServiceTests {
        @Mock private WarehouseZoneMapper warehouseZoneMapper;
        @Mock private WarehouseLocationMapper warehouseLocationMapper;
        @InjectMocks private WarehouseZoneService warehouseZoneService;

        @Test
        void warehouseZone_list_and_crud() {
            when(warehouseZoneMapper.selectPage(any(), any())).thenReturn(new Page<>());
            WarehouseZone zone = new WarehouseZone();
            zone.setId(1L);
            zone.setWarehouseId(1L);
            zone.setZoneCode("Z01");
            when(warehouseZoneMapper.selectById(1L)).thenReturn(zone);
            when(warehouseZoneMapper.selectCount(any())).thenReturn(0L);
            when(warehouseZoneMapper.insert(any())).thenReturn(1);
            when(warehouseZoneMapper.updateById(any())).thenReturn(1);
            when(warehouseLocationMapper.selectCount(any())).thenReturn(0L);
            when(warehouseZoneMapper.deleteById(1L)).thenReturn(1);

            warehouseZoneService.list(new Page<>(1, 10), 1L, "Z01", "Zone A");
            assertEquals(zone, warehouseZoneService.getById(1L));
            warehouseZoneService.create(zone);
            warehouseZoneService.update(zone);
            warehouseZoneService.delete(1L);

            verify(warehouseZoneMapper).selectPage(any(), any());
            verify(warehouseZoneMapper).insert(zone);
        }

        @Test
        void warehouseZone_create_duplicate_code_in_same_warehouse_throws_400() {
            WarehouseZone zone = new WarehouseZone();
            zone.setWarehouseId(1L);
            zone.setZoneCode("Z01");
            when(warehouseZoneMapper.selectCount(any())).thenReturn(1L);

            BusinessException ex = assertThrows(BusinessException.class, () -> warehouseZoneService.create(zone));

            assertEquals(400, ex.getCode());
            assertTrue(ex.getMessage().contains("Z01"));
            verify(warehouseZoneMapper, never()).insert(any());
        }

        @Test
        void warehouseZone_delete_with_locations_throws_400() {
            when(warehouseLocationMapper.selectCount(any())).thenReturn(5L);

            BusinessException ex = assertThrows(BusinessException.class, () -> warehouseZoneService.delete(1L));

            assertEquals(400, ex.getCode());
            assertTrue(ex.getMessage().contains("库位"));
            verify(warehouseZoneMapper, never()).deleteById(anyLong());
        }
    }

    // ======== WarehouseLocationService tests ========

    @Nested
    @ExtendWith(MockitoExtension.class)
    class WarehouseLocationServiceTests {
        @Mock private WarehouseLocationMapper warehouseLocationMapper;
        @InjectMocks private WarehouseLocationService warehouseLocationService;

        @Test
        void warehouseLocation_list_and_crud() {
            when(warehouseLocationMapper.selectPage(any(), any())).thenReturn(new Page<>());
            WarehouseLocation location = new WarehouseLocation();
            location.setId(1L);
            location.setWarehouseId(1L);
            location.setLocationCode("A-01-01");
            when(warehouseLocationMapper.selectById(1L)).thenReturn(location);
            when(warehouseLocationMapper.selectCount(any())).thenReturn(0L);
            when(warehouseLocationMapper.insert(any())).thenReturn(1);
            when(warehouseLocationMapper.updateById(any())).thenReturn(1);
            when(warehouseLocationMapper.deleteById(1L)).thenReturn(1);

            warehouseLocationService.list(new Page<>(1, 10), 1L, 1L, "A-01-01");
            assertEquals(location, warehouseLocationService.getById(1L));
            warehouseLocationService.create(location);
            warehouseLocationService.update(location);
            warehouseLocationService.delete(1L);

            verify(warehouseLocationMapper).selectPage(any(), any());
            verify(warehouseLocationMapper).insert(location);
        }

        @Test
        void warehouseLocation_create_duplicate_code_in_same_warehouse_throws_400() {
            WarehouseLocation location = new WarehouseLocation();
            location.setWarehouseId(1L);
            location.setLocationCode("A-01-01");
            when(warehouseLocationMapper.selectCount(any())).thenReturn(1L);

            BusinessException ex = assertThrows(BusinessException.class, () -> warehouseLocationService.create(location));

            assertEquals(400, ex.getCode());
            assertTrue(ex.getMessage().contains("A-01-01"));
            verify(warehouseLocationMapper, never()).insert(any());
        }
    }
}
