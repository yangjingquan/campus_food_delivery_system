package com.campusfood.user.service;

import com.campusfood.user.dao.HomeBannerMapper;
import com.campusfood.user.dto.Banner;
import com.campusfood.user.dto.Photo;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HomeBannerService {
    private final HomeBannerMapper banners;

    public HomeBannerService(HomeBannerMapper banners) {
        this.banners = banners;
    }

    public List<Banner> list() {
        return banners.listOrdered().stream()
                .map(row -> new Banner(row.getId(), row.getName(), row.getLinkType(), row.getLinkUrl(),
                        "/home-banners/" + row.getId() + "/image?v=" + row.getImageVersion()))
                .toList();
    }

    public Photo image(long id) {
        var row = banners.findImageById(id);
        if (row == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "轮播图不存在");
        return new Photo(row.getImageData(), row.getMediaType());
    }
}
