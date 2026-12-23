package com.campusfood.user.service.impl;

import com.campusfood.domain.PricingRules;
import com.campusfood.domain.PricingRules.Mode;
import com.campusfood.user.domain.OperationsConfig;
import com.campusfood.user.domain.vo.PhotoVo;
import com.campusfood.user.mapper.CatalogMapper;
import com.campusfood.user.mapper.OperationsConfigMapper;
import com.campusfood.user.service.ICatalogService;
import com.campusfood.user.service.IOrderPricingService;
import com.campusfood.user.service.IWechatConfigurationService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogServiceImpl implements ICatalogService {
    private final OperationsConfigMapper operationsConfigMapper;
    private final CatalogMapper catalogMapper;
    private final IOrderPricingService orderPricingService;
    private final IWechatConfigurationService wechatConfigurationService;
    @Value("${app.location-expiry-seconds:60}") private int locationExpirySeconds;
    @Value("${app.payment.mode:disabled}") private String paymentMode;
    @Value("${app.wechat.mock-login:false}") private boolean mockLogin;
    @Value("${app.unpaid-timeout-minutes:30}") private int unpaidTimeoutMinutes;

    public CatalogServiceImpl(OperationsConfigMapper operationsConfigMapper, CatalogMapper catalogMapper,
            IOrderPricingService orderPricingService, IWechatConfigurationService wechatConfigurationService) {
        this.operationsConfigMapper = operationsConfigMapper;
        this.catalogMapper = catalogMapper;
        this.orderPricingService = orderPricingService;
        this.wechatConfigurationService = wechatConfigurationService;
    }

    @Override
    public Map<String, Object> config() {
        OperationsConfig config = operationsConfigMapper.findLatest();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("deliveryFeeCents", config.getFeeCents().longValue());
        result.put("additionalMerchantFeeCents", config.getAdditionalMerchantFeeCents());
        result.put("deliveryFeeRule", config.getFeeBps() != null
            ? new PricingRules.Rule(Mode.PERCENTAGE, config.getFeeBps())
            : PricingRules.fixed(config.getFeeCents().intValue()));
        result.put("regularBatchMinutes", config.getRegularBatch().intValue());
        result.put("peakBatchMinutes", config.getPeakBatch().intValue());
        result.put("serviceStart", config.getServiceStart());
        result.put("serviceEnd", config.getServiceEnd());
        result.put("peakStart", config.getPeakStart());
        result.put("peakEnd", config.getPeakEnd());
        result.put("peakPeriods", catalogMapper.listPeakPeriods(config.getId()));
        result.put("acceptTimeoutMinutes", config.getAcceptTimeout().intValue());
        result.put("reminderIntervalMinutes", config.getReminderInterval().intValue());
        result.put("locationExpirySeconds", locationExpirySeconds);
        result.put("unpaidTimeoutMinutes", unpaidTimeoutMinutes);
        result.put("paymentMode", "wechat".equals(paymentMode) && wechatConfigurationService.currentPaymentVersion() == null
            ? "disabled" : paymentMode);
        result.put("mockLogin", mockLogin);
        result.put("appId", wechatConfigurationService.currentAppId());
        result.put("schoolName", "示例大学");
        result.put("serverTimeMillis", System.currentTimeMillis());
        return result;
    }

    @Override
    public PhotoVo photo(boolean product, String id) {
        String table = product ? "merchant_product_photo" : "merchant_store_photo";
        if (!photoTableExists(table)) throw photoMissing();
        Map<String, Object> row = product ? catalogMapper.findProductPhoto(id) : catalogMapper.findStorePhoto(id);
        PhotoVo photo = row == null ? null : new PhotoVo((byte[]) row.get("image_data"), (String) row.get("media_type"));
        if (photo == null || !List.of("image/png", "image/jpeg").contains(photo.mediaType())) throw photoMissing();
        return photo;
    }

    private boolean photoTableExists(String table) {
        return Boolean.TRUE.equals(catalogMapper.tableExists(table));
    }

    private static ResponseStatusException photoMissing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "图片不存在");
    }

    @Override
    public List<String> categories() {
        return catalogMapper.listCategories();
    }

    @Override
    public List<Map<String, Object>> catalog(String keyword, String category, String merchantId) {
        String term = keyword == null ? "" : keyword.trim();
        String categoryFilter = category == null || category.isBlank() || category.equals("全部") ? "" : category.trim();
        boolean hasStorePhoto = photoTableExists("merchant_store_photo");
        boolean hasProductPhoto = photoTableExists("merchant_product_photo");
        String like = "%" + term + "%";
        List<Map<String, Object>> rows = catalogMapper.listCatalogRows(
                hasStorePhoto, hasProductPhoto, merchantId, term, like, categoryFilter);
        var pricing = orderPricingService.current(rows.stream().map(row -> row.get("merchant_id").toString()).distinct().toList());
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
            product.put("boxFeeCents", row.get("box_fee_cents"));
            product.put("priceCents", ((Number) row.get("price_cents")).longValue());
            product.put("optionGroups", com.campusfood.domain.ProductOptions.read(row.get("option_groups")));
            product.put("soldCount", row.getOrDefault("sold_count", 0));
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
