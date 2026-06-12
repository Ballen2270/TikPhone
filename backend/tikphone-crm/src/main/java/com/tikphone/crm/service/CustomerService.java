package com.tikphone.crm.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tikphone.common.exception.BizException;
import com.tikphone.common.result.ErrorCode;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.common.utils.SecurityUtil;
import com.tikphone.crm.entity.Customer;
import com.tikphone.crm.entity.CustomerAssignmentLog;
import com.tikphone.crm.entity.CustomerNeed;
import com.tikphone.crm.mapper.CustomerAssignmentLogMapper;
import com.tikphone.crm.mapper.CustomerMapper;
import com.tikphone.crm.mapper.CustomerNeedMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/**
 * Customer management service - CRUD, status transitions, pool, assignment
 */
@Service
@RequiredArgsConstructor
public class CustomerService extends ServiceImpl<CustomerMapper, Customer> {

    private final CustomerNeedMapper needMapper;
    private final CustomerAssignmentLogMapper assignmentLogMapper;
    private final RedisUtil redisUtil;

    /**
     * Paginated customer list with filters
     */
    public R<PageResult<Customer>> listCustomers(int page, int size, String keyword,
                                                  Integer status, String level, Long assignedUserId,
                                                  String sourcePlatform, Long orgId, Boolean inPool) {
        LambdaQueryWrapper<Customer> wrapper = new LambdaQueryWrapper<Customer>()
                .eq(Customer::getIsDeleted, 0)
                .eq(status != null, Customer::getCustomerStatus, status)
                .eq(StrUtil.isNotBlank(level), Customer::getCustomerLevel, level)
                .eq(assignedUserId != null, Customer::getAssignedUserId, assignedUserId)
                .eq(StrUtil.isNotBlank(sourcePlatform), Customer::getSourcePlatform, sourcePlatform)
                .eq(orgId != null, Customer::getOrgId, orgId)
                .eq(inPool != null && inPool, Customer::getIsInPool, 1)
                .and(keyword != null, w -> w
                        .like(Customer::getCustomerName, keyword)
                        .or().like(Customer::getPhone, keyword)
                        .or().like(Customer::getCustomerNo, keyword))
                .orderByDesc(Customer::getUpdateTime);

        Page<Customer> result = this.page(new Page<>(page, size), wrapper);

        // Load customer needs for each record
        result.getRecords().forEach(c -> {
            CustomerNeed need = needMapper.selectOne(
                    new LambdaQueryWrapper<CustomerNeed>().eq(CustomerNeed::getCustomerId, c.getId()));
            c.setNeed(need);
        });

        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    /**
     * Get customer detail with needs (enforces org isolation for non-boss users)
     */
    public R<Customer> getDetail(Long id, Long currentOrgId) {
        Customer customer = this.getById(id);
        if (customer == null || customer.getIsDeleted() == 1) {
            throw new BizException(ErrorCode.CUSTOMER_NOT_FOUND);
        }
        // Org isolation: if currentOrgId is provided, verify the customer belongs to the same org
        if (currentOrgId != null && !currentOrgId.equals(customer.getOrgId())
                && !SecurityUtil.isBoss()) {
            throw new BizException(ErrorCode.CUSTOMER_NOT_FOUND);
        }
        CustomerNeed need = needMapper.selectOne(
                new LambdaQueryWrapper<CustomerNeed>().eq(CustomerNeed::getCustomerId, id));
        customer.setNeed(need);
        return R.ok(customer);
    }

    /**
     * Create customer
     */
    @Transactional
    public R<Customer> createCustomer(Customer customer) {
        // Check phone uniqueness
        long count = this.count(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getPhone, customer.getPhone())
                .eq(Customer::getIsDeleted, 0));
        if (count > 0) {
            throw new BizException(ErrorCode.CUSTOMER_PHONE_EXISTS);
        }

        // Generate customer number
        customer.setCustomerNo(generateCustomerNo());
        customer.setCustomerStatus(1); // NEW
        customer.setCustomerLevel("C");
        customer.setFirstContactTime(LocalDateTime.now());
        customer.setLastContactTime(LocalDateTime.now());
        customer.setReminderLevel(0);
        customer.setIsInPool(0);
        customer.setReclaimCount(0);

        this.save(customer);

        // Save customer needs if provided
        if (customer.getNeed() != null) {
            customer.getNeed().setCustomerId(customer.getId());
            needMapper.insert(customer.getNeed());
        }

        return R.ok(customer);
    }

    /**
     * Update customer
     */
    @Transactional
    public R<Customer> updateCustomer(Long id, Customer customer) {
        Customer existing = this.getById(id);
        if (existing == null) {
            throw new BizException(ErrorCode.CUSTOMER_NOT_FOUND);
        }
        customer.setId(id);
        this.updateById(customer);
        return R.ok(customer);
    }

    /**
     * Update customer status (sales funnel transition)
     */
    public R<Void> updateStatus(Long id, Integer newStatus) {
        Customer customer = this.getById(id);
        if (customer == null) {
            throw new BizException(ErrorCode.CUSTOMER_NOT_FOUND);
        }
        customer.setCustomerStatus(newStatus);
        customer.setLastContactTime(LocalDateTime.now());
        this.updateById(customer);
        return R.ok();
    }

