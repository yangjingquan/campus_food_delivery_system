package com.campusfood.admin.service;

import com.campusfood.admin.domain.vo.HomeBannerImageVo;
import com.campusfood.admin.domain.vo.HomeBannerVo;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

/** 首页轮播图管理服务接口。 */
public interface IHomeBannerService {
    List<HomeBannerVo> list();

    HomeBannerImageVo image(long id);

    void save(Long id, String name, String linkType, String linkUrl, int sortOrder, MultipartFile file);

    void delete(long id);
}
