package com.wms.modules.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.modules.master.mapper.CustomerMapper;
import com.wms.modules.master.model.entity.Customer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerMapper customerMapper;

    public Page<Customer> list(Page<Customer> page, String customerCode, String customerName) {
        LambdaQueryWrapper<Customer> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(customerCode), Customer::getCustomerCode, customerCode);
        wrapper.like(StringUtils.hasText(customerName), Customer::getCustomerName, customerName);
        wrapper.orderByDesc(Customer::getCreatedAt);
        return customerMapper.selectPage(page, wrapper);
    }

    public Customer getById(Long id) {
        return customerMapper.selectById(id);
    }

    public void create(Customer customer) {
        customerMapper.insert(customer);
    }

    public void update(Customer customer) {
        customerMapper.updateById(customer);
    }

    public void delete(Long id) {
        customerMapper.deleteById(id);
    }
}
