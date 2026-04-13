package com.college.labasset.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/redirect")
    public String redirect(Authentication auth) {

        if (auth == null || auth.getAuthorities().isEmpty()) {
            return "redirect:/login?error";
        }

        String role = auth.getAuthorities()
                .iterator()
                .next()
                .getAuthority();

        if ("ROLE_ADMIN".equals(role)) {
            return "redirect:/admin/dashboard";
        } else if ("ROLE_ASSISTANT".equals(role)) {
            return "redirect:/assistant/dashboard";
        }

        // fallback if role is unknown
        return "redirect:/login?error";
    }
}