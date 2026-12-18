package com.campusfood.merchant.service.impl;

import com.campusfood.domain.BusinessStates.Audit;
import com.campusfood.domain.BusinessStates.Business;
import com.campusfood.merchant.common.utils.Inputs;
import com.campusfood.merchant.domain.dto.MerchantPrincipal;
import com.campusfood.merchant.domain.dto.UploadedPhoto;
import com.campusfood.merchant.domain.vo.PhotoVo;
import com.campusfood.merchant.mapper.FinanceAccountMapper;
import com.campusfood.merchant.mapper.MerchantMapper;
import com.campusfood.merchant.mapper.MerchantProfileRevisionMapper;
import com.campusfood.merchant.mapper.StoreMapper;
import com.campusfood.merchant.service.IStoreService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StoreServiceImpl implements IStoreService {
    private final StoreMapper storeMapper;
    private final MerchantMapper merchantMapper;
    private final MerchantProfileRevisionMapper revisionMapper;
    private final FinanceAccountMapper financeAccountMapper;

    public StoreServiceImpl(StoreMapper storeMapper, MerchantMapper merchantMapper,
            MerchantProfileRevisionMapper revisionMapper, FinanceAccountMapper financeAccountMapper) {
        this.storeMapper = storeMapper;
        this.merchantMapper = merchantMapper;
        this.revisionMapper = revisionMapper;
        this.financeAccountMapper = financeAccountMapper;
    }

    @Override
    public Map<String, Object> profile(MerchantPrincipal identity) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("store", null);
        result.put("revision", null);
        result.put("application", null);
        if (identity.merchantId() != null) {
            result.put("store", storeMapper.findStoreProfile(identity.merchantId()));
            storeMapper.findProfileRevision(identity.merchantId()).stream().findFirst()
                    .ifPresent(row -> result.put("revision", row));
        } else {
            storeMapper.findActiveEnrollment(identity.id()).stream().findFirst()
                    .ifPresent(row -> result.put("application", row));
        }
        return result;
    }

    @Override
    @Transactional
    public void submit(MerchantPrincipal identity, Map<String, Object> body) {
        String name = Inputs.text(body, "name", "店铺名称", 120, true);
        String contact = Inputs.text(body, "contact", "联系人", 80, true);
        String phone = Inputs.text(body, "phone", "联系电话", 20, true);
        String address = Inputs.text(body, "address", "店铺地址", 255, true);
        if (!phone.matches("[0-9+() -]{7,20}") || phone.replaceAll("[^0-9]", "").length() < 7) {
            throw Inputs.invalid("请填写有效的联系电话");
        }
        UploadedPhoto photo = UploadedPhoto.from(body, "店铺图片");
        Map<String, Object> identityRow = storeMapper.lockIdentityMerchantId(identity.id());
        String id = identityRow != null && identityRow.get("merchant_id") instanceof String value ? value : null;
        if (id == null) {
            List<String> statuses = storeMapper.lockEnrollmentStatuses(identity.id());
            if (!statuses.isEmpty() && Audit.PENDING_REVIEW.is(statuses.getFirst())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "入驻资料正在审核，请等待结果");
            }
            if (photo == null && (statuses.isEmpty() || !Audit.REJECTED.is(statuses.getFirst()))) {
                throw Inputs.invalid("请上传店铺图片");
            }
            if (photo != null) {
                storeMapper.upsertEnrollmentWithPhoto(identity.id(), name, contact, phone, address,
                        photo.data(), photo.mediaType());
            } else {
                storeMapper.updateEnrollmentWithoutPhoto(identity.id(), name, contact, phone, address);
            }
            return;
        }

        String status = storeMapper.lockMerchantAuditStatus(id).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "商户档案已删除"));
        if (Audit.REJECTED.is(status)) {
            merchantMapper.resubmitRejected(id, name, contact, phone, address);
            if (photo != null) storeMapper.upsertStorePhoto(id, photo.data(), photo.mediaType());
            financeAccountMapper.updateMerchantName(id, name);
            return;
        }
        if (!Audit.APPROVED.is(status)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "入驻资料正在审核，请等待结果");
        }

        // 待审资料独立保存，审核期间继续使用当前营业档案。
        String revision = storeMapper.findRevisionStatus(id).stream().findFirst().orElse("");
        if (Audit.PENDING_REVIEW.is(revision)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "资料变更正在审核，请等待结果");
        }
        revisionMapper.deleteById(id);
        storeMapper.insertProfileRevision(id, name, contact, phone, address,
                photo == null ? null : photo.data(), photo == null ? null : photo.mediaType());
    }

    @Override
    public PhotoVo storePhoto(MerchantPrincipal identity) {
        List<Map<String, Object>> rows = identity.merchantId() == null
                ? storeMapper.findEnrollmentPhoto(identity.id())
                : storeMapper.findStorePhoto(identity.merchantId());
        return rows.stream().findFirst()
                .map(row -> new PhotoVo((byte[]) row.get("image_data"), (String) row.get("media_type")))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "店铺图片不存在"));
    }

    @Override
    public void businessStatus(String id, Map<String, Object> body) {
        String status = Inputs.flag(body, "open", "营业状态")
                ? Business.STORE_OPEN.name() : Business.STORE_CLOSED.name();
        merchantMapper.updateBusinessStatus(id, status);
    }

    @Override
    public void minimumOrder(String id, Map<String, Object> body) {
        long cents = Inputs.integer(body, "minimumOrderCents", "起送价（分）", 0, 99_999_999_999L);
        merchantMapper.updateMinimumOrderCents(id, cents);
    }
}
