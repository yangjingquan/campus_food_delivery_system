package com.campusfood.user.controller;

import com.campusfood.user.common.utils.ServletAuthUtils;
import com.campusfood.user.service.IAddressService;
import com.campusfood.user.service.IAuthService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 用户收餐地址管理控制器。 */
@RestController
@RequestMapping("/api/user/v1")
public class UserAddressController {
    private final IAuthService authService;
    private final IAddressService addressService;

    public UserAddressController(IAuthService authService, IAddressService addressService) {
        this.authService = authService;
        this.addressService = addressService;
    }

    @GetMapping("/addresses")
    public Map<String, Object> addresses(HttpServletRequest request) {
        return Map.of("rows", addressService.list(requireUserId(request)));
    }

    @PostMapping("/addresses")
    public Map<String, Object> createAddress(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return addressService.create(requireUserId(request), body);
    }

    @PutMapping("/addresses/{id}")
    public Map<String, Object> updateAddress(@PathVariable String id, @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        return addressService.update(requireUserId(request), id, body);
    }

    @DeleteMapping("/addresses/{id}")
    public Map<String, Object> deleteAddress(@PathVariable String id, HttpServletRequest request) {
        addressService.delete(requireUserId(request), id);
        return Map.of("ok", true);
    }

    private long requireUserId(HttpServletRequest request) {
        return authService.principal(ServletAuthUtils.bearerToken(request)).userId();
    }
}
