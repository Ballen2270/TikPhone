package com.tikphone.crm.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.crm.entity.Customer;
import com.tikphone.crm.entity.FollowUpRecord;
import com.tikphone.crm.mapper.CustomerMapper;
import com.tikphone.crm.mapper.FollowUpRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Follow-up record service
 */
@Service
@RequiredArgsConstructor
public class FollowUpService extends ServiceImpl<FollowUpRecordMapper, FollowUpRecord> {

    private final CustomerMapper customerMapper;

    /**
     * Paginated follow-up list with filters
     */
    public R<PageResult<FollowUpRecord>> listFollowUps(int page, int size, Long customerId,
                                                        Integer type, Long executorId,
                                                        String startDate, String endDate) {
        LambdaQueryWrapper<FollowUpRecord> wrapper = new LambdaQueryWrapper<FollowUpRecord>()
                .eq(FollowUpRecord::getIsDeleted, 0)
                .eq(customerId != null, FollowUpRecord::getCustomerId, customerId)
                .eq(type != null, FollowUpRecord::getFollowUpType, type)
                .eq(executorId != null, FollowUpRecord::getExecutorId, executorId)
                .orderByDesc(FollowUpRecord::getFollowUpTime);

        Page<FollowUpRecord> result = this.page(new Page<>(page, size), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    /**
     * Create follow-up record and update customer's last contact time
     */
    @Transactional
    public R<FollowUpRecord> createFollowUp(FollowUpRecord record) {
        record.setFollowUpTime(record.getFollowUpTime() != null ? record.getFollowUpTime() : LocalDateTime.now());
        this.save(record);

        // Update customer last contact time and next follow-up
        Customer customer = customerMapper.selectById(record.getCustomerId());
        if (customer != null) {
            customer.setLastContactTime(LocalDateTime.now());
            customer.setLastFollowUpId(record.getId());
            if (record.getNextFollowUpTime() != null) {
                customer.setNextFollowUpTime(record.getNextFollowUpTime());
                customer.setReminderLevel(0); // Reset reminder level
            }
            // Only auto-advance from NEW(1) to CONTACTED(2), never regress funnel
            if (customer.getCustomerStatus() != null && customer.getCustomerStatus() == 1) {
                customer.setCustomerStatus(2); // CONTACTED
            }
            customerMapper.updateById(customer);
        }

        return R.ok(record);
    }

    /**
     * Get today's follow-up reminders
     */
    public R<PageResult<FollowUpRecord>> getTodayReminders(int page, int size, Long executorId) {
        LocalDateTime startOfDay = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        LambdaQueryWrapper<FollowUpRecord> wrapper = new LambdaQueryWrapper<FollowUpRecord>()
                .eq(FollowUpRecord::getIsDeleted, 0)
                .eq(executorId != null, FollowUpRecord::getExecutorId, executorId)
                .between(FollowUpRecord::getNextFollowUpTime, startOfDay, endOfDay)
                .orderByAsc(FollowUpRecord::getNextFollowUpTime);

        Page<FollowUpRecord> result = this.page(new Page<>(page, size), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    /**
     * Get overdue follow-ups
     */
    public R<PageResult<Customer>> getOverdueFollowUps(int page, int size) {
        LambdaQueryWrapper<Customer> wrapper = new LambdaQueryWrapper<Customer>()
                .eq(Customer::getIsDeleted, 0)
                .lt(Customer::getNextFollowUpTime, LocalDateTime.now())
                .isNotNull(Customer::getNextFollowUpTime)
                .orderByAsc(Customer::getNextFollowUpTime);

        Page<Customer> result = customerMapper.selectPage(new Page<>(page, size), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }
}
