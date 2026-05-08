package com.wms.modules.master.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.common.result.R;
import com.wms.modules.master.model.entity.Customer;
import com.wms.modules.master.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    public R<Page<Customer>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String customerCode,
            @RequestParam(required = false) String customerName) {
        Page<Customer> pageParam = new Page<>(page, size);
        Page<Customer> result = customerService.list(pageParam, customerCode, customerName);
        return R.success(result);
    }

    @GetMapping("/{id}")
    public R<Customer> getById(@PathVariable Long id) {
        Customer customer = customerService.getById(id);
        return R.success(customer);
    }

    @PostMapping
    public R<Void> create(@RequestBody Customer customer) {
        customerService.create(customer);
        return R.success(null);
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Customer customer) {
        customer.setId(id);
        customerService.update(customer);
        return R.success(null);
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        customerService.delete(id);
        return R.success(null);
    }
}
