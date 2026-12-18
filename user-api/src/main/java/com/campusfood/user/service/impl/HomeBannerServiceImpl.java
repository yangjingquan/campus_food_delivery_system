package com.campusfood.user.service.impl;

import com.campusfood.user.domain.vo.BannerVo;
import com.campusfood.user.domain.vo.PhotoVo;
import com.campusfood.user.mapper.HomeBannerMapper;
import com.campusfood.user.service.IHomeBannerService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HomeBannerServiceImpl implements IHomeBannerService {
    private final HomeBannerMapper homeBannerMapper;

    public HomeBannerServiceImpl(HomeBannerMapper homeBannerMapper) {
        this.homeBannerMapper = homeBannerMapper;
    }

    @Override
    public List<BannerVo> list() {
        return homeBannerMapper.listOrdered().stream()
                .map(row -> new BannerVo(row.getId(), row.getName(), row.getLinkType(), row.getLinkUrl(),
                        "/home-banners/" + row.getId() + "/image?v=" + row.getImageVersion()))
                .toList();
    }

    @Override
    public PhotoVo image(long id) {
        var row = homeBannerMapper.findImageById(id);
        if (row == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "轮播图不存在");
        return new PhotoVo(row.getImageData(), row.getMediaType());
    }
}
