package com.wms.master.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wms.master.mapper.CustomerMapper;
import com.wms.master.model.entity.Customer;
import com.wms.shared.exception.BusinessException;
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
        Long count = customerMapper.selectCount(
            new LambdaQueryWrapper<Customer>()
                .eq(Customer::getCustomerCode, customer.getCustomerCode()));
        if (count > 0) {
            throw new BusinessException(400, "客户编码已存在: " + customer.getCustomerCode());
        }
        customerMapper.insert(customer);
    }

    public void update(Customer customer) {
        customerMapper.updateById(customer);
    }

    public void delete(Long id) {
        customerMapper.deleteById(id);
    }
}
