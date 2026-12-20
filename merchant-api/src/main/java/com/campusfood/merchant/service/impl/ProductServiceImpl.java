package com.campusfood.merchant.service.impl;

import com.campusfood.domain.DisplayOrder;
import com.campusfood.domain.ProductOptions;
import com.campusfood.merchant.common.utils.Inputs;
import com.campusfood.merchant.domain.MerchantProduct;
import com.campusfood.merchant.domain.MerchantStockEvent;
import com.campusfood.merchant.domain.dto.UploadedPhoto;
import com.campusfood.merchant.domain.vo.PhotoVo;
import com.campusfood.merchant.mapper.MerchantProductMapper;
import com.campusfood.merchant.mapper.MerchantStockEventMapper;
import com.campusfood.merchant.mapper.ProductMapper;
import com.campusfood.merchant.service.IFoodCategoryService;
import com.campusfood.merchant.service.IProductService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductServiceImpl implements IProductService {
    private final ProductMapper productMapper;
    private final MerchantProductMapper merchantProductMapper;
    private final MerchantStockEventMapper stockEventMapper;
    private final IFoodCategoryService categories;

    public ProductServiceImpl(ProductMapper productMapper, MerchantProductMapper merchantProductMapper,
            MerchantStockEventMapper stockEventMapper, IFoodCategoryService categories) {
        this.productMapper = productMapper;
        this.merchantProductMapper = merchantProductMapper;
        this.stockEventMapper = stockEventMapper;
        this.categories = categories;
    }

    @Override
    public List<Map<String, Object>> list(String merchant) {
        return withOptions(productMapper.listMerchantProducts(merchant));
    }

    private List<Map<String, Object>> withOptions(List<Map<String, Object>> rows) {
        return rows.stream().map(row -> {
            Map<String, Object> result = new LinkedHashMap<>(row);
            result.put("optionGroups", ProductOptions.read(row.get("optionGroups")));
            return result;
        }).toList();
    }

    @Override
    @Transactional
    public void reorder(String merchant, Map<String, Object> body) {
        List<String> previous = productIds(body.get("previousProductIds"));
        List<String> requested = productIds(body.get("productIds"));
        if (!new HashSet<>(previous).equals(new HashSet<>(requested))) {
            throw Inputs.invalid("调整前后的商品必须一致");
        }

        // 独占商户行，使同店的排序、新增和删除按事务串行提交。
        requireStore(merchant, true);
        List<String> current = lockProductOrder(merchant);
        if (current.equals(requested)) return;
        if (!current.equals(previous)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "商品列表或顺序已变化，请重新加载后再调整");
        }
        writeDisplayOrder(merchant, requested);
    }

    @Override
    @Transactional
    public void adminReorder(String merchant, Map<String, Object> body) {
        DisplayOrder order;
        try {
            order = DisplayOrder.from(body.get("previousIds"), body.get("ids"), 36);
        } catch (IllegalArgumentException exception) {
            throw Inputs.invalid(exception.getMessage());
        }
        requireStore(merchant, true);
        List<String> current;
        try {
            current = lockProductOrder(merchant);
        } catch (PessimisticLockingFailureException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "商品正在更新，请刷新后再调整");
        }
        List<String> requested = order.applyTo(current);
        if (requested == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "商品列表或顺序已变化，请刷新后再调整");
        }
        if (!current.equals(requested)) writeDisplayOrder(merchant, requested);
    }

    private List<String> productIds(Object value) {
        if (!(value instanceof List<?> ids) || ids.isEmpty()) {
            throw Inputs.invalid("请提交完整的商品顺序");
        }
        var unique = new HashSet<String>();
        var result = new ArrayList<String>(ids.size());
        for (Object valueId : ids) {
            if (!(valueId instanceof String id) || id.isBlank() || id.length() > 36 || !unique.add(id)) {
                throw Inputs.invalid("排序列表包含无效或重复的商品编号");
            }
            result.add(id);
        }
        return result;
    }

    private List<String> lockProductOrder(String merchant) {
        // 下单事务可能先锁商品再锁商户，此处立即退出以释放商户锁，避免互相等待。
        return productMapper.lockProductOrder(merchant);
    }

    private void writeDisplayOrder(String merchant, List<String> ids) {
        for (int index = 0; index < ids.size(); index++) {
            productMapper.updateDisplayOrder(merchant, ids.get(index), index);
        }
    }

    private int nextDisplayOrder(String merchant) {
        Integer last = productMapper.maxDisplayOrder(merchant);
        if (last == null) return 0;
        if (last < Integer.MAX_VALUE) return last + 1;
        // 兼容曾手动设置过最大整数排序值的店铺，保留原有相对顺序。
        List<String> ids = lockProductOrder(merchant);
        writeDisplayOrder(merchant, ids);
        return ids.size();
    }

    /** 管理商品目录包含已下架的商品。 */
    @Override
    public Map<String, Object> adminCatalog(String keyword, String merchantId, String availability,
            int requestedPage, int requestedPageSize) {
        int page = Math.max(1, requestedPage);
        int pageSize = Math.min(100, Math.max(1, requestedPageSize));
        String search = keyword == null ? "" : keyword.trim();
        if (search.length() > 80) search = search.substring(0, 80);
        String storeId = merchantId == null ? "" : merchantId.trim();
        String status = availability == null ? "" : availability.trim();
        String pattern = search.isEmpty() ? "" : "%" + search + "%";

        Long total = productMapper.countAdminCatalog(pattern, storeId, status);
        List<Map<String, Object>> rows = productMapper.listAdminCatalog(pattern, storeId, status,
                pageSize, (long) (page - 1) * pageSize);
        return Map.of("rows", withOptions(rows), "total", total == null ? 0 : total, "page", page, "pageSize", pageSize);
    }

    /** 管理员查看商品原图，只读取商户服务保存的商品图片。 */
    @Override
    public PhotoVo adminPhoto(String id) {
        return productMapper.findAdminPhoto(id).stream().findFirst()
                .map(row -> new PhotoVo((byte[]) row.get("image_data"), (String) row.get("media_type")))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "商品图片不存在"));
    }

    @Override
    public PhotoVo photo(String merchant, String id) {
        return productMapper.findMerchantPhoto(merchant, id).stream().findFirst()
                .map(row -> new PhotoVo((byte[]) row.get("image_data"), (String) row.get("media_type")))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "商品图片不存在"));
    }

    @Override
    public List<Map<String, Object>> history(String merchant, String id) {
        requireProduct(merchant, id, false);
        return productMapper.listStockEvents(merchant, id);
    }

    @Override
    @Transactional
    public Map<String, String> save(String merchant, String id, Map<String, Object> body) {
        requireStore(merchant, id == null && !body.containsKey("displayOrder"));
        return saveProduct(merchant, id, body);
    }

    @Override
    @Transactional
    public Map<String, String> adminSave(String id, Map<String, Object> body) {
        String merchant = id == null ? Inputs.text(body, "merchantId", "所属商户", 32, true) : owner(id);
        requireStore(merchant, id == null && !body.containsKey("displayOrder"));
        var fields = new LinkedHashMap<>(body);
        Object availability = id == null ? null : requireProduct(merchant, id, true).get("available");
        fields.put("available", Boolean.TRUE.equals(availability) || availability instanceof Number flag && flag.intValue() != 0);
        return saveProduct(merchant, id, fields);
    }

    private Map<String, String> saveProduct(String merchant, String id, Map<String, Object> body) {
        String name = Inputs.text(body, "name", "商品名称", 120, true);
        String category = Inputs.text(body, "category", "分类", 40, true);
        String description = Inputs.text(body, "description", "商品描述", 500, false);
        long price = Inputs.integer(body, "priceCents", "价格（分）", 1, 10_000_000);
        Long boxFee = body.containsKey("boxFeeCents")
                ? Inputs.integer(body, "boxFeeCents", "每份餐盒费（分）", 0, 10_000_000) : null;
        int stock = (int) Inputs.integer(body, "stock", "库存", 0, 1_000_000);
        Integer displayOrder = body.containsKey("displayOrder")
                ? (int) Inputs.integer(body, "displayOrder", "排序值", Integer.MIN_VALUE, Integer.MAX_VALUE) : null;
        boolean available = Inputs.flag(body, "available", "上下架状态");
        UploadedPhoto photo = UploadedPhoto.from(body, "商品图片");
        category = categories.requireForProduct(category);
        Object previousGroups = null;
        int previous = 0;
        if (id == null) {
            if (photo == null) throw Inputs.invalid("请上传一张商品图片");
            id = UUID.randomUUID().toString();
            int order = displayOrder == null ? nextDisplayOrder(merchant) : displayOrder;
            var product = new MerchantProduct();
            product.setId(id);
            product.setMerchantId(merchant);
            product.setName(name);
            product.setCategory(category);
            product.setDescription(description);
            product.setPriceCents(price);
            product.setBoxFeeCents(boxFee == null ? 0L : boxFee);
            product.setStock(stock);
            product.setAvailable(available);
            product.setDisplayOrder(order);
            merchantProductMapper.insert(product);
        } else {
            Map<String, Object> product = requireProduct(merchant, id, true);
            previousGroups = product.get("optionGroups");
            if ((body.containsKey("optionGroups") || body.containsKey("editVersion"))
                    && !String.valueOf(product.getOrDefault("editVersion", 0)).equals(String.valueOf(body.get("editVersion")))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "商品配置已变化，请刷新后再编辑");
            }
            previous = ((Number) product.get("stock")).intValue();
            int reserved = ((Number) product.get("reserved")).intValue();
            // 同一商品行也由结算预占操作锁定，手动改库存不能覆盖待支付预占。
            if (stock < reserved) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "库存不能低于待支付预占数量 " + reserved);
            }
            if (previous != Inputs.integer(body, "previousStock", "编辑前库存", 0, Integer.MAX_VALUE)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "库存已变化，请刷新商品后再编辑");
            }
            productMapper.updateProduct(name, category, description, price, boxFee, stock, available, displayOrder, merchant, id);
        }
        if (body.containsKey("optionGroups")) {
            try {
                productMapper.saveOptions(merchant, id, ProductOptions.save(body.get("optionGroups"), previousGroups));
            } catch (IllegalArgumentException error) {
                throw Inputs.invalid(error.getMessage());
            }
        }
        if (photo != null) {
            // 商品和图片在同一事务保存，编辑未提交新图时保留原图。
            productMapper.upsertProductPhoto(id, photo.data(), photo.mediaType());
        }
        if (stock != previous) {
            var event = new MerchantStockEvent();
            event.setMerchantId(merchant);
            event.setProductId(id);
            event.setPreviousStock(previous);
            event.setNewStock(stock);
            stockEventMapper.insert(event);
        }
        return Map.of("id", id);
    }

    @Override
    @Transactional
    public void availability(String merchant, String id, Map<String, Object> body) {
        requireStore(merchant);
        updateAvailability(merchant, id, body);
    }

    @Override
    @Transactional
    public void adminAvailability(String id, Map<String, Object> body) {
        String merchant = owner(id);
        requireStore(merchant);
        updateAvailability(merchant, id, body);
    }

    private void updateAvailability(String merchant, String id, Map<String, Object> body) {
        requireProduct(merchant, id, true);
        merchantProductMapper.updateAvailability(merchant, id, Inputs.flag(body, "available", "上下架状态"));
    }

    @Override
    @Transactional
    public void adminDelete(String id) {
        String merchant = owner(id);
        requireStore(merchant);
        requireProduct(merchant, id, true);
        // 保留商品编号、预占库存与历史记录，供已创建的订单和退款继续处理。
        productMapper.softDeleteProduct(id);
    }

    private String owner(String id) {
        return productMapper.findOwner(id).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "商品不存在"));
    }

    private void requireStore(String id) {
        requireStore(id, false);
    }

    private void requireStore(String id, boolean exclusive) {
        if (productMapper.findApprovedStore(id, exclusive).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "商户已删除或尚未通过审核");
        }
    }

    private Map<String, Object> requireProduct(String merchant, String id, boolean lock) {
        return productMapper.findProductForCheck(merchant, id, lock).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "商品不存在"));
    }
}
