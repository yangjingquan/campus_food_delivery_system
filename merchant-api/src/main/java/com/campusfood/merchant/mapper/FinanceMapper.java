package com.campusfood.merchant.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 商户财务统计与记录查询接口。 */
@Mapper
public interface FinanceMapper {
    Map<String, Object> summarizeSales(@Param("merchantId") String merchantId, @Param("from") long from);

    List<Map<String, Object>> findMerchantAccount(@Param("merchantId") String merchantId);

    Long sumMerchantDebt(@Param("merchantId") String merchantId);

    List<Map<String, Object>> listSettlements(@Param("merchantId") String merchantId);

    List<Map<String, Object>> listDebts(@Param("merchantId") String merchantId);

    List<Map<String, Object>> listLedger(@Param("merchantId") String merchantId);

    List<Map<String, Object>> listWithdrawals(@Param("cutoff") long cutoff,
            @Param("identityId") long identityId, @Param("merchantId") String merchantId);

    List<Map<String, Object>> findWithdrawalConfirmation(@Param("withdrawalId") String withdrawalId,
            @Param("merchantId") String merchantId, @Param("identityId") long identityId,
            @Param("cutoff") long cutoff);
}
