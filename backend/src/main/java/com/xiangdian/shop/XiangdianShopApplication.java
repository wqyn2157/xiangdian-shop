package com.xiangdian.shop;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.xiangdian.shop.mapper")
public class XiangdianShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(XiangdianShopApplication.class, args);
    }
}
