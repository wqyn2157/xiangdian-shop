package com.xiangdian.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.ExtraRequests;
import com.xiangdian.shop.entity.Address;
import com.xiangdian.shop.mapper.AddressMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class AddressService {

    private final AddressMapper addressMapper;

    public AddressService(AddressMapper addressMapper) {
        this.addressMapper = addressMapper;
    }

    public List<Address> listByUser(Long userId) {
        return addressMapper.selectList(
                new LambdaQueryWrapper<Address>()
                        .eq(Address::getUserId, userId)
                        .orderByDesc(Address::getIsDefault, Address::getId)
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public Address create(Long userId, ExtraRequests.AddressRequest req) {
        long existingCount = addressMapper.selectCount(
                new LambdaQueryWrapper<Address>().eq(Address::getUserId, userId)
        );
        boolean makeDefault = Boolean.TRUE.equals(req.getIsDefault()) || existingCount == 0;
        if (makeDefault) {
            clearDefault(userId);
        }
        LocalDateTime now = LocalDateTime.now();
        Address addr = new Address();
        addr.setUserId(userId);
        addr.setRecipient(req.getRecipient().trim());
        addr.setPhone(req.getPhone().trim());
        addr.setAddress(req.getAddress().trim());
        addr.setTag(req.getTag() == null || req.getTag().isBlank() ? "常用" : req.getTag().trim());
        addr.setIsDefault(makeDefault);
        addr.setCreatedAt(now);
        addr.setUpdatedAt(now);
        addressMapper.insert(addr);
        return addr;
    }

    @Transactional(rollbackFor = Exception.class)
    public Address update(Long userId, Long id, ExtraRequests.AddressRequest req) {
        Address addr = requireOwned(userId, id);
        if (Boolean.TRUE.equals(req.getIsDefault())) {
            clearDefault(userId);
            addr.setIsDefault(true);
        }
        addr.setRecipient(req.getRecipient().trim());
        addr.setPhone(req.getPhone().trim());
        addr.setAddress(req.getAddress().trim());
        if (req.getTag() != null && !req.getTag().isBlank()) {
            addr.setTag(req.getTag().trim());
        }
        addr.setUpdatedAt(LocalDateTime.now());
        addressMapper.updateById(addr);
        return addr;
    }

    @Transactional(rollbackFor = Exception.class)
    public Address setDefault(Long userId, Long id) {
        Address addr = requireOwned(userId, id);
        clearDefault(userId);
        addr.setIsDefault(true);
        addr.setUpdatedAt(LocalDateTime.now());
        addressMapper.updateById(addr);
        return addr;
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id) {
        Address addr = requireOwned(userId, id);
        addressMapper.deleteById(id);
        if (Boolean.TRUE.equals(addr.getIsDefault())) {
            List<Address> rest = listByUser(userId);
            if (!rest.isEmpty()) {
                Address first = rest.get(0);
                first.setIsDefault(true);
                addressMapper.updateById(first);
            }
        }
    }

    private Address requireOwned(Long userId, Long id) {
        Address addr = addressMapper.selectById(id);
        if (addr == null || !Objects.equals(addr.getUserId(), userId)) {
            throw BizException.notFound("ADDRESS_NOT_FOUND", "收货地址不存在");
        }
        return addr;
    }

    private void clearDefault(Long userId) {
        addressMapper.update(null, new LambdaUpdateWrapper<Address>()
                .eq(Address::getUserId, userId)
                .set(Address::getIsDefault, false));
    }
}
