package com.campusfood.user.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 骑手与商户微信商家转账渠道状态、扫描与重试的数据访问接口。 */
@Mapper
public interface TransferMapper {
    int updatePendingReasonForParty(@Param("reason") String reason, @Param("partyType") String partyType);

    List<Integer> hasAnyChannelRow(@Param("channelTable") String channelTable);

    int updateMissingIdentityReason(@Param("forMerchant") boolean forMerchant,
                                    @Param("channelTable") String channelTable,
                                    @Param("reason") String reason,
                                    @Param("partyType") String partyType,
                                    @Param("appId") String appId);

    int updateMerchantRealNameReason(@Param("reason") String reason, @Param("threshold") long threshold);

    List<Map<String, Object>> findCandidateTransferOrders(@Param("forMerchant") boolean forMerchant,
                                                          @Param("channelTable") String channelTable,
                                                          @Param("partyType") String partyType,
                                                          @Param("appId") String appId,
                                                          @Param("checkedBefore") long checkedBefore,
                                                          @Param("minimumCents") long minimumCents,
                                                          @Param("realNameThreshold") long realNameThreshold);

    int markChannelCheckedUnknown(@Param("channelTable") String channelTable,
                                  @Param("checkedAt") long checkedAt,
                                  @Param("withdrawalId") String withdrawalId);

    List<String> findPendingBelowMinimumRiderWithdrawals(@Param("minimumCents") long minimumCents);

    Boolean existsRetryableTerminalChannel(@Param("channelTable") String channelTable,
                                           @Param("originalId") String originalId,
                                           @Param("appId") String appId,
                                           @Param("merchantNo") String merchantNo,
                                           @Param("openId") String openId);

    int insertMerchantPreparingChannel(@Param("withdrawalId") String withdrawalId,
                                       @Param("configVersion") long configVersion,
                                       @Param("appId") String appId,
                                       @Param("merchantNo") String merchantNo,
                                       @Param("recipientOpenId") String recipientOpenId,
                                       @Param("checkedAt") long checkedAt);

    int claimMerchantSubmittingChannel(@Param("checkedAt") long checkedAt,
                                       @Param("requestPayload") String requestPayload,
                                       @Param("withdrawalId") String withdrawalId);

    int insertRiderSubmittingChannel(@Param("withdrawalId") String withdrawalId,
                                     @Param("configVersion") long configVersion,
                                     @Param("appId") String appId,
                                     @Param("merchantNo") String merchantNo,
                                     @Param("checkedAt") long checkedAt,
                                     @Param("recipientOpenId") String recipientOpenId,
                                     @Param("requestPayload") String requestPayload);

    int claimOriginalRetry(@Param("channelTable") String channelTable,
                           @Param("checkedAt") long checkedAt,
                           @Param("requestPayload") String requestPayload,
                           @Param("openId") Object openId,
                           @Param("withdrawalId") String withdrawalId);

    int markRetryConditionChanged(@Param("withdrawalId") String withdrawalId);

    int markSubmittingAsUnknown(@Param("channelTable") String channelTable,
                                @Param("withdrawalId") String withdrawalId);

    int updatePendingReason(@Param("reason") String reason,
                            @Param("reasonCode") String reasonCode,
                            @Param("withdrawalId") String withdrawalId);

    int markChannelNotFoundUnknown(@Param("channelTable") String channelTable,
                                   @Param("checkedAt") long checkedAt,
                                   @Param("withdrawalId") String withdrawalId);

    int markChannelBillMismatchUnknown(@Param("channelTable") String channelTable,
                                       @Param("checkedAt") long checkedAt,
                                       @Param("withdrawalId") String withdrawalId);

    int updateChannelStateAndPackage(@Param("channelTable") String channelTable,
                                     @Param("state") String state,
                                     @Param("checkedAt") long checkedAt,
                                     @Param("packet") String packet,
                                     @Param("withdrawalId") String withdrawalId);

    int updateProcessingReason(@Param("reason") String reason,
                               @Param("reasonCode") String reasonCode,
                               @Param("withdrawalId") String withdrawalId,
                               @Param("preserveSubmitError") boolean preserveSubmitError);
}
