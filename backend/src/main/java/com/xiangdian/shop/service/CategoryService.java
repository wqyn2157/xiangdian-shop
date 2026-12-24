package com.xiangdian.shop.service;

import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Category;

import java.util.List;

public interface CategoryService {

    List<Category> listAll();

    Category getById(Long id);

    Category create(Requests.CategoryRequest request);

    Category update(Long id, Requests.CategoryRequest request);

    void delete(Long id);
}
