package com.campusfood.admin.service.impl;

import com.campusfood.admin.mapper.BusinessMapper;
import com.campusfood.admin.mapper.FinanceAccountMapper;
import com.campusfood.admin.mapper.MiniProgramAccountMapper;
import com.campusfood.admin.service.IMiniProgramAccountService;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** 小程序商户与骑手身份绑定服务实现。 */
@Service
public class MiniProgramAccountServiceImpl implements IMiniProgramAccountService {
    private final MiniProgramAccountMapper accounts;
    private final BusinessMapper audit;
    private final FinanceAccountMapper financeAccounts;
    private final String appId;

    public MiniProgramAccountServiceImpl(MiniProgramAccountMapper accounts, BusinessMapper audit,
                                         FinanceAccountMapper financeAccounts,
                                         @Value("${app.wechat-app-id}") String appId) {
        this.accounts = accounts;
        this.audit = audit;
        this.financeAccounts = financeAccounts;
        this.appId = appId;
    }

    @Override
    public long merchantIdentity(String userNumber) {
        String openId = openId(userNumber);
        accounts.upsertMerchantIdentity(appId, openId);
        return accounts.lockMerchantIdentityId(appId, openId);
    }

    @Override
    public String riderIdentity(String userNumber) {
        String openId = openId(userNumber);
        accounts.upsertRiderIdentity(IMiniProgramAccountService.newRiderIdentity(), appId, openId);
        return accounts.lockRiderIdentityId(appId, openId);
    }

    private String openId(String userNumber) {
        String configured = accounts.findLatestUserAppId();
        if (configured != null && !configured.isBlank() && !appId.equals(configured)) {
            throw IMiniProgramAccountService.conflict("小程序 AppID 配置不一致，请核对部署配置后重试");
        }
        String openId = accounts.findUserOpenId(Long.parseLong(userNumber));
        if (openId == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "小程序用户不存在，请让对方先登录用户端");
        }
        return openId;
    }

    @Override
    public String merchantProfile(long identityId) {
        var rows = accounts.lockMerchantIdentityProfile(identityId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "商户微信身份不存在");
        return (String) rows.getFirst().get("merchant_id");
    }

    @Override
    public String riderProfile(String identityId) {
        var rows = accounts.lockRiderIdentityProfile(identityId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "骑手微信身份不存在");
        return (String) rows.getFirst().get("rider_id");
    }

    @Override
    public List<Map<String, Object>> merchantMembers(String merchantId) {
        return accounts.listMerchantMembers(appId, merchantId);
    }

    @Override
    public void bindMerchant(long identityId, String merchantId, String actor) {
        String current = merchantProfile(identityId);
        if (merchantId.equals(current)) return;
        if (current != null) throw IMiniProgramAccountService.conflict("该微信已关联商户 " + current + "，请先处理原关联");
        try {
            accounts.bindMerchantIdentity(merchantId, identityId);
        } catch (DuplicateKeyException exception) {
            throw IMiniProgramAccountService.conflict("该商户已关联其他微信账号，请先处理原关联");
        }
        audit.insertAudit(actor, "merchant.bind", merchantId, "", "ENABLED", "小程序商户身份 " + identityId);
    }

    @Override
    public void bindRider(String identityId, String riderId, String actor) {
        String current = riderProfile(identityId);
        if (riderId.equals(current)) return;
        if (current != null) throw IMiniProgramAccountService.conflict("该微信已关联骑手 " + current + "，请先处理原关联");
        try {
            accounts.bindRiderIdentity(riderId, identityId);
        } catch (DuplicateKeyException exception) {
            throw IMiniProgramAccountService.conflict("该骑手已关联其他微信账号，请先处理原关联");
        }
        audit.insertAudit(actor, "rider.bind", riderId, "", "ENABLED", "小程序骑手身份 " + identityId);
    }

    @Override
    public void requireSettledWithdrawals(String profileId) {
        Long frozen = financeAccounts.lockFrozenCents(profileId);
        if (frozen != null && frozen > 0) {
            throw IMiniProgramAccountService.conflict("档案仍有冻结的提现资金，请处理后再解除关联");
        }
    }
}
