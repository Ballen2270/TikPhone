package com.tikphone.system.dto;

import lombok.Data;

import java.util.List;

@Data
public class UserUpdateDTO {

    private String realName;
    private String phone;
    private String email;
    private String avatar;
    private Long orgId;
    private Integer status;
    private List<Long> roleIds;
}
