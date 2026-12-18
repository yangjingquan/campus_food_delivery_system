package com.campusfood.admin.controller;

import com.campusfood.admin.domain.dto.AdministratorAccessRequest;
import com.campusfood.admin.domain.dto.EncryptedPasswordRequest;
import com.campusfood.admin.domain.dto.RoleAccessRequest;
import com.campusfood.admin.service.IAdministratorAccessService;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理员账号、角色与审计记录管理控制器。 */
@RestController
@RequestMapping("/api/admin/v1")
public class AdminAccessController {
    private final IAdministratorAccessService access;

    public AdminAccessController(IAdministratorAccessService access) {
        this.access = access;
    }

    @GetMapping("/administrators")
    public Map<String, Object> administrators(
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        return access.list(authorization);
    }

    @PostMapping("/administrators")
    public Map<String, Object> createAdministrator(@RequestBody EncryptedPasswordRequest body,
                                                   @RequestHeader(value = "Authorization", required = false) String authorization) {
        return access.createAdministrator(body, authorization);
    }

    @PutMapping("/administrators/{id}/access")
    public Map<String, Object> changeAdministrator(@PathVariable long id, @RequestBody AdministratorAccessRequest body,
                                                   @RequestHeader(value = "Authorization", required = false) String authorization) {
        return access.updateAdministrator(id, body, authorization);
    }

    @PutMapping("/administrators/{id}/password")
    public Map<String, Object> resetAdministratorPassword(@PathVariable long id, @RequestBody EncryptedPasswordRequest body,
                                                          @RequestHeader(value = "Authorization", required = false) String authorization) {
        return access.resetPassword(id, body, authorization);
    }

    @GetMapping("/administrators/audit")
    public ResponseEntity<?> administratorAudit(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(access.audit(authorization));
    }

    @PostMapping("/roles")
    public Map<String, Object> createRole(@RequestBody RoleAccessRequest body,
                                          @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return access.saveRole(null, body, authorization);
    }

    @PutMapping("/roles/{code}")
    public Map<String, Object> updateRole(@PathVariable String code, @RequestBody RoleAccessRequest body,
                                          @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return access.saveRole(code, body, authorization);
    }

    @DeleteMapping("/roles/{code}")
    public Map<String, Object> deleteRole(@PathVariable String code,
                                          @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return access.deleteRole(code, authorization);
    }
}
