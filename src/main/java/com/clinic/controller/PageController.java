package com.clinic.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping({"/", "/index", "/landing-page"})
    public String landingPage() {
        return "forward:/templates/landing-page.html";
    }

    @GetMapping("/doctor")
    public String doctorPortal() {
        return "forward:/templates/doctor.html";
    }

    @GetMapping("/staff")
    public String staffPortal() {
        return "forward:/templates/staff.html";
    }

    @GetMapping("/admin")
    public String adminPortal() {
        return "forward:/templates/admin.html";
    }
}
