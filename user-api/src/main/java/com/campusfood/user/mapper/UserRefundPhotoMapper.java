package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.UserRefundPhoto;
import org.apache.ibatis.annotations.Mapper;

/** user_refund_photo 表数据访问接口。 */
@Mapper
public interface UserRefundPhotoMapper extends BaseMapper<UserRefundPhoto> {
    default UserRefundPhoto findByRefundId(String refundId) {
        return selectOne(Wrappers.<UserRefundPhoto>lambdaQuery()
                .select(UserRefundPhoto::getPhotoData, UserRefundPhoto::getMediaType)
                .eq(UserRefundPhoto::getRefundId, refundId));
    }
}
