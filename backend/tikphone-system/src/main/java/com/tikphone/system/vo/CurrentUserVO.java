package com.tikphone.system.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class CurrentUserVO {

    private Long id;
    private String username;
    private String realName;
    private String phone;
    private String email;
    private String avatar;
    private Long orgId;
    private String orgName;
    private List<String> roleCodes;
    private List<String> permissions;
}
