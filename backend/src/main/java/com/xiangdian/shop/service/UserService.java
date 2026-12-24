package com.xiangdian.shop.service;

import com.xiangdian.shop.dto.ExtraRequests;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.User;

import java.util.List;
import java.util.Map;

public interface UserService {

    List<User> listAll();

    User getById(Long id);

    Map<String, Object> getProfileSummary(Long userId);

    User create(Requests.UserRequest request);

    User update(Long id, Requests.UserRequest request);

    User updateSelfProfile(Long userId, ExtraRequests.ProfileUpdateRequest request);

    User updateStatus(Long id, String status);

    void delete(Long id);
}
