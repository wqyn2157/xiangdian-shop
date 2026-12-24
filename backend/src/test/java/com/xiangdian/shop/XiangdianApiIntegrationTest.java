package com.xiangdian.shop;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class XiangdianApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String account, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("account", account, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();
        return readData(res).get("token").asText();
    }

    @Test
    void testAuthAndRoleAccessControl() throws Exception {
        // 未登录访问受保护接口返回 401
        mockMvc.perform(get("/api/v1/cart"))
                .andExpect(status().isUnauthorized());

        // 禁用账号无法登录返回 403
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("account", "locked_user", "password", "123456"))))
                .andExpect(status().isForbidden());

        // 普通买家访问商家工作台返回 403
        String buyerToken = loginAndGetToken("shiguang_demo", "123456");
        mockMvc.perform(get("/api/v1/admin/overview")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());

        // 商家登录访问工作台返回 200
        String merchantToken = loginAndGetToken("merchant_chen", "123456");
        mockMvc.perform(get("/api/v1/admin/overview")
                        .header("Authorization", "Bearer " + merchantToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pendingRefunds").isNumber());
    }

    @Test
    void testMerchantProductCrudAndSorting() throws Exception {
        String merchantToken = loginAndGetToken("merchant_chen", "123456");

        // 校验按价格升序与销量降序
        MvcResult ascRes = mockMvc.perform(get("/api/v1/products?sort=price_asc"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode ascItems = readData(ascRes).get("items");
        assertTrue(ascItems.get(0).get("priceFen").asInt() <= ascItems.get(1).get("priceFen").asInt());

        MvcResult salesRes = mockMvc.perform(get("/api/v1/products?sort=sales_desc"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode salesItems = readData(salesRes).get("items");
        assertTrue(salesItems.get(0).get("salesCount").asInt() >= salesItems.get(1).get("salesCount").asInt());

        MvcResult createCat = mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "测试文创", "icon", "🎨", "sortOrder", 9))))
                .andExpect(status().isCreated())
                .andReturn();
        long catId = readData(createCat).get("id").asLong();

        MvcResult createProd = mockMvc.perform(post("/api/v1/products")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", catId,
                                "name", "手绘明信片",
                                "description", "测试新品",
                                "priceFen", 1990,
                                "oldPriceFen", 2990,
                                "stock", 12,
                                "status", "ON_SALE"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long prodId = readData(createProd).get("id").asLong();

        mockMvc.perform(delete("/api/v1/products/" + prodId)
                        .header("Authorization", "Bearer " + merchantToken))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/categories/" + catId)
                        .header("Authorization", "Bearer " + merchantToken))
                .andExpect(status().isOk());
    }

    @Test
    void testAddressAndFavoritesPersistence() throws Exception {
        String buyerToken = loginAndGetToken("shiguang_demo", "123456");

        MvcResult addrRes = mockMvc.perform(post("/api/v1/addresses")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "recipient", "拾光测试",
                                "phone", "13800009999",
                                "address", "河南省濮阳市华龙区测试街道 88 号",
                                "tag", "学校",
                                "isDefault", true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.isDefault").value(true))
                .andReturn();
        long addrId = readData(addrRes).get("id").asLong();

        mockMvc.perform(delete("/api/v1/addresses/" + addrId)
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk());

        // 收藏与取消收藏
        mockMvc.perform(post("/api/v1/favorites/2")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.favorited").value(true));

        mockMvc.perform(get("/api/v1/favorites/2/status")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.favorited").value(true));

        mockMvc.perform(delete("/api/v1/favorites/2")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.favorited").value(false));
    }

    @Test
    void testFullOrderLifecycleAndRefundApproval() throws Exception {
        String buyerToken = loginAndGetToken("shiguang_demo", "123456");
        String merchantToken = loginAndGetToken("merchant_chen", "123456");

        int stockBefore = readData(mockMvc.perform(get("/api/v1/products/3"))
                .andExpect(status().isOk()).andReturn()).get("stock").asInt();

        mockMvc.perform(delete("/api/v1/cart").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk());
        MvcResult cartRes = mockMvc.perform(put("/api/v1/cart/items/3")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":2}"))
                .andExpect(status().isOk())
                .andReturn();
        int cartVersion = readData(cartRes).get("version").asInt();

        Map<String, Object> shipping = Map.of(
                "recipient", "拾光会员",
                "phone", "13800000001",
                "address", "河南省濮阳市华龙区拾光路 88 号"
        );
        MvcResult orderRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + buyerToken)
                        .header("Idempotency-Key", "it-order-refund-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "cartVersion", cartVersion,
                                "expectedPayableFen", 10200,
                                "couponId", 1,
                                "shipping", shipping
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String orderNo = readData(orderRes).get("orderNo").asText();

        // 发起支付 + 回调成功
        MvcResult payRes = mockMvc.perform(post("/api/v1/orders/" + orderNo + "/payments")
                        .header("Authorization", "Bearer " + buyerToken)
                        .header("Idempotency-Key", "it-pay-refund-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\":\"WECHAT\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String paymentNo = readData(payRes).get("paymentNo").asText();

        mockMvc.perform(post("/api/v1/payment-notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "paymentNo", paymentNo,
                                "providerTxnId", "WX-IT-REF-001",
                                "result", "SUCCESS",
                                "amountFen", 10200
                        ))))
                .andExpect(status().isOk());

        // 买家无权发货 -> 403
        mockMvc.perform(post("/api/v1/orders/" + orderNo + "/shipment")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"carrier\":\"顺丰速运\",\"trackingNo\":\"SF-FORBIDDEN\"}"))
                .andExpect(status().isForbidden());

        // 买家申请售后退款
        MvcResult refundRes = mockMvc.perform(post("/api/v1/orders/" + orderNo + "/refund")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"临时取消出行计划，申请退款\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();
        String refundNo = readData(refundRes).get("refundNo").asText();

        // 商家同意退款 -> 订单变为 REFUNDED 且库存回补
        mockMvc.perform(post("/api/v1/admin/refunds/" + refundNo + "/decision")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"APPROVE\",\"remark\":\"同意原路退款\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(get("/api/v1/orders/" + orderNo)
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REFUNDED"));

        int stockAfterRefund = readData(mockMvc.perform(get("/api/v1/products/3"))
                .andExpect(status().isOk()).andReturn()).get("stock").asInt();
        assertEquals(stockBefore, stockAfterRefund);
    }

    @Test
    void testFullOrderFulfillmentAndReviewLifecycle() throws Exception {
        String buyerToken = loginAndGetToken("shiguang_demo", "123456");
        String merchantToken = loginAndGetToken("merchant_chen", "123456");

        // 1. 清空购物车并加购商品 2（山野玻璃水杯，单价 4500 分）
        mockMvc.perform(delete("/api/v1/cart").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk());
        MvcResult cartRes = mockMvc.perform(put("/api/v1/cart/items/2")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andExpect(status().isOk())
                .andReturn();
        int cartVersion = readData(cartRes).get("version").asInt();

        // 2. 创建订单（验证 Controller -> Service -> Mapper -> DB 写入与幂等控制）
        MvcResult orderRes = mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + buyerToken)
                        .header("Idempotency-Key", "it-fulfill-order-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "cartVersion", cartVersion,
                                "expectedPayableFen", 4500,
                                "shipping", Map.of(
                                        "recipient", "林翔宇",
                                        "phone", "13800000001",
                                        "address", "河南省濮阳市华龙区河南大学濮阳工学院"
                                )
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING_PAYMENT"))
                .andReturn();
        String orderNo = readData(orderRes).get("orderNo").asText();

        // 3. 发起支付并模拟第三方支付成功回调
        MvcResult payRes = mockMvc.perform(post("/api/v1/orders/" + orderNo + "/payments")
                        .header("Authorization", "Bearer " + buyerToken)
                        .header("Idempotency-Key", "it-fulfill-pay-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\":\"ALIPAY\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String paymentNo = readData(payRes).get("paymentNo").asText();

        mockMvc.perform(post("/api/v1/payment-notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "paymentNo", paymentNo,
                                "providerTxnId", "ALI-IT-FULFILL-001",
                                "result", "SUCCESS",
                                "amountFen", 4500
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("PAID"));

        // 4. 商家登记物流发货
        mockMvc.perform(post("/api/v1/orders/" + orderNo + "/shipment")
                        .header("Authorization", "Bearer " + merchantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"carrier\":\"顺丰速运\",\"trackingNo\":\"SF202612240088\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SHIPPED"));

        // 5. 买家确认收货
        mockMvc.perform(post("/api/v1/orders/" + orderNo + "/receipt")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // 6. 买家发表商品评价并校验入库结果
        mockMvc.perform(post("/api/v1/reviews")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "orderNo", orderNo,
                                "productId", 2,
                                "rating", 5,
                                "content", "杯身通透质感很好，发货也很快！"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.rating").value(5));

        mockMvc.perform(get("/api/v1/reviews").param("productId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.content == '杯身通透质感很好，发货也很快！')]").isNotEmpty());
    }

    @Test
    void testKnife4jApiDocsAvailable() throws Exception {
        mockMvc.perform(get("/doc.html"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.urls[0].url").exists());

        MvcResult docsRes = mockMvc.perform(get("/v3/api-docs/default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").exists())
                .andExpect(jsonPath("$.info.title").value("饷店（拾光好物）微型电商系统 API 文档"))
                .andReturn();
        JsonNode root = objectMapper.readTree(docsRes.getResponse().getContentAsString());
        assertNotNull(root.get("paths").get("/api/v1/auth/login"));
        assertNotNull(root.get("paths").get("/api/v1/products"));
        assertNotNull(root.get("paths").get("/api/v1/orders"));
    }

    private JsonNode readData(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        assertNotNull(root.get("data"));
        return root.get("data");
    }
}
