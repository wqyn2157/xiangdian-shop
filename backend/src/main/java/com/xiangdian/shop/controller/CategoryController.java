package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Category;
import com.xiangdian.shop.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "03. 商品分类", description = "商品分类查询及商家维护")
@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @Operation(summary = "查询全部分类列表")
    @GetMapping
    public ApiResponse<List<Category>> list() {
        return ApiResponse.ok(service.listAll());
    }

    @Operation(summary = "查询分类详情")
    @GetMapping("/{id}")
    public ApiResponse<Category> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.getById(id));
    }

    @Operation(summary = "新增分类（商家）")
    @PostMapping
    public ResponseEntity<ApiResponse<Category>> create(
            HttpServletRequest request,
            @Valid @RequestBody Requests.CategoryRequest body) {
        AuthHelper.requireMerchant(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.create(body)));
    }

    @Operation(summary = "编辑分类（商家）")
    @PutMapping("/{id}")
    public ApiResponse<Category> update(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody Requests.CategoryRequest body) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(service.update(id, body));
    }

    @Operation(summary = "删除分类（商家）")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(HttpServletRequest request, @PathVariable Long id) {
        AuthHelper.requireMerchant(request);
        service.delete(id);
        return ApiResponse.okMessage("分类已删除");
    }
}
