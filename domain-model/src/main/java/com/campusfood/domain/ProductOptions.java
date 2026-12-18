package com.campusfood.domain;

import java.math.BigDecimal;
import java.util.*;
import tools.jackson.databind.json.JsonMapper;

/** 选项随商品一起保存。订单只使用锁定后的商品配置计价。 */
public final class ProductOptions {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    public record Option(String id, String name, long extraCents, boolean preferred, boolean soldOut) {}
    public record Group(String name, boolean multiple, List<Option> options) {}
    public record Choice(String id, String group, String name, long extraCents) {}
    public record Quote(long priceCents, String text) {}

    private ProductOptions() {}

    public static List<Group> read(Object stored) {
        return stored == null ? List.of() : List.of(JSON.readValue(stored.toString(), Group[].class));
    }

    public static String save(Object input, Object previous) {
        if (!(input instanceof List<?> groups)) throw invalid("分组格式错误");
        Set<String> retained = new HashSet<>();
        for (Group group : read(previous)) {
            for (Option option : group.options()) retained.add(option.id());
        }
        Set<String> names = new HashSet<>();
        List<Group> result = new ArrayList<>();
        for (Object entry : groups) {
            if (!(entry instanceof Map<?, ?> group)) throw invalid("分组格式错误");
            String name = label(group.get("name"), "组名");
            if (!names.add(name)) throw invalid("分组重名 " + name);
            if (!(group.get("multiple") instanceof Boolean multiple)
                    || !(group.get("options") instanceof List<?> options) || options.isEmpty()) {
                throw invalid(name + " 请至少添加一个选项");
            }
            List<Option> values = new ArrayList<>();
            Set<String> labels = new HashSet<>();
            for (Object item : options) {
                if (!(item instanceof Map<?, ?> value)) throw invalid(name + " 选项格式错误");
                String title = label(value.get("name"), name + " 的选项");
                if (!labels.add(title)) throw invalid(name + " 选项重名 " + title);
                String id = Objects.toString(value.get("id"), "");
                if (id.isEmpty()) id = UUID.randomUUID().toString();
                else if (!retained.remove(id)) throw invalid(name + " 选项已变化，请刷新");
                if (!(value.get("preferred") instanceof Boolean preferred)
                        || !(value.get("soldOut") instanceof Boolean soldOut)) throw invalid(title + " 状态无效");
                values.add(new Option(id, title, cents(value.get("extraCents"), title), preferred, soldOut));
            }
            if (values.stream().filter(Option::preferred).count() != (multiple ? 0 : 1)) {
                throw invalid(name + (multiple ? " 增加项不可预选" : " 请选择一个默认项"));
            }
            result.add(new Group(name, multiple, values));
        }
        result.sort(Comparator.comparing(Group::multiple));
        return JSON.writeValueAsString(result);
    }

    private static String label(Object value, String field) {
        if (!(value instanceof String text) || text.isBlank() || text.chars().anyMatch(Character::isISOControl)) {
            throw invalid(field + " 名称无效");
        }
        return text.strip();
    }

    private static long cents(Object value, String title) {
        if (value instanceof Integer || value instanceof Long) {
            long amount = ((Number) value).longValue();
            if (amount >= 0 && amount <= 10_000_000) return amount;
        }
        throw invalid(title + " 加价须为 0 至 100000 元，最多两位小数");
    }

    public static List<Choice> choices(Object input) {
        if (input == null) return List.of();
        if (!(input instanceof List<?> list)) throw invalid("选择格式错误");
        Map<String, Choice> result = new TreeMap<>();
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> value)) throw invalid("选择格式错误");
            String id = label(value.get("id"), "选项编号");
            String name = label(value.get("name"), "选项");
            Choice choice = new Choice(id, label(value.get("group"), "分组"), name, cents(value.get("extraCents"), name));
            if (result.put(id, choice) != null) throw invalid(name + " 不可重复选择");
        }
        return List.copyOf(result.values());
    }

    public static Quote quote(long base, List<Group> groups, List<Choice> choices) {
        Map<String, Choice> pending = new HashMap<>();
        for (Choice choice : choices) pending.put(choice.id(), choice);
        long price = base;
        StringJoiner text = new StringJoiner(" · ");
        for (Group group : groups) {
            List<String> selected = new ArrayList<>();
            for (Option option : group.options()) {
                Choice requested = pending.remove(option.id());
                if (requested == null) continue;
                if (option.soldOut()) throw invalid(option.name() + " 已售罄，请重新选择");
                if (!requested.equals(new Choice(option.id(), group.name(), option.name(), option.extraCents()))) {
                    throw invalid(group.name() + " 已变化，请重新确认");
                }
                price = Math.addExact(price, option.extraCents());
                selected.add(option.name() + (option.extraCents() == 0 ? "" :
                        "(+¥" + BigDecimal.valueOf(option.extraCents(), 2).toPlainString() + ")"));
            }
            if (!group.multiple() && selected.size() != 1) throw invalid(group.name() + " 需选择一项，请更新菜单后重选");
            if (!selected.isEmpty()) text.add(group.name() + "：" + String.join("、", selected));
        }
        if (!pending.isEmpty()) throw invalid("选项已失效，请重新选择");
        return new Quote(price, text.toString());
    }

    private static IllegalArgumentException invalid(String message) {
        return new IllegalArgumentException(message);
    }
}