    /**
     * Update customer level (S/A/B/C/D/X)
     */
    public R<Void> updateLevel(Long id, String level) {
        Customer customer = this.getById(id);
        if (customer == null) {
            throw new BizException(ErrorCode.CUSTOMER_NOT_FOUND);
        }
        customer.setCustomerLevel(level);
        this.updateById(customer);
        return R.ok();
    }

    /**
     * Assign customer to a sales user.
     * Uses set + updateById. Fields with @TableField(updateStrategy = ALWAYS)
     * will correctly persist null values (e.g. poolEnterTime = null).
     */
    @Transactional
    public R<Void> assignCustomer(Long id, Long toUserId, String reason) {
        Customer customer = this.getById(id);
        if (customer == null) {
            throw new BizException(ErrorCode.CUSTOMER_NOT_FOUND);
        }

        Long fromUserId = customer.getAssignedUserId();
        customer.setAssignedUserId(toUserId);
        customer.setAssignedTime(LocalDateTime.now());
        customer.setIsInPool(0);
        customer.setPoolEnterTime(null);
        this.updateById(customer);

        // Log assignment
        CustomerAssignmentLog log = new CustomerAssignmentLog();
        log.setCustomerId(id);
        log.setFromUserId(fromUserId);
        log.setToUserId(toUserId);
        log.setReason(reason != null ? reason : "ASSIGN");
        log.setAssignedAt(LocalDateTime.now());
        assignmentLogMapper.insert(log);

        return R.ok();
    }

    /**
     * Reclaim customer to public pool.
     * Uses set + updateById. Fields with @TableField(updateStrategy = ALWAYS)
     * will correctly persist null values (e.g. assignedUserId = null, assignedTime = null).
     */
    @Transactional
    public R<Void> reclaimToPool(Long id) {
        Customer customer = this.getById(id);
        if (customer == null) {
            throw new BizException(ErrorCode.CUSTOMER_NOT_FOUND);
        }

        Long previousUserId = customer.getAssignedUserId();
        customer.setAssignedUserId(null);
        customer.setAssignedTime(null);
        customer.setIsInPool(1);
        customer.setPoolEnterTime(LocalDateTime.now());
        customer.setReclaimCount(customer.getReclaimCount() + 1);
        this.updateById(customer);

        // Log reclaim
        CustomerAssignmentLog log = new CustomerAssignmentLog();
        log.setCustomerId(id);
        log.setFromUserId(previousUserId);
        log.setToUserId(null);
        log.setReason("RECLAIM");
        log.setAssignedAt(LocalDateTime.now());
        assignmentLogMapper.insert(log);

        return R.ok();
    }

    /**
     * Claim customer from pool (by sales user).
     * Uses set + updateById. Fields with @TableField(updateStrategy = ALWAYS)
     * will correctly persist null values (e.g. poolEnterTime = null).
     */
    @Transactional
    public R<Void> claimFromPool(Long id, Long userId) {
        Customer customer = this.getById(id);
        if (customer == null || customer.getIsInPool() != 1) {
            throw new BizException(ErrorCode.CUSTOMER_NOT_IN_POOL);
        }

        customer.setAssignedUserId(userId);
        customer.setAssignedTime(LocalDateTime.now());
        customer.setIsInPool(0);
        customer.setPoolEnterTime(null);
        customer.setReminderLevel(0);
        this.updateById(customer);

        CustomerAssignmentLog log = new CustomerAssignmentLog();
        log.setCustomerId(id);
        log.setFromUserId(null);
        log.setToUserId(userId);
        log.setReason("CLAIM");
        log.setAssignedAt(LocalDateTime.now());
        assignmentLogMapper.insert(log);

        return R.ok();
    }

    /**
     * Upsert customer needs
     */
    @Transactional
    public R<CustomerNeed> upsertNeed(Long customerId, CustomerNeed need) {
        Customer customer = this.getById(customerId);
        if (customer == null) {
            throw new BizException(ErrorCode.CUSTOMER_NOT_FOUND);
        }

        CustomerNeed existing = needMapper.selectOne(
                new LambdaQueryWrapper<CustomerNeed>().eq(CustomerNeed::getCustomerId, customerId));

        if (existing != null) {
            need.setId(existing.getId());
            need.setCustomerId(customerId);
            needMapper.updateById(need);
        } else {
            need.setCustomerId(customerId);
            needMapper.insert(need);
        }
        return R.ok(need);
    }

    /**
     * Generate unique customer number using Redis INCR for restart safety.
     * Format: CUS-YYYYMMDD-NNN
     */
    private String generateCustomerNo() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String key = RedisUtil.SEQ_PREFIX + "customer:" + datePart;
        Long seq = redisUtil.incrementWithTtl(key, 2, TimeUnit.DAYS);
        return String.format("CUS-%s-%03d", datePart, seq);
    }
}
