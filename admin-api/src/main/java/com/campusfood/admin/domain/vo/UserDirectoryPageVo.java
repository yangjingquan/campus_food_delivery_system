package com.campusfood.admin.domain.vo;

import java.util.List;
import java.util.Map;

/** 小程序用户目录分页结果。 */
public record UserDirectoryPageVo(List<Map<String, Object>> rows, long total, int page, int pageSize) {
}
