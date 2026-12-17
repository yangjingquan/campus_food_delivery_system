package com.campusfood.user.service;

import com.campusfood.domain.PricingRules;
import com.campusfood.domain.PricingRules.Mode;
import com.campusfood.user.dao.CatalogDao;
import com.campusfood.user.dao.OperationsConfigMapper;
import com.campusfood.user.dto.Photo;
import com.campusfood.user.entity.OperationsConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogService {
    private final OperationsConfigMapper operationsConfigMapper;
    private final CatalogDao catalogDao;
    private final OrderPricing orderPricing;
    private final WechatConfigurationService wechatConfiguration;
    @Value("${app.location-expiry-seconds:60}") private int locationExpirySeconds;
    @Value("${app.payment.mode:disabled}") private String paymentMode;
    @Value("${app.wechat.mock-login:false}") private boolean mockLogin;
    @Value("${app.unpaid-timeout-minutes:30}") private int unpaidTimeoutMinutes;

    public CatalogService(OperationsConfigMapper operationsConfigMapper, CatalogDao catalogDao,
            OrderPricing orderPricing, WechatConfigurationService wechatConfiguration) {
        this.operationsConfigMapper = operationsConfigMapper;
        this.catalogDao = catalogDao;
        this.orderPricing = orderPricing;
        this.wechatConfiguration = wechatConfiguration;
    }

    public Map<String, Object> config() {
        OperationsConfig config = operationsConfigMapper.findLatest();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deliveryFeeCents", config.getFeeCents().longValue());
        result.put("deliveryFeeRule", config.getFeeBps() != null
            ? new PricingRules.Rule(Mode.PERCENTAGE, config.getFeeBps())
            : PricingRules.fixed(config.getFeeCents().intValue()));
        result.put("regularBatchMinutes", config.getRegularBatch().intValue());
        result.put("peakBatchMinutes", config.getPeakBatch().intValue());
        result.put("serviceStart", config.getServiceStart());
        result.put("serviceEnd", config.getServiceEnd());
        result.put("peakStart", config.getPeakStart());
        result.put("peakEnd", config.getPeakEnd());
        result.put("peakPeriods", catalogDao.listPeakPeriods(config.getId()));
        result.put("acceptTimeoutMinutes", config.getAcceptTimeout().intValue());
        result.put("reminderIntervalMinutes", config.getReminderInterval().intValue());
        result.put("locationExpirySeconds", locationExpirySeconds);
        result.put("unpaidTimeoutMinutes", unpaidTimeoutMinutes);
        result.put("paymentMode", "wechat".equals(paymentMode) && wechatConfiguration.currentPaymentVersion() == null
            ? "disabled" : paymentMode);
        result.put("mockLogin", mockLogin);
        result.put("appId", wechatConfiguration.currentAppId());
        result.put("schoolName", "示例大学");
        return result;
    }

    public Photo photo(boolean product, String id) {
        String table = product ? "merchant_product_photo" : "merchant_store_photo";
        if (!photoTableExists(table)) throw photoMissing();
        Map<String, Object> row = product ? catalogDao.findProductPhoto(id) : catalogDao.findStorePhoto(id);
        Photo photo = row == null ? null : new Photo((byte[]) row.get("image_data"), (String) row.get("media_type"));
        if (photo == null || !List.of("image/png", "image/jpeg").contains(photo.mediaType())) throw photoMissing();
        return photo;
    }

    private boolean photoTableExists(String table) {
        return Boolean.TRUE.equals(catalogDao.tableExists(table));
    }

    private static ResponseStatusException photoMissing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "图片不存在");
    }

    public List<String> categories() {
        return catalogDao.listCategories();
    }

    public List<Map<String, Object>> catalog(String keyword, String category, String merchantId) {
        String term = keyword == null ? "" : keyword.trim();
        String categoryFilter = category == null || category.isBlank() || category.equals("全部") ? "" : category.trim();
        boolean hasStorePhoto = photoTableExists("merchant_store_photo");
        boolean hasProductPhoto = photoTableExists("merchant_product_photo");
        String like = "%" + term + "%";
        List<Map<String, Object>> rows = catalogDao.listCatalogRows(
                hasStorePhoto, hasProductPhoto, merchantId, term, like, categoryFilter);
        var pricing = orderPricing.current(rows.stream().map(row -> row.get("merchant_id").toString()).distinct().toList());
        Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String id = row.get("merchant_id").toString();
            Map<String, Object> merchant = grouped.computeIfAbsent(id, ignored -> {
                Map<String, Object> value = new LinkedHashMap<>();
                value.put("id", id);
                value.put("name", row.get("merchant_name"));
                value.put("address", row.get("merchant_address"));
                value.put("businessStatus", row.get("business_status"));
                value.put("open", "STORE_OPEN".equals(row.get("business_status")));
                var fee = pricing.get(id).rules().fee();
                value.put("deliveryFeeRule", fee);
                if (fee.mode() == Mode.FIXED) value.put("deliveryFeeCents", fee.value());
                value.put("minimumOrderCents", ((Number) row.get("minimum_order_cents")).longValue());
                if (hasPhoto(row.get("store_photo"))) value.put("photoPath", "/catalog/merchants/" + id + "/photo");
                value.put("products", new ArrayList<Map<String, Object>>());
                return value;
            });
            if (row.get("product_id") == null) continue;
            Map<String, Object> product = new LinkedHashMap<>();
            product.put("id", row.get("product_id"));
            if (hasPhoto(row.get("product_photo"))) {
                product.put("photoPath", "/catalog/products/" + row.get("product_id") + "/photo");
            }
            product.put("name", row.get("product_name"));
            product.put("description", row.get("description"));
            product.put("category", row.get("category"));
            product.put("priceCents", ((Number) row.get("price_cents")).longValue());
            product.put("stock", ((Number) row.get("stock")).intValue());
            product.put("reserved", ((Number) row.get("reserved")).intValue());
            product.put("availableStock", Math.max(0, ((Number) row.get("stock")).intValue() - ((Number) row.get("reserved")).intValue()));
            product.put("artwork", row.get("artwork"));
            product.put("color", row.get("color"));
            product.put("available", Boolean.TRUE.equals(row.get("available")));
            @SuppressWarnings("unchecked") List<Map<String, Object>> products = (List<Map<String, Object>>) merchant.get("products");
            products.add(product);
        }
        return new ArrayList<>(grouped.values());
    }

    private static boolean hasPhoto(Object value) {
        return Boolean.TRUE.equals(value) || value instanceof Number number && number.intValue() == 1;
    }
}
