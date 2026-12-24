package com.campusfood.merchant.common.utils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 58mm 小票按 32 个半角字宽排版，长商品名换行且完整保留。 */
@Component
public class ReceiptFormatter {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.of("Asia/Shanghai"));

    public String format(Map<String, Object> ticket) {
        StringBuilder receipt = new StringBuilder("<C><B><L1>")
                .append(text(ticket.get("merchantName"))).append("</L1></B></C><BR>");
        boolean pickup = "pickup".equals(ticket.get("fulfillmentType"));
        if (ticket.get("pickupNumber") instanceof Number number) {
            receipt.append("<C><B><L1>#").append(pickup ? 'Z' : 'W').append(number.longValue())
                    .append("</L1></B></C><BR>");
        }
        if (pickup) receipt.append("<C>到店自取</C><BR>");
        else receipt.append("<QRCODE>").append(text(ticket.get("id"))).append("</QRCODE><BR>");
        receipt.append(column("名称", 12)).append(column("单价", 7))
                .append(column("数量", 5)).append("金额<BR>");
        for (Map<String, Object> item : lines(ticket)) {
            List<String> names = wrap(text(item.get("name")), 12);
            for (int i = 0; i < names.size() - 1; i++) receipt.append(names.get(i)).append("<BR>");
            receipt.append(column(names.getLast(), 12)).append(column(money(item.get("priceCents")), 7))
                    .append(column(item.get("quantity").toString(), 5))
                    .append(money(item.get("amountCents"))).append("<BR>");
            if (item.get("optionText") instanceof String options && !options.isBlank()) {
                appendOptions(receipt, options);
            }
        }
        // 使用中文单位，避免部分热敏打印机将半角人民币符号打印为异常字形。
        receipt.append("--------------------------------<BR>");
        if (!pickup && ticket.get("boxFeeCents") instanceof Number fee && fee.longValue() > 0) {
            receipt.append("<R>餐盒费：").append(money(fee)).append("元</R><BR>");
        }
        if (!pickup) receipt.append("<R>配送费：").append(money(ticket.get("deliveryCents"))).append("元</R><BR>");
        receipt.append("<R><B>总金额：").append(money(ticket.get("paidCents"))).append("元</B></R><BR>")
                .append(pickup ? "取餐地点：" : "送货地址：").append(text(ticket.get("address"))).append("<BR>");
        if (ticket.get("maskedReceiverName") instanceof String name && !name.isEmpty()) {
            receipt.append("点餐人：").append(text(name)).append("<BR>");
        }
        if (ticket.get("maskedPhone") instanceof String phone && !phone.isEmpty()) {
            receipt.append("手机号：").append(phone).append("<BR>");
        }
        if (ticket.get("tableware") instanceof String tableware && !tableware.isBlank()) {
            receipt.append("餐具：").append(text(tableware)).append("<BR>");
        }
        if (ticket.get("remark") instanceof String remark && !remark.isBlank()) {
            for (String row : wrap("备注：" + text(remark.strip()), 32)) {
                receipt.append("<B>").append(row).append("</B><BR>");
            }
        }
        receipt.append("下单时间：").append(time(ticket.get("createdAt"))).append("<BR><BR>");
        String content = receipt.toString();
        if (content.getBytes(StandardCharsets.UTF_8).length > 5000) {
            throw Inputs.invalid("完整小票内容超过打印机 5000 字节限制，请复制小票内容处理");
        }
        return content;
    }

    /** 使用下单时的分组快照，补打时也不依赖当前菜单。两格缩进归属到上方餐品。 */
    private void appendOptions(StringBuilder receipt, String options) {
        for (String group : options.split(" · ")) {
            if (group.isBlank()) continue;
            String line = text(group).replaceAll("\\(\\+¥([0-9]+\\.[0-9]{2})\\)", "(+$1元)");
            // 优先在增加项之间换行，尽量将名称和加价印在同一行。
            String pending = "";
            for (String part : line.split("、", -1)) {
                String joined = pending.isEmpty() ? part : pending + "、" + part;
                if (!pending.isEmpty() && printWidth(joined) > 30) {
                    appendOptionLine(receipt, pending);
                    pending = part;
                } else {
                    pending = joined;
                }
            }
            appendOptionLine(receipt, pending);
        }
    }

    private void appendOptionLine(StringBuilder receipt, String line) {
        for (String row : wrap(line, 30)) receipt.append("  ").append(row).append("<BR>");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> lines(Map<String, Object> ticket) {
        return (List<Map<String, Object>>) ticket.get("lines");
    }

    public static String money(Object cents) {
        return BigDecimal.valueOf(((Number) cents).longValue(), 2).toPlainString();
    }

    public static String time(Object value) {
        if (value instanceof Timestamp timestamp) return TIME.format(timestamp.toInstant());
        throw new IllegalArgumentException("下单时间不可用");
    }

    public static String maskName(String name) {
        if (name == null || name.isBlank()) return "";
        int[] characters = name.strip().codePoints().toArray();
        if (characters.length == 1) return "*";
        String first = new String(characters, 0, 1);
        if (characters.length == 2) return first + "*";
        return first + "*".repeat(characters.length - 2) + new String(characters, characters.length - 1, 1);
    }

    public static String maskPhone(String phone) {
        if (phone == null) return "";
        String number = phone.strip();
        return number.matches("[0-9]{11}") ? number.substring(0, 3) + "****" + number.substring(7) : "";
    }

    public static String text(Object value) {
        // 全角尖括号阻止商户名称、商品名和地址注入打印机控制标签。
        return String.valueOf(value).replace('<', '＜').replace('>', '＞').replace('&', '＆')
                .replaceAll("[\\p{Cntrl}]", " ");
    }

    private int printWidth(String value) {
        return value.codePoints().map(code -> code < 128 ? 1 : 2).sum();
    }

    private String column(String value, int width) {
        return value + " ".repeat(Math.max(0, width - printWidth(value)));
    }

    private List<String> wrap(String value, int width) {
        var rows = new java.util.ArrayList<String>();
        StringBuilder line = new StringBuilder();
        int used = 0;
        for (int code : value.codePoints().toArray()) {
            int size = code < 128 ? 1 : 2;
            if (used + size > width) {
                rows.add(line.toString());
                line.setLength(0);
                used = 0;
            }
            line.appendCodePoint(code);
            used += size;
        }
        rows.add(line.toString());
        return rows;
    }
}
