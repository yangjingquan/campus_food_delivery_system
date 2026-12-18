package com.campusfood.user.service;

import com.campusfood.user.domain.vo.AvatarVo;
import com.campusfood.user.domain.vo.ProfileVo;
import org.springframework.web.multipart.MultipartFile;

/** 用户个人资料与头像服务接口。 */
public interface IProfileService {
    ProfileVo get(long userId);

    ProfileVo update(long userId, String displayName, MultipartFile file);

    AvatarVo avatar(long userId);
}
