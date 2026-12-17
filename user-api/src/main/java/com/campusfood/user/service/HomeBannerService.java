package com.campusfood.user.service;

import com.campusfood.user.dto.Banner;
import com.campusfood.user.dto.Photo;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HomeBannerService {
    private final JdbcTemplate db;

    public HomeBannerService(JdbcTemplate db) {
        this.db = db;
    }

    public List<Banner> list() {
        return db.query("""
                SELECT id,name,link_type,link_url,image_version
                FROM home_banner ORDER BY sort_order DESC,id DESC
                """, (row, index) -> {
            long id = row.getLong(1);
            return new Banner(id, row.getString(2), row.getString(3), row.getString(4),
                    "/home-banners/" + id + "/image?v=" + row.getString(5));
        });
    }

    public Photo image(long id) {
        var image = db.query("SELECT image_data,media_type FROM home_banner WHERE id=?", row -> {
            if (!row.next()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "轮播图不存在");
            return new Photo(row.getBytes(1), row.getString(2));
        }, id);
        return image;
    }
}
