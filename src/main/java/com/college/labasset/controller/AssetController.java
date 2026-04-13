package com.college.labasset.controller;

import com.college.labasset.model.User;
import com.college.labasset.repository.UserRepository;
import com.college.labasset.service.AssetService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@Controller
@RequestMapping("/assets")
public class AssetController {

    private final AssetService assetService;
    private final UserRepository userRepository;

    public AssetController(AssetService assetService,
                           UserRepository userRepository) {
        this.assetService = assetService;
        this.userRepository = userRepository;
    }

    // Transfer asset between labs
    @PostMapping("/move")
    public String moveAsset(@RequestParam Long assetId,
                            @RequestParam Long toLabId,
                            Principal principal) {

        User user = userRepository.findByUsername(principal.getName());

        assetService.transferAsset(assetId, toLabId, user);

        return "redirect:/assistant/dashboard";
    }
}