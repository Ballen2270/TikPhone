package com.tikphone.inventory.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.inventory.entity.PhoneStock;
import com.tikphone.inventory.mapper.PhoneStockMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class PhoneStockService extends ServiceImpl<PhoneStockMapper, PhoneStock> {

    public R<PageResult<PhoneStock>> listStock(int page, int size, String brand,
                                                 String model, Integer status, Long orgId) {
        LambdaQueryWrapper<PhoneStock> wrapper = new LambdaQueryWrapper<PhoneStock>()
                .eq(PhoneStock::getIsDeleted, 0)
                .eq(brand != null, PhoneStock::getBrand, brand)
                .like(model != null, PhoneStock::getModel, model)
                .eq(status != null, PhoneStock::getStatus, status)
                .eq(orgId != null, PhoneStock::getOrgId, orgId)
                .orderByDesc(PhoneStock::getCreateTime);
        Page<PhoneStock> result = this.page(new Page<>(page, size), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    public R<PhoneStock> getByImei(String imei) {
        PhoneStock stock = this.getOne(new LambdaQueryWrapper<PhoneStock>()
                .eq(PhoneStock::getImei, imei)
                .eq(PhoneStock::getIsDeleted, 0));
        if (stock == null) throw new BizException(3001, "Phone not found by IMEI");
        return R.ok(stock);
    }

    @Transactional
    public R<PhoneStock> addPhone(PhoneStock stock) {
        // Check IMEI uniqueness
        long count = this.count(new LambdaQueryWrapper<PhoneStock>()
                .eq(PhoneStock::getImei, stock.getImei()));
        if (count > 0) throw new BizException(3003, "IMEI already exists");
        stock.setStatus(1); // In stock
        this.save(stock);
        return R.ok(stock);
    }

    @Transactional
    public R<Void> updateStatus(Long id, Integer status) {
        PhoneStock stock = this.getById(id);
        if (stock == null) throw new BizException(3001, "Phone stock not found");
        stock.setStatus(status);
        this.updateById(stock);
        return R.ok();
    }

    public R<Map<String, Object>> getStats(Long orgId) {
        long total = this.count(new LambdaQueryWrapper<PhoneStock>()
                .eq(PhoneStock::getIsDeleted, 0)
                .eq(orgId != null, PhoneStock::getOrgId, orgId));
        long inStock = this.count(new LambdaQueryWrapper<PhoneStock>()
                .eq(PhoneStock::getIsDeleted, 0)
                .eq(orgId != null, PhoneStock::getOrgId, orgId)
                .eq(PhoneStock::getStatus, 1));
        long reserved = this.count(new LambdaQueryWrapper<PhoneStock>()
                .eq(PhoneStock::getIsDeleted, 0)
                .eq(orgId != null, PhoneStock::getOrgId, orgId)
                .eq(PhoneStock::getStatus, 2));
        long sold = this.count(new LambdaQueryWrapper<PhoneStock>()
                .eq(PhoneStock::getIsDeleted, 0)
                .eq(orgId != null, PhoneStock::getOrgId, orgId)
                .eq(PhoneStock::getStatus, 3));
        return R.ok(Map.of("total", total, "inStock", inStock, "reserved", reserved, "sold", sold));
    }
}
