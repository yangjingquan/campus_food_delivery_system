package com.campusfood.admin.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.admin.domain.HomeBanner;
import com.campusfood.admin.domain.vo.HomeBannerImageVo;
import com.campusfood.admin.domain.vo.HomeBannerVo;
import com.campusfood.admin.mapper.HomeBannerMapper;
import com.campusfood.admin.service.IHomeBannerService;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** 首页轮播图管理服务实现。 */
@Service
public class HomeBannerServiceImpl implements IHomeBannerService {
    private static final int MAX_IMAGE_BYTES = 768 * 1024;
    private static final long MAX_IMAGE_PIXELS = 8_000_000;
    private static final Set<String> TAB_PAGES = Set.of("/pages/home/index", "/pages/orders/index", "/pages/mine/index");
    private static final Set<String> PAGES = Set.of(
            "/pages/home/index", "/pages/store/index", "/pages/cart/index", "/pages/confirm/index",
            "/pages/payment/index", "/pages/payment-result/index", "/pages/orders/index", "/pages/order-detail/index",
            "/pages/map/index", "/pages/refund/index", "/pages/aftersale/index", "/pages/addresses/index",
            "/pages/address-edit/index", "/pages/mine/index");

    private final HomeBannerMapper banners;

    public HomeBannerServiceImpl(HomeBannerMapper banners) {
        this.banners = banners;
    }

    @Override
    public List<HomeBannerVo> list() {
        return banners.selectList(Wrappers.<HomeBanner>lambdaQuery()
                .select(HomeBanner::getId, HomeBanner::getName, HomeBanner::getLinkType,
                        HomeBanner::getLinkUrl, HomeBanner::getSortOrder, HomeBanner::getImageVersion)
                .orderByDesc(HomeBanner::getSortOrder, HomeBanner::getId))
                .stream()
                .map(row -> new HomeBannerVo(row.getId(), row.getName(), row.getLinkType(),
                        row.getLinkUrl(), row.getSortOrder(), row.getImageVersion()))
                .toList();
    }

    @Override
    public HomeBannerImageVo image(long id) {
        HomeBanner row = banners.selectOne(Wrappers.<HomeBanner>lambdaQuery()
                .select(HomeBanner::getImageData, HomeBanner::getMediaType)
                .eq(HomeBanner::getId, id));
        if (row == null) throw missing();
        return new HomeBannerImageVo(row.getImageData(), row.getMediaType());
    }

    @Override
    public void save(Long id, String name, String linkType, String linkUrl, int sortOrder, MultipartFile file) {
        String title = name.trim();
        if (title.isEmpty() || title.length() > 80) throw invalid("请输入 1 至 80 字的轮播图名称");
        String destination = validateDestination(linkType, linkUrl);
        if (file == null) {
            if (id == null) throw invalid("请上传轮播图片");
            requireChanged(banners.update(null, Wrappers.<HomeBanner>lambdaUpdate()
                    .eq(HomeBanner::getId, id)
                    .set(HomeBanner::getName, title)
                    .set(HomeBanner::getLinkType, linkType)
                    .set(HomeBanner::getLinkUrl, destination)
                    .set(HomeBanner::getSortOrder, sortOrder)));
            return;
        }
        HomeBannerImageVo image = readImage(file);
        String revision = UUID.randomUUID().toString();
        if (id == null) {
            HomeBanner banner = new HomeBanner();
            banner.setName(title);
            banner.setLinkType(linkType);
            banner.setLinkUrl(destination);
            banner.setSortOrder(sortOrder);
            banner.setImageData(image.bytes());
            banner.setMediaType(image.mediaType());
            banner.setImageVersion(revision);
            banners.insert(banner);
        } else {
            requireChanged(banners.update(null, Wrappers.<HomeBanner>lambdaUpdate()
                    .eq(HomeBanner::getId, id)
                    .set(HomeBanner::getName, title)
                    .set(HomeBanner::getLinkType, linkType)
                    .set(HomeBanner::getLinkUrl, destination)
                    .set(HomeBanner::getSortOrder, sortOrder)
                    .set(HomeBanner::getImageData, image.bytes())
                    .set(HomeBanner::getMediaType, image.mediaType())
                    .set(HomeBanner::getImageVersion, revision)));
        }
    }

    @Override
    public void delete(long id) {
        requireChanged(banners.deleteById(id));
    }

    static String validateDestination(String type, String url) {
        String destination = url.trim();
        if (destination.isEmpty() || destination.length() > 2048
                || destination.codePoints().anyMatch(c -> Character.isISOControl(c) || c == '\\')) {
            throw invalid("请输入有效的跳转地址");
        }
        switch (type) {
            case "page":
                if (!destination.startsWith("/")) destination = "/" + destination;
                int query = destination.indexOf('?');
                String path = query < 0 ? destination : destination.substring(0, query);
                if (!PAGES.contains(path) || destination.indexOf('#') >= 0) {
                    throw invalid("请选择已注册的用户端小程序页面");
                }
                if (query >= 0 && TAB_PAGES.contains(path)) {
                    throw invalid("底部导航页面不能携带跳转参数");
                }
                return destination;
            case "external":
                try {
                    URI uri = URI.create(destination);
                    if ("https".equals(uri.getScheme()) && uri.getHost() != null
                            && uri.getHost().matches("[A-Za-z0-9.-]+") && uri.getRawUserInfo() == null) {
                        return destination;
                    }
                } catch (IllegalArgumentException ignored) {
                    // 地址格式错误，统一返回可直接在表单中显示的提示。
                }
                throw invalid("站外链接必须是有效的 HTTPS 地址");
            default:
                throw invalid("请选择有效的跳转方式");
        }
    }

    private static HomeBannerImageVo readImage(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > MAX_IMAGE_BYTES) {
            throw invalid("请上传不超过 768 KB 的 JPG、PNG 或 WebP 图片");
        }
        try (var source = new MemoryCacheImageInputStream(file.getInputStream())) {
            var readers = ImageIO.getImageReaders(source);
            if (!readers.hasNext()) throw invalid("请上传有效的 JPG、PNG 或 WebP 图片");
            var reader = readers.next();
            try {
                String mediaType = switch (reader.getFormatName().toLowerCase(Locale.ROOT)) {
                    case "png" -> "image/png";
                    case "jpeg" -> "image/jpeg";
                    case "webp" -> "image/webp";
                    default -> throw invalid("仅支持 JPG、PNG 和 WebP 图片");
                };
                reader.setInput(source);
                // 先读尺寸再解码，避免小文件声明异常大的图像。
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width < 1 || height < 1 || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw invalid("图片尺寸过大，请缩小后上传");
                }
                reader.read(0);
                return new HomeBannerImageVo(file.getBytes(), mediaType);
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException error) {
            throw invalid("图片无法读取，请重新选择 JPG、PNG 或 WebP 图片");
        }
    }

    private static void requireChanged(int count) {
        if (count == 0) throw missing();
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "轮播图不存在");
    }

    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
