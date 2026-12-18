package com.campusfood.user.service.impl;

import com.campusfood.user.mapper.DemoCatalogMapper;
import com.campusfood.user.service.IDemoCatalogSeederService;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Inserts clearly labelled catalogue data only in the local profile. */
@Service
@Profile("local")
public class DemoCatalogSeederServiceImpl implements IDemoCatalogSeederService {
    private final DemoCatalogMapper demoCatalogMapper;
    private volatile boolean complete;

    public DemoCatalogSeederServiceImpl(DemoCatalogMapper demoCatalogMapper) {
        this.demoCatalogMapper = demoCatalogMapper;
    }

    @Override
    @Scheduled(initialDelay = 1000, fixedDelay = 5000)
    public synchronized void seedWhenAdminSchemaIsReady() {
        if (complete) return;
        Integer ready = demoCatalogMapper.countMerchantTable();
        if (ready == null || ready != 1) return;
        demoCatalogMapper.insertDemoMerchant("M03", "巷口小碗饭", "演示商户", "000-000-0000", "校外示例街 1 号",
                "APPROVED", "STORE_OPEN", 0, "2026-11-07 00:00");
        demoCatalogMapper.insertDemoMerchant("M04", "禾风面馆", "演示商户", "000-000-0000", "校外示例街 2 号",
                "APPROVED", "STORE_OPEN", 0, "2026-11-07 00:00");
        product("P-M03-001", "M03", "香煎鸡腿饭", "外酥里嫩的香煎鸡腿，搭配米饭与时蔬。", "米饭", 2000, 60, "rice", "#eaeedb", 1);
        product("P-M03-002", "M03", "照烧鸡肉饭", "照烧鸡肉、热米饭与时蔬。", "米饭", 1800, 48, "rice", "#f6ecdc", 2);
        product("P-M04-001", "M04", "招牌牛肉拌面", "手作面条搭配牛肉与香葱酱汁。", "面食", 1600, 60, "noodle", "#f5eadb", 1);
        product("P-M04-002", "M04", "香菇鸡汤面", "清鲜鸡汤、香菇与手作面条。", "面食", 1500, 40, "noodle", "#e9eddf", 2);
        complete = true;
    }

    private void product(String id, String merchantId, String name, String description, String category,
                         long priceCents, int stock, String artwork, String color, int order) {
        demoCatalogMapper.insertDemoProduct(id, merchantId, name, description, category, priceCents, stock, artwork, color, order);
    }
}
