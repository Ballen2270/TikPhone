package com.tikphone.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tikphone.system.entity.SysDict;
import com.tikphone.system.mapper.SysDictMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DictService extends ServiceImpl<SysDictMapper, SysDict> {

    public List<SysDict> listByType(String type) {
        return this.list(new LambdaQueryWrapper<SysDict>()
                .eq(SysDict::getDictType, type)
                .eq(SysDict::getStatus, 1)
                .eq(SysDict::getIsDeleted, 0)
                .orderByAsc(SysDict::getSortOrder));
    }
}
