package com.careconnect.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class FrontendController {
    @GetMapping({"/login", "/register", "/dashboard", "/doctors", "/book/{id}",
        "/reschedule/{id}", "/appointments", "/patients", "/departments",
        "/availability", "/profile"})
    public String page() {
        return "forward:/index.html";
    }
}
