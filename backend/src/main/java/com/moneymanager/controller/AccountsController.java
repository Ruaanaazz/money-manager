package com.moneymanager.controller;

import static com.moneymanager.dto.Models.*;
import com.moneymanager.service.Identity;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class AccountsController {
    private final Identity identity;
    public AccountsController(Identity identity) { this.identity = identity; }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Registration register(@Valid @RequestBody Register input) { return identity.register(input); }

    @PostMapping("/auth/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void activate(@Valid @RequestBody Activate input) { identity.activate(input); }

    @PostMapping("/auth/login")
    Session login(@Valid @RequestBody Login input) { return identity.login(input); }

    @GetMapping("/profile")
    Profile profile(@AuthenticationPrincipal Jwt jwt) { return identity.profile(owner(jwt)); }

    @PutMapping("/profile")
    Profile update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProfileUpdate input) {
        return identity.update(owner(jwt), input);
    }

    @PostMapping(path = "/profile/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Profile avatar(@AuthenticationPrincipal Jwt jwt, @RequestPart MultipartFile file) {
        return identity.upload(owner(jwt), file);
    }

    static long owner(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }
}
