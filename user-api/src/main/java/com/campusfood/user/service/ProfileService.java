package com.campusfood.user.service;

import com.campusfood.user.dao.UserProfileMapper;
import com.campusfood.user.dto.Avatar;
import com.campusfood.user.dto.Profile;
import com.campusfood.user.entity.UserProfile;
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
public class ProfileService {
    private static final int MAX_AVATAR_BYTES = 512 * 1024;
    private static final int MAX_AVATAR_DIMENSION = 2048;
    private final UserProfileMapper userProfiles;

    public ProfileService(UserProfileMapper userProfiles) {
        this.userProfiles = userProfiles;
    }

    public Profile get(long userId) {
        UserProfile profile = userProfiles.findProfileById(userId);
        return new Profile(profile.getId(), profile.getDisplayName(), profile.getAvatarMediaType() != null);
    }

    @Transactional
    public Profile update(long userId, String displayName, MultipartFile file) {
        String name = displayName == null ? null : displayName.strip();
        if (name == null ? file == null : name.isEmpty() || name.codePointCount(0, name.length()) > 32
                || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请输入 1–32 个字符的昵称");
        }
        if (file == null) {
            userProfiles.updateDisplayName(userId, name);
        } else {
            Avatar avatar = readAvatar(file);
            userProfiles.updateAvatar(userId, name, avatar.data(), avatar.mediaType());
        }
        return get(userId);
    }

    public Avatar avatar(long userId) {
        UserProfile row = userProfiles.findAvatarById(userId);
        if (row == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "尚未设置头像");
        }
        return new Avatar(row.getAvatarData(), row.getAvatarMediaType());
    }

    private static Avatar readAvatar(MultipartFile file) {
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
                            return new Avatar(data, "image/" + format);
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
