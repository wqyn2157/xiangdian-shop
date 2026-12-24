package com.xiangdian.shop.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiangdian.shop.common.BizException;
import com.xiangdian.shop.dto.PageResult;
import com.xiangdian.shop.dto.ProductVO;
import com.xiangdian.shop.dto.Requests;
import com.xiangdian.shop.entity.Category;
import com.xiangdian.shop.entity.Product;
import com.xiangdian.shop.mapper.CategoryMapper;
import com.xiangdian.shop.mapper.ProductMapper;
import com.xiangdian.shop.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("商品核心业务单元测试 (ProductServiceImpl)")
class ProductServiceImplTest {

    @Mock
    private ProductMapper productMapper;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    @DisplayName("分页查询：自动修正非法分页边界并默认仅查在售商品")
    void pageProducts_shouldClampPaginationAndDefaultOnSale() {
        ProductVO vo = new ProductVO();
        vo.setId(1L);
        vo.setName("云朵柔软抱枕");
        vo.setPriceFen(3990);

        Page<ProductVO> mockPage = new Page<>(1, 100);
        mockPage.setTotal(1);
        mockPage.setRecords(List.of(vo));

        when(productMapper.selectProductPage(any(Page.class), eq("抱枕"), isNull(), isNull(),
                eq("ON_SALE"), isNull(), isNull(), eq("price_asc"))).thenReturn(mockPage);

        PageResult<ProductVO> result = productService.pageProducts(
                " 抱枕 ", null, null, null, false, null, null, " price_asc ", 0, 500
        );

        ArgumentCaptor<Page<ProductVO>> pageCaptor = ArgumentCaptor.forClass(Page.class);
        verify(productMapper).selectProductPage(pageCaptor.capture(), eq("抱枕"), isNull(), isNull(),
                eq("ON_SALE"), isNull(), isNull(), eq("price_asc"));
        assertEquals(1, pageCaptor.getValue().getCurrent());
        assertEquals(100, pageCaptor.getValue().getSize());
        assertEquals(1, result.getTotal());
        assertEquals("云朵柔软抱枕", result.getItems().get(0).getName());
    }

    @Test
    @DisplayName("查询商品详情：商品不存在时抛出 PRODUCT_NOT_FOUND")
    void getDetail_whenMissing_shouldThrowNotFound() {
        when(productMapper.selectProductDetail(999L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> productService.getDetail(999L));
        assertEquals("PRODUCT_NOT_FOUND", ex.getErrorCode());
    }

    @Test
    @DisplayName("新增商品：分类有效且价格合法时成功落库并返回详情")
    void create_validProduct_shouldInsertAndReturnDetail() {
        Category cat = new Category();
        cat.setId(1L);
        cat.setName("家居");
        when(categoryMapper.selectById(1L)).thenReturn(cat);

        doAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(101L);
            return 1;
        }).when(productMapper).insert(any(Product.class));

        ProductVO createdVo = new ProductVO();
        createdVo.setId(101L);
        createdVo.setName("极简陶瓷花瓶");
        createdVo.setPriceFen(5900);
        when(productMapper.selectProductDetail(101L)).thenReturn(createdVo);

        Requests.ProductRequest req = new Requests.ProductRequest();
        req.setCategoryId(1L);
        req.setName("  极简陶瓷花瓶  ");
        req.setDescription("侘寂风手工釉面");
        req.setPriceFen(5900);
        req.setOldPriceFen(7900);
        req.setStock(20);
        req.setStatus("ON_SALE");

        ProductVO res = productService.create(req);
        assertEquals(101L, res.getId());
        assertEquals("极简陶瓷花瓶", res.getName());
        verify(productMapper).insert(any(Product.class));
    }

    @Test
    @DisplayName("新增商品：原价低于现价时拦截并抛出 INVALID_PRICE")
    void create_oldPriceLessThanPrice_shouldThrowInvalidPrice() {
        Category cat = new Category();
        cat.setId(1L);
        when(categoryMapper.selectById(1L)).thenReturn(cat);

        Requests.ProductRequest req = new Requests.ProductRequest();
        req.setCategoryId(1L);
        req.setName("价格异常商品");
        req.setPriceFen(8900);
        req.setOldPriceFen(5900);
        req.setStock(10);

        BizException ex = assertThrows(BizException.class, () -> productService.create(req));
        assertEquals("INVALID_PRICE", ex.getErrorCode());
        verify(productMapper, never()).insert(any(Product.class));
    }

    @Test
    @DisplayName("更新上下架状态：非法状态值应被拦截")
    void updateStatus_invalidStatus_shouldThrowBadRequest() {
        Product existing = new Product();
        existing.setId(1L);
        existing.setStatus("ON_SALE");
        when(productMapper.selectById(1L)).thenReturn(existing);

        BizException ex = assertThrows(BizException.class, () -> productService.updateStatus(1L, "DELETED"));
        assertEquals("INVALID_STATUS", ex.getErrorCode());
        verify(productMapper, never()).updateById(any(Product.class));
    }
}
