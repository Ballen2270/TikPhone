package com.tikphone.sales.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.R;
import com.tikphone.common.utils.SecurityUtil;
import com.tikphone.crm.entity.Customer;
import com.tikphone.crm.mapper.CustomerMapper;
import com.tikphone.sales.entity.SalesOrder;
import com.tikphone.sales.mapper.SalesOrderMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Boss Dashboard - KPIs, trends, rankings, funnel
 */
@Tag(name = "Dashboard", description = "Boss dashboard KPIs and analytics")
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController extends BaseController {

    private final CustomerMapper customerMapper;
    private final SalesOrderMapper orderMapper;

    @Operation(summary = "Today's KPI summary")
    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public R<Map<String, Object>> summary() {
        Long orgId = SecurityUtil.isBoss() ? null : getCurrentOrgId();
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        Map<String, Object> kpi = new LinkedHashMap<>();

        // Today's new customers
        long newCustomers = customerMapper.selectCount(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getIsDeleted, 0)
                .eq(orgId != null, Customer::getOrgId, orgId)
                .between(Customer::getCreateTime, startOfDay, endOfDay));
        kpi.put("newCustomers", newCustomers);

        // Today's contacted customers (status >= 2)
        long contacted = customerMapper.selectCount(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getIsDeleted, 0)
                .eq(orgId != null, Customer::getOrgId, orgId)
                .ge(Customer::getCustomerStatus, 2)
                .between(Customer::getLastContactTime, startOfDay, endOfDay));
        kpi.put("contactedCustomers", contacted);

        // Uncontacted (status = 1, assigned but not contacted today)
        long uncontacted = customerMapper.selectCount(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getIsDeleted, 0)
                .eq(orgId != null, Customer::getOrgId, orgId)
                .eq(Customer::getCustomerStatus, 1)
                .isNotNull(Customer::getAssignedUserId));
        kpi.put("uncontactedCustomers", uncontacted);

        // Today's follow-ups (customers with next_follow_up_time today)
        long followUps = customerMapper.selectCount(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getIsDeleted, 0)
                .eq(orgId != null, Customer::getOrgId, orgId)
                .between(Customer::getNextFollowUpTime, startOfDay, endOfDay));
        kpi.put("followUpCustomers", followUps);

        // Today's appointments
        long appointments = customerMapper.selectCount(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getIsDeleted, 0)
                .eq(orgId != null, Customer::getOrgId, orgId)
                .ge(Customer::getCustomerStatus, 6) // Appointment or later
                .between(Customer::getLastContactTime, startOfDay, endOfDay));
        kpi.put("appointmentCustomers", appointments);

        // Today's store visits (customers who actually arrived, status >= 7)
        long storeVisits = customerMapper.selectCount(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getIsDeleted, 0)
                .eq(orgId != null, Customer::getOrgId, orgId)
                .ge(Customer::getCustomerStatus, 7) // Arrived at store or later
                .between(Customer::getLastContactTime, startOfDay, endOfDay));
        kpi.put("storeVisits", storeVisits);

        // Today's closed orders
        long closedOrders = orderMapper.selectCount(new LambdaQueryWrapper<SalesOrder>()
                .eq(SalesOrder::getIsDeleted, 0)
                .eq(orgId != null, SalesOrder::getOrgId, orgId)
                .eq(SalesOrder::getStatus, 4) // Closed
                .between(SalesOrder::getCreateTime, startOfDay, endOfDay));
        kpi.put("closedOrders", closedOrders);

        // Today's sales amount
        List<SalesOrder> todayOrders = orderMapper.selectList(new LambdaQueryWrapper<SalesOrder>()
                .eq(SalesOrder::getIsDeleted, 0)
                .eq(orgId != null, SalesOrder::getOrgId, orgId)
                .eq(SalesOrder::getStatus, 4)
                .between(SalesOrder::getCreateTime, startOfDay, endOfDay));
        BigDecimal salesAmount = todayOrders.stream()
                .map(SalesOrder::getTotalAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        kpi.put("salesAmount", salesAmount);

        // Customer status distribution
        List<Customer> allCustomers = customerMapper.selectList(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getIsDeleted, 0)
                .eq(orgId != null, Customer::getOrgId, orgId));
        Map<Integer, Long> statusDist = allCustomers.stream()
                .collect(Collectors.groupingBy(Customer::getCustomerStatus, Collectors.counting()));
        kpi.put("statusDistribution", statusDist);

        // Customer level distribution
        Map<String, Long> levelDist = allCustomers.stream()
                .collect(Collectors.groupingBy(Customer::getCustomerLevel, Collectors.counting()));
        kpi.put("levelDistribution", levelDist);

        // Source platform distribution
        Map<String, Long> sourceDist = allCustomers.stream()
                .collect(Collectors.groupingBy(
                        c -> c.getSourcePlatform() != null ? c.getSourcePlatform() : "unknown",
                        Collectors.counting()));
        kpi.put("sourceDistribution", sourceDist);

        // Total customers
        kpi.put("totalCustomers", allCustomers.size());
        kpi.put("inPool", allCustomers.stream().filter(c -> c.getIsInPool() == 1).count());

        return R.ok(kpi);
    }

    @Operation(summary = "Sales trend data (last 7/30 days)")
    @GetMapping("/trends")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public R<List<Map<String, Object>>> trends(
            @RequestParam(defaultValue = "7") int days) {
        Long orgId = SecurityUtil.isBoss() ? null : getCurrentOrgId();
        List<Map<String, Object>> trends = new ArrayList<>();

        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime start = date.atStartOfDay();
            LocalDateTime end = start.plusDays(1);

            Map<String, Object> dayData = new LinkedHashMap<>();
            dayData.put("date", date.toString());

            long newCust = customerMapper.selectCount(new LambdaQueryWrapper<Customer>()
                    .eq(Customer::getIsDeleted, 0)
                    .eq(orgId != null, Customer::getOrgId, orgId)
                    .between(Customer::getCreateTime, start, end));
            dayData.put("newCustomers", newCust);

            BigDecimal daySales = orderMapper.selectList(new LambdaQueryWrapper<SalesOrder>()
                            .eq(SalesOrder::getIsDeleted, 0)
                            .eq(orgId != null, SalesOrder::getOrgId, orgId)
                            .eq(SalesOrder::getStatus, 4)
                            .between(SalesOrder::getCreateTime, start, end))
                    .stream()
                    .map(SalesOrder::getTotalAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            dayData.put("salesAmount", daySales);

            trends.add(dayData);
        }

        return R.ok(trends);
    }

    @Operation(summary = "Sales ranking")
    @GetMapping("/sales-ranking")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public R<List<Map<String, Object>>> salesRanking(
            @RequestParam(defaultValue = "10") int limit) {
        Long orgId = SecurityUtil.isBoss() ? null : getCurrentOrgId();
        LocalDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();

        List<SalesOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<SalesOrder>()
                .eq(SalesOrder::getIsDeleted, 0)
                .eq(orgId != null, SalesOrder::getOrgId, orgId)
                .eq(SalesOrder::getStatus, 4)
                .ge(SalesOrder::getCreateTime, startOfMonth));

        // Group by sales user
        Map<Long, BigDecimal> ranking = orders.stream()
                .collect(Collectors.groupingBy(SalesOrder::getSalesUserId,
                        Collectors.reducing(BigDecimal.ZERO,
                                o -> o.getTotalAmount() != null ? o.getTotalAmount() : BigDecimal.ZERO,
                                BigDecimal::add)));

        List<Map<String, Object>> result = ranking.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
                .limit(limit)
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("userId", e.getKey());
                    item.put("salesAmount", e.getValue());
                    item.put("orderCount", orders.stream()
                            .filter(o -> o.getSalesUserId().equals(e.getKey())).count());
                    return item;
                })
                .collect(Collectors.toList());

        return R.ok(result);
    }

    @Operation(summary = "Customer source statistics")
    @GetMapping("/source-stats")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public R<Map<String, Object>> sourceStats() {
        Long orgId = SecurityUtil.isBoss() ? null : getCurrentOrgId();
        List<Customer> all = customerMapper.selectList(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getIsDeleted, 0)
                .eq(orgId != null, Customer::getOrgId, orgId));

        Map<String, Long> byPlatform = all.stream()
                .collect(Collectors.groupingBy(
                        c -> c.getSourcePlatform() != null ? c.getSourcePlatform() : "unknown",
                        Collectors.counting()));

        Map<String, Long> byAccount = all.stream()
                .filter(c -> c.getSourceAccount() != null && !c.getSourceAccount().isEmpty())
                .collect(Collectors.groupingBy(Customer::getSourceAccount, Collectors.counting()));

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("byPlatform", byPlatform);
        stats.put("byAccount", byAccount.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .collect(Collectors.toList()));
        return R.ok(stats);
    }

    @Operation(summary = "Sales funnel conversion")
    @GetMapping("/funnel")
    @PreAuthorize("hasAuthority('dashboard:view')")
    public R<List<Map<String, Object>>> funnel() {
        Long orgId = SecurityUtil.isBoss() ? null : getCurrentOrgId();
        List<Customer> all = customerMapper.selectList(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getIsDeleted, 0)
                .eq(orgId != null, Customer::getOrgId, orgId));

        String[] stages = {"新客户", "已联系", "需求确认", "已报价", "分期审核", "预约到店", "已到店", "已成交"};
        int[] statusCodes = {1, 2, 3, 4, 5, 6, 7, 8};

        List<Map<String, Object>> funnel = new ArrayList<>();
        for (int i = 0; i < stages.length; i++) {
            final int status = statusCodes[i];
            long count = all.stream().filter(c -> c.getCustomerStatus() == status).count();
            Map<String, Object> stage = new LinkedHashMap<>();
            stage.put("name", stages[i]);
            stage.put("status", status);
            stage.put("count", count);
            funnel.add(stage);
        }
        return R.ok(funnel);
    }
}
