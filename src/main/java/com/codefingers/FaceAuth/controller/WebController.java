package com.codefingers.FaceAuth.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {

    @GetMapping("/")
    public String index() {
        return "Index";  // Zeigt templates/index-dev.html
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "dashboard";  // Zeigt templates/dashboard.html
    }
}