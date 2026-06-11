package com.tikphone.integration.whatsapp.controller;

import com.tikphone.common.base.BaseController;
import com.tikphone.common.result.R;
import com.tikphone.integration.whatsapp.entity.WhatsAppRedirectLink;
import com.tikphone.integration.whatsapp.service.WhatsAppLinkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * WhatsApp redirect link management controller
 */
@Tag(name = "WhatsApp Link Management", description = "WhatsApp redirect link CRUD and weighted round-robin management")
@RestController
@RequestMapping("/api/v1/whatsapp/links")
@RequiredArgsConstructor
public class WhatsAppLinkController extends BaseController {

    private final WhatsAppLinkService whatsAppLinkService;

    @Operation(summary = "List all WhatsApp links for current org")
    @GetMapping
    @PreAuthorize("hasAuthority('integration:whatsapp:view')")
    public R<List<WhatsAppRedirectLink>> list() {
        Long orgId = getCurrentOrgId();
        List<WhatsAppRedirectLink> links = whatsAppLinkService.listLinks(orgId);
        return R.ok(links);
    }

    @Operation(summary = "Create a new WhatsApp redirect link")
    @PostMapping
    @PreAuthorize("hasAuthority('integration:whatsapp:add')")
    public R<WhatsAppRedirectLink> create(@RequestBody WhatsAppRedirectLink link) {
        if (link.getOrgId() == null) {
            link.setOrgId(getCurrentOrgId());
        }
        WhatsAppRedirectLink created = whatsAppLinkService.createLink(link);
        return R.ok(created);
    }

    @Operation(summary = "Update an existing WhatsApp redirect link")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('integration:whatsapp:edit')")
    public R<WhatsAppRedirectLink> update(@PathVariable Long id, @RequestBody WhatsAppRedirectLink link) {
        WhatsAppRedirectLink updated = whatsAppLinkService.updateLink(id, link);
        return R.ok(updated);
    }

    @Operation(summary = "Delete a WhatsApp redirect link (logical)")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('integration:whatsapp:delete')")
    public R<Void> delete(@PathVariable Long id) {
        whatsAppLinkService.deleteLink(id);
        return R.ok();
    }

    @Operation(summary = "Toggle WhatsApp link status (active/disabled)")
    @PutMapping("/{id}/toggle")
    @PreAuthorize("hasAuthority('integration:whatsapp:edit')")
    public R<WhatsAppRedirectLink> toggleStatus(@PathVariable Long id) {
        WhatsAppRedirectLink toggled = whatsAppLinkService.toggleStatus(id);
        return R.ok(toggled);
    }
}
