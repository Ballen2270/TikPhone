package com.tikphone.common.base;

import com.tikphone.common.utils.SecurityUtil;

/**
 * Base controller with common helpers
 */
public abstract class BaseController {

    protected Long getCurrentUserId() {
        return SecurityUtil.getCurrentUserId();
    }

    protected Long getCurrentOrgId() {
        return SecurityUtil.getCurrentOrgId();
    }

    protected String getCurrentUsername() {
        return SecurityUtil.getCurrentUsername();
    }
}
