package com.growthon.global.test;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {
    @GetMapping
    public String test() {
        System.out.println("API 호출 성공!");

        return "GDG 백엔드 화이팅 <>";
    }
}
