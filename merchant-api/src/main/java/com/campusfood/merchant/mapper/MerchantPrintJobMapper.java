package com.campusfood.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.merchant.domain.MerchantPrintJob;
import org.apache.ibatis.annotations.Mapper;

/** 打印任务单表数据访问接口。 */
@Mapper
public interface MerchantPrintJobMapper extends BaseMapper<MerchantPrintJob> {
    default int markStaleSendingUnknown(long now, long cutoff) {
        return update(null, Wrappers.<MerchantPrintJob>lambdaUpdate()
                .set(MerchantPrintJob::getStatus, "unknown")
                .set(MerchantPrintJob::getMessage, "提交结果待确认，请先核对设备出纸，再决定补打")
                .set(MerchantPrintJob::getUpdatedAt, now)
                .eq(MerchantPrintJob::getStatus, "sending")
                .lt(MerchantPrintJob::getUpdatedAt, cutoff));
    }

    default int claimWaitingJob(long now, String id) {
        return update(null, Wrappers.<MerchantPrintJob>lambdaUpdate()
                .set(MerchantPrintJob::getStatus, "sending")
                .set(MerchantPrintJob::getMessage, "正在提交商鹏云打印")
                .set(MerchantPrintJob::getUpdatedAt, now)
                .eq(MerchantPrintJob::getId, id)
                .eq(MerchantPrintJob::getStatus, "waiting"));
    }

    default int completeSendingJob(String status, String message, String providerId, long now, String id) {
        return update(null, Wrappers.<MerchantPrintJob>lambdaUpdate()
                .set(MerchantPrintJob::getStatus, status)
                .set(MerchantPrintJob::getMessage, message)
                .set(MerchantPrintJob::getProviderId, providerId)
                .set(MerchantPrintJob::getUpdatedAt, now)
                .eq(MerchantPrintJob::getId, id)
                .eq(MerchantPrintJob::getStatus, "sending"));
    }
}
