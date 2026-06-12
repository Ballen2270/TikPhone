package com.tikphone.crm.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.PageResult;
import com.tikphone.common.result.R;
import com.tikphone.common.utils.RedisUtil;
import com.tikphone.crm.entity.Appointment;
import com.tikphone.crm.mapper.AppointmentMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@Tag(name = "Appointment Management", description = "Store visit appointments")
@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
public class AppointmentController extends BaseController {

    private final AppointmentMapper appointmentMapper;
    private final RedisUtil redisUtil;

    @Operation(summary = "List appointments")
    @GetMapping
    @PreAuthorize("hasAuthority('crm:appointment:view')")
    public R<PageResult<Appointment>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long orgId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String date) {
        LambdaQueryWrapper<Appointment> wrapper = new LambdaQueryWrapper<Appointment>()
                .eq(Appointment::getIsDeleted, 0)
                .eq(orgId != null, Appointment::getOrgId, orgId)
                .eq(status != null, Appointment::getStatus, status)
                .orderByDesc(Appointment::getAppointmentTime);
        Page<Appointment> result = appointmentMapper.selectPage(new Page<>(page, size), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "Create appointment")
    @PostMapping
    @PreAuthorize("hasAuthority('crm:appointment:view')")
    public R<Appointment> create(@RequestBody Appointment appointment) {
        appointment.setAppointmentNo(generateAppointmentNo());
        appointment.setStatus(1); // Pending
        if (appointment.getOrgId() == null) appointment.setOrgId(getCurrentOrgId());
        appointmentMapper.insert(appointment);
        return R.ok(appointment);
    }

    @Operation(summary = "Update appointment status")
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('crm:appointment:view')")
    public R<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        Appointment a = appointmentMapper.selectById(id);
        if (a != null) {
            a.setStatus(status);
            appointmentMapper.updateById(a);
        }
        return R.ok();
    }

    @Operation(summary = "Get today's appointments")
    @GetMapping("/today")
    @PreAuthorize("hasAuthority('crm:appointment:view')")
    public R<PageResult<Appointment>> today(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = start.plusDays(1);
        LambdaQueryWrapper<Appointment> wrapper = new LambdaQueryWrapper<Appointment>()
                .eq(Appointment::getIsDeleted, 0)
                .between(Appointment::getAppointmentTime, start, end)
                .orderByAsc(Appointment::getAppointmentTime);
        Page<Appointment> result = appointmentMapper.selectPage(new Page<>(page, size), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    private String generateAppointmentNo() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String key = RedisUtil.SEQ_PREFIX + "appointment:" + datePart;
        Long seq = redisUtil.incrementWithTtl(key, 2, TimeUnit.DAYS);
        return String.format("APT-%s-%03d", datePart, seq);
    }
}
