package com.campusfood.user.service.impl;

import com.campusfood.user.domain.UserAddress;
import com.campusfood.user.domain.dto.AddressCoordinates;
import com.campusfood.user.mapper.AddressMapper;
import com.campusfood.user.mapper.UserAddressMapper;
import com.campusfood.user.service.IAddressService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AddressServiceImpl implements IAddressService {
    private final UserAddressMapper userAddressMapper;
    private final AddressMapper addressMapper;

    public AddressServiceImpl(UserAddressMapper userAddressMapper, AddressMapper addressMapper) {
        this.userAddressMapper = userAddressMapper;
        this.addressMapper = addressMapper;
    }

    @Override
    public List<Map<String, Object>> list(long userId) {
        return addressMapper.listByUserId(userId);
    }

    @Override
    @Transactional
    public Map<String, Object> create(long userId, Map<String, Object> body) {
        Address address = validate(body);
        var coordinates = AddressCoordinates.require(body);
        String id = UUID.randomUUID().toString();
        boolean makeDefault = address.makeDefault() || userAddressMapper.countByUserId(userId) == 0;
        if (makeDefault) userAddressMapper.clearDefaultByUserId(userId);
        var entity = new UserAddress();
        entity.setId(id);
        entity.setUserId(userId);
        entity.setReceiverName(address.name());
        entity.setPhone(address.phone());
        entity.setBuilding(address.building());
        entity.setRoom(address.room());
        entity.setLatitude(coordinates.latitude());
        entity.setLongitude(coordinates.longitude());
        entity.setIsDefault(makeDefault);
        userAddressMapper.insert(entity);
        return byId(userId, id);
    }

    @Override
    @Transactional
    public Map<String, Object> update(long userId, String id, Map<String, Object> body) {
        require(userId, id);
        Address address = validate(body);
        var coordinates = AddressCoordinates.require(body);
        boolean makeDefault = address.makeDefault();
        if (makeDefault) userAddressMapper.clearDefaultByUserId(userId);
        userAddressMapper.updateOwned(id, userId, address.name(), address.phone(), address.building(),
                address.room(), coordinates.latitude(), coordinates.longitude(), makeDefault);
        fillLegacyOrderCoordinates(userId, id, address, coordinates);
        return byId(userId, id);
    }

    @Override
    @Transactional
    public void delete(long userId, String id) {
        Map<String, Object> row = require(userId, id);
        userAddressMapper.deleteOwned(id, userId);
        if (Boolean.TRUE.equals(row.get("is_default"))) {
            addressMapper.promoteLatestAsDefault(userId);
        }
    }

    @Override
    public Map<String, Object> require(long userId, String id) {
        Map<String, Object> row = addressMapper.findByIdAndUserId(id, userId);
        if (row == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "收餐地址不存在");
        return row;
    }

    /** 只补齐原地址楼栋、门牌完全相同且仍未结束的旧订单，不覆盖已有目的地。 */
    private void fillLegacyOrderCoordinates(long userId, String id, Address address, AddressCoordinates coordinates) {
        addressMapper.fillLegacyOrderCoordinates(coordinates.latitude(), coordinates.longitude(),
                userId, id, address.building(), address.room());
    }

    private Map<String, Object> byId(long userId, String id) { return require(userId, id); }

    private static Address validate(Map<String, Object> body) {
        String name = text(body, "name");
        String phone = text(body, "phone");
        String building = text(body, "building");
        String room = text(body, "room");
        if (name.isBlank() || name.length() > 20) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写 1 至 20 个字的联系人");
        if (!phone.matches("1[3-9][0-9]{9}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请输入有效的 11 位手机号");
        if (building.isBlank() || building.length() > 80) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择或填写宿舍楼");
        if (room.isBlank() || room.length() > 80) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写寝室门牌");
        return new Address(name, phone, building, room, Boolean.TRUE.equals(body.get("isDefault")));
    }

    private static String text(Map<String, Object> body, String key) { return body.get(key) == null ? "" : body.get(key).toString().trim(); }
    private record Address(String name, String phone, String building, String room, boolean makeDefault) {}
}
