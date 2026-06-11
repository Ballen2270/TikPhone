package com.tikphone.system.controller;

import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.R;
import com.tikphone.system.entity.SysDict;
import com.tikphone.system.service.DictService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Data Dictionary", description = "Dictionary management")
@RestController
@RequestMapping("/api/v1/dicts")
@RequiredArgsConstructor
public class DictController extends BaseController {

    private final DictService dictService;

    @Operation(summary = "List dictionaries by type")
    @GetMapping
    @Cacheable(value = "dict", key = "#type")
    public R<List<SysDict>> listByType(@RequestParam String type) {
        return R.ok(dictService.listByType(type));
    }

    @Operation(summary = "Create dictionary entry")
    @PostMapping
    @PreAuthorize("hasAuthority('system:dict:view')")
    @CacheEvict(value = "dict", key = "#dict.dictType")
    public R<SysDict> create(@RequestBody SysDict dict) {
        dictService.save(dict);
        return R.ok(dict);
    }

    @Operation(summary = "Update dictionary entry")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:dict:view')")
    @CacheEvict(value = "dict", allEntries = true)
    public R<SysDict> update(@PathVariable Long id, @RequestBody SysDict dict) {
        dict.setId(id);
        dictService.updateById(dict);
        return R.ok(dict);
    }

    @Operation(summary = "Delete dictionary entry")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:dict:view')")
    @CacheEvict(value = "dict", allEntries = true)
    public R<Void> delete(@PathVariable Long id) {
        dictService.removeById(id);
        return R.ok();
    }
}
