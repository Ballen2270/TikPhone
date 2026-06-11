package com.tikphone.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tikphone.crm.entity.Customer;
import com.tikphone.crm.mapper.CustomerMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Follow-up reminder job - checks every 30 minutes and escalates reminders
 * 24h → level 1, 72h → level 2, 7d → level 3, 15d → level 4
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FollowUpReminderJob {

    private final CustomerMapper customerMapper;

    @Scheduled(fixedRate = 30 * 60 * 1000) // every 30 minutes
    @SchedulerLock(name = "followUpReminder", lockAtMostFor = "10m")
    public void checkFollowUpReminders() {
        log.info("FollowUpReminderJob started");

        LocalDateTime now = LocalDateTime.now();

        // Level 1: 24 hours overdue
        escalateReminders(now.minusHours(24), 0, 1, "24H");

        // Level 2: 72 hours overdue
        escalateReminders(now.minusHours(72), 1, 2, "72H");

        // Level 3: 7 days overdue
        escalateReminders(now.minusDays(7), 2, 3, "7D");

        // Level 4: 15 days overdue → long-term pool
        escalateReminders(now.minusDays(15), 3, 4, "15D");

        log.info("FollowUpReminderJob completed");
    }

    private void escalateReminders(LocalDateTime overdueThreshold, int currentLevel,
                                    int newLevel, String levelName) {
        List<Customer> customers = customerMapper.selectList(
                new LambdaQueryWrapper<Customer>()
                        .eq(Customer::getIsDeleted, 0)
                        .eq(Customer::getReminderLevel, currentLevel)
                        .lt(Customer::getNextFollowUpTime, overdueThreshold)
                        .isNotNull(Customer::getNextFollowUpTime)
                        .ne(Customer::getIsInPool, 1) // not already in pool
        );

        for (Customer c : customers) {
            c.setReminderLevel(newLevel);
            c.setLastReminderTime(LocalDateTime.now());
            customerMapper.updateById(c);
            log.info("Customer {} escalated to reminder level {} ({})",
                    c.getCustomerNo(), newLevel, levelName);
        }

        if (!customers.isEmpty()) {
            log.info("Escalated {} customers to level {} ({})",
                    customers.size(), newLevel, levelName);
        }
    }
}
