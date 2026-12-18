package com.campusfood.merchant.controller;

import com.campusfood.merchant.common.utils.ServletAuthUtils;
import com.campusfood.merchant.service.IDomainClient;
import com.campusfood.merchant.service.IOrderService;
import com.campusfood.merchant.service.IPrintingService;
import com.campusfood.merchant.service.ISessionService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 商户订单履约、小票打印与售后控制器。 */
@RestController
@RequestMapping("/api/merchant/v1")
public class MerchantOrderController {
    private final ISessionService sessions;
    private final IOrderService orders;
    private final IPrintingService printing;
    private final IDomainClient domain;

    public MerchantOrderController(ISessionService sessions, IOrderService orders,
            IPrintingService printing, IDomainClient domain) {
        this.sessions = sessions;
        this.orders = orders;
        this.printing = printing;
        this.domain = domain;
    }

    @GetMapping("/orders")
    public Map<String, Object> orders(HttpServletRequest request, @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int page) {
        return orders.list(store(request), status, q, page);
    }

    @GetMapping("/orders/{id}")
    public Map<String, Object> order(HttpServletRequest request, @PathVariable String id) {
        return orders.detail(store(request), id);
    }

    @PostMapping("/orders/{id}/status")
    public Map<String, Object> orderAction(HttpServletRequest request, @PathVariable String id,
            @RequestBody Map<String, String> body) {
        String merchant = store(request);
        String action = body.getOrDefault("action", "");
        if ("accept".equals(action)) printing.prepareAcceptance(merchant, id);
        return domain.orderAction(merchant, id, action);
    }

    @PostMapping("/orders/{id}/ticket")
    public Map<String, Object> ticket(HttpServletRequest request, @PathVariable String id) {
        String merchant = store(request);
        var result = new LinkedHashMap<>(orders.ticket(merchant, id));
        result.put("printing", printing.latest(merchant, id));
        return result;
    }

    @PostMapping("/orders/{id}/print")
    public Map<String, Object> print(HttpServletRequest request, @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        return printing.reprint(store(request), id, body);
    }

    @GetMapping("/orders/{id}/location")
    public Map<String, Object> location(HttpServletRequest request, @PathVariable String id) {
        return domain.location(store(request), id);
    }

    @PostMapping("/orders/{id}/refund")
    public Map<String, Object> refund(HttpServletRequest request, @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        return domain.refund(store(request), id, body);
    }

    @GetMapping("/aftersales")
    public List<Map<String, Object>> aftersales(HttpServletRequest request, @RequestParam(defaultValue = "0") int page) {
        return orders.aftersales(store(request), page);
    }

    @GetMapping("/aftersales/{id}/photo")
    public ResponseEntity<byte[]> aftersalePhoto(HttpServletRequest request, @PathVariable String id) {
        var photo = orders.aftersalePhoto(store(request), id);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(photo.mediaType()))
                .body(photo.data());
    }

    private String store(HttpServletRequest request) {
        return sessions.require(ServletAuthUtils.bearerToken(request)).approvedStore();
    }
}
