package com.campusfood.user.service.impl;

import com.campusfood.user.domain.UserProfile;
import com.campusfood.user.domain.vo.AvatarVo;
import com.campusfood.user.domain.vo.ProfileVo;
import com.campusfood.user.mapper.UserProfileMapper;
import com.campusfood.user.service.IProfileService;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProfileServiceImpl implements IProfileService {
    private static final int MAX_AVATAR_BYTES = 512 * 1024;
    private static final int MAX_AVATAR_DIMENSION = 2048;
    private final UserProfileMapper userProfileMapper;

    public ProfileServiceImpl(UserProfileMapper userProfileMapper) {
        this.userProfileMapper = userProfileMapper;
    }

    @Override
    public ProfileVo get(long userId) {
        UserProfile profile = userProfileMapper.findProfileById(userId);
        return new ProfileVo(profile.getId(), profile.getDisplayName(), profile.getAvatarMediaType() != null);
    }

    @Override
    @Transactional
    public ProfileVo update(long userId, String displayName, MultipartFile file) {
        String name = displayName == null ? null : displayName.strip();
        if (name == null ? file == null : name.isEmpty() || name.codePointCount(0, name.length()) > 32
                || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请输入 1–32 个字符的昵称");
        }
        if (file == null) {
            userProfileMapper.updateDisplayName(userId, name);
        } else {
            AvatarVo avatar = readAvatar(file);
            userProfileMapper.updateAvatar(userId, name, avatar.data(), avatar.mediaType());
        }
        return get(userId);
    }

    @Override
    public AvatarVo avatar(long userId) {
        UserProfile row = userProfileMapper.findAvatarById(userId);
        if (row == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "尚未设置头像");
        }
        return new AvatarVo(row.getAvatarData(), row.getAvatarMediaType());
    }

    private static AvatarVo readAvatar(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > MAX_AVATAR_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "头像大小须在 512 KB 以内");
        }
        try {
            byte[] data = file.getBytes();
            try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
                var readers = ImageIO.getImageReaders(input);
                if (readers.hasNext()) {
                    var reader = readers.next();
                    try {
                        String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                        if (("png".equals(format) || "jpeg".equals(format))) {
                            reader.setInput(input, true, true);
                            if (reader.getWidth(0) > MAX_AVATAR_DIMENSION || reader.getHeight(0) > MAX_AVATAR_DIMENSION) {
                                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "头像尺寸须在 2048 × 2048 像素以内");
                            }
                            reader.read(0);
                            return new AvatarVo(data, "image/" + format);
                        }
                    } finally {
                        reader.dispose();
                    }
                }
            }
        } catch (IOException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "无法读取头像图片");
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择 JPEG 或 PNG 头像");
    }
}
