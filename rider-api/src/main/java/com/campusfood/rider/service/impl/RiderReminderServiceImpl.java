package com.campusfood.rider.service.impl;

import com.campusfood.domain.BusinessStates.Availability;
import com.campusfood.domain.BusinessStates.Reminder;
import com.campusfood.rider.common.utils.DeliveryAvailability;
import com.campusfood.rider.mapper.OperationsConfigMapper;
import com.campusfood.rider.mapper.RiderReminderMapper;
import com.campusfood.rider.mapper.RiderReminderSubscriptionMapper;
import com.campusfood.rider.service.IRiderReminderService;
import com.campusfood.rider.service.IWechatService;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RiderReminderServiceImpl implements IRiderReminderService {
    private static final ZoneId CAMPUS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(CAMPUS_ZONE);
    private final RiderReminderMapper reminderMapper;
    private final RiderReminderSubscriptionMapper subscriptionMapper;
    private final OperationsConfigMapper operationsConfigMapper;
    private final IWechatService wechat;
    private final String templateId;
    private final String timeField;
    private final String messageField;

    public RiderReminderServiceImpl(RiderReminderMapper reminderMapper,
                                    RiderReminderSubscriptionMapper subscriptionMapper,
                                    OperationsConfigMapper operationsConfigMapper,
                                    IWechatService wechat,
                                    @Value("${app.reminder-template-id:}") String templateId,
                                    @Value("${app.reminder-time-field:}") String timeField,
                                    @Value("${app.reminder-message-field:}") String messageField) {
        this.reminderMapper = reminderMapper;
        this.subscriptionMapper = subscriptionMapper;
        this.operationsConfigMapper = operationsConfigMapper;
        this.wechat = wechat;
        this.templateId = templateId;
        this.timeField = timeField;
        this.messageField = messageField;
    }

    @Override
    public String templateId() {
        return timeField.matches("(time|date)\\d+") && messageField.matches("thing\\d+") ? templateId : "";
    }

    @Override
    public void subscribe(String rider) {
        String template = templateId();
        if (template.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "运营方尚未配置配送提醒模板");
        }
        // 一次性订阅最多保留一个待发送授权。最终授权额度由微信校验。
        reminderMapper.upsertSubscription(template, rider);
    }

    @Scheduled(fixedDelayString = "${app.reminder-scan-ms:60000}", initialDelay = 25000)
    void send() {
        String template = templateId();
        if (template.isBlank()) {
            return;
        }
        long now = System.currentTimeMillis();
        var waiting = reminderMapper.findWaitingSummary(now);
        long count = ((Number) waiting.get("count")).longValue();
        if (count == 0) {
            return;
        }
        long overdue = ((Number) waiting.get("overdue")).longValue();
        Integer minutes = operationsConfigMapper.findLatestReminderInterval();
        long cutoff = now - minutes * 60000L;
        String appId = wechat.appId();
        var recipients = reminderMapper.listEligibleRecipients(appId, template, cutoff);
        String summary = "待领餐" + count + "单" + (overdue > 0 ? "，超时" + overdue + "单" : "");
        var fields = new LinkedHashMap<String, Object>();
        fields.put(timeField, Map.of("value", DATE.format(Instant.ofEpochMilli(now))));
        fields.put(messageField, Map.of("value", summary.substring(0, Math.min(20, summary.length()))));
        LocalTime campusTime = Instant.ofEpochMilli(now).atZone(CAMPUS_ZONE).toLocalTime();
        var available = recipients.stream().filter(recipient ->
            DeliveryAvailability.includes(Availability.valueOf((String) recipient.get("availability")),
                (String) recipient.get("available_time"), campusTime)).limit(10).toList();
        for (var recipient : available) {
            String rider = recipient.get("rider_id").toString();
            int claimed = subscriptionMapper.claim(rider, template, now, cutoff);
            if (claimed == 1) {
                int result = wechat.sendReminder(appId, recipient.get("openid").toString(), template, fields);
                subscriptionMapper.recordSendResult(
                        rider,
                        now,
                        (result == 0 ? Reminder.SENT : Reminder.FAILED).name(),
                        result == 0 ? null : String.valueOf(result));
            }
        }
    }
}
