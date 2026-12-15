package com.demo.upimesh.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
public class DashboardController {
    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String dashboard() throws IOException {
        return new String(new ClassPathResource("templates/dashboard.html")
                .getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }
}