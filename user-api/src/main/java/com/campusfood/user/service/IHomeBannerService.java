package com.campusfood.user.service;

import com.campusfood.user.domain.vo.BannerVo;
import com.campusfood.user.domain.vo.PhotoVo;
import java.util.List;

/** 首页轮播图服务接口。 */
public interface IHomeBannerService {
    List<BannerVo> list();

    PhotoVo image(long id);
}
