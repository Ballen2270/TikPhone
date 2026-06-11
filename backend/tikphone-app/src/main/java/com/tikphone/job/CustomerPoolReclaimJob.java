package com.tikphone.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tikphone.crm.entity.Customer;
import com.tikphone.crm.entity.CustomerAssignmentLog;
import com.tikphone.crm.mapper.CustomerAssignmentLogMapper;
import com.tikphone.crm.mapper.CustomerMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Customer pool reclaim job - auto-reclaim customers not contacted/followed up
 * 24h no contact → reclaim to pool
 * 48h no follow-up → reclaim to pool
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CustomerPoolReclaimJob {

    private final CustomerMapper customerMapper;
    private final CustomerAssignmentLogMapper assignmentLogMapper;

    @Scheduled(fixedRate = 60 * 60 * 1000) // every 1 hour
    @SchedulerLock(name = "customerPoolReclaim", lockAtMostFor = "10m")
    public void reclaimInactiveCustomers() {
        log.info("CustomerPoolReclaimJob started");
        LocalDateTime now = LocalDateTime.now();

        // 24 hours: assigned but last contact time > 24h ago
        reclaimCustomers(
                now.minusHours(24),
                "24H_NO_CONTACT",
                "Customer not contacted within 24 hours"
        );

        // 48 hours: last follow-up > 48h ago
        reclaimCustomers(
                now.minusHours(48),
                "48H_NO_FOLLOWUP",
                "Customer not followed up within 48 hours"
        );

        log.info("CustomerPoolReclaimJob completed");
    }

    @Transactional
    protected void reclaimCustomers(LocalDateTime threshold, String reason, String logMessage) {
        List<Customer> customers = customerMapper.selectList(
                new LambdaQueryWrapper<Customer>()
                        .eq(Customer::getIsDeleted, 0)
                        .eq(Customer::getIsInPool, 0)
                        .isNotNull(Customer::getAssignedUserId)
                        .lt(Customer::getLastContactTime, threshold)
        );

        for (Customer c : customers) {
            Long previousUserId = c.getAssignedUserId();
            c.setAssignedUserId(null);
            c.setAssignedTime(null);
            c.setIsInPool(1);
            c.setPoolEnterTime(LocalDateTime.now());
            c.setReclaimCount(c.getReclaimCount() + 1);
            customerMapper.updateById(c);

            // Log assignment change
            CustomerAssignmentLog logEntry = new CustomerAssignmentLog();
            logEntry.setCustomerId(c.getId());
            logEntry.setFromUserId(previousUserId);
            logEntry.setToUserId(null);
            logEntry.setReason(reason);
            logEntry.setAssignedAt(LocalDateTime.now());
            assignmentLogMapper.insert(logEntry);

            log.info("Customer {} reclaimed to pool: {}", c.getCustomerNo(), logMessage);
        }
    }
}
