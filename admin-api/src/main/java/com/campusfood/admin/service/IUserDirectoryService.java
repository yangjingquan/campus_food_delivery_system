package com.campusfood.admin.service;

import com.campusfood.admin.domain.vo.UserDirectoryPageVo;

/** 小程序用户目录查询服务接口。 */
public interface IUserDirectoryService {
    UserDirectoryPageVo list(String authorization, String role, String keyword, int page, int pageSize);
}
