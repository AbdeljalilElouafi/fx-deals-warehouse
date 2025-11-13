package com.fxdealswarehouse.fxdealswarehouse;

import com.fxdealswarehouse.FxDealsWarehouseApplication;
import org.springframework.boot.SpringApplication;

public class TestFxDealsWarehouseApplication {

    public static void main(String[] args) {
        SpringApplication.from(FxDealsWarehouseApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
