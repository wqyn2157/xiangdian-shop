package com.xiangdian.shop.controller;

import com.xiangdian.shop.common.ApiResponse;
import com.xiangdian.shop.common.AuthHelper;
import com.xiangdian.shop.dto.PageResult;
import com.xiangdian.shop.dto.ProductVO;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "02. 商品目录", description = "商品分页检索、排序、详情及商家上下架维护")
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @Operation(summary = "分页查询商品列表", description = "支持关键字、分类、价格区间与默认/销量/价格排序")
    @GetMapping
    public ApiResponse<PageResult<ProductVO>> queryPage(
            HttpServletRequest request,
            @RequestParam(name = "q", required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "false") boolean includeAll,
            @RequestParam(required = false) Integer minPriceFen,
            @RequestParam(required = false) Integer maxPriceFen,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        if (includeAll) {
            AuthHelper.requireMerchant(request);
        }
        return ApiResponse.ok(service.pageProducts(
                keyword, categoryId, category, status, includeAll,
                minPriceFen, maxPriceFen, sort, page, pageSize
        ));
    }

    @Operation(summary = "查询商品详情")
    @GetMapping("/{id}")
    public ApiResponse<ProductVO> detail(@PathVariable Long id) {
        return ApiResponse.ok(service.getDetail(id));
    }

    @Operation(summary = "新增商品（商家）")
    @PostMapping
    public ResponseEntity<ApiResponse<ProductVO>> create(
            HttpServletRequest request,
            @Valid @RequestBody Requests.ProductRequest body) {
        AuthHelper.requireMerchant(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(service.create(body)));
    }

    @Operation(summary = "编辑商品（商家）")
    @PutMapping("/{id}")
    public ApiResponse<ProductVO> update(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody Requests.ProductRequest body) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(service.update(id, body));
    }

    @Operation(summary = "上下架商品（商家）")
    @PatchMapping("/{id}/status")
    public ApiResponse<ProductVO> changeStatus(
            HttpServletRequest request,
            @PathVariable Long id,
            @Valid @RequestBody Requests.StatusUpdateRequest body) {
        AuthHelper.requireMerchant(request);
        return ApiResponse.ok(service.updateStatus(id, body.getStatus()));
    }

    @Operation(summary = "删除商品（商家）")
    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(HttpServletRequest request, @PathVariable Long id) {
        AuthHelper.requireMerchant(request);
        service.delete(id);
        return ApiResponse.okMessage("商品已删除");
    }
}
