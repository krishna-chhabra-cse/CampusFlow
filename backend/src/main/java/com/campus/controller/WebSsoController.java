package com.campus.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Controller to reliably serve Google SSO page across all URL variations:
 * /google-sso.html, /google_sso.html, /google-sso, /google, /sso
 * Prevents any 404 Not Found errors regardless of browser typing or hyphens/underscores.
 */
@RestController
public class WebSsoController {

    @GetMapping(value = {
            "/google-sso.html",
            "/google_sso.html",
            "/google sso.html",
            "/google%20sso.html",
            "/google-sso",
            "/google_sso",
            "/google",
            "/sso"
    }, produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> getGoogleSsoPage(@RequestParam(name = "session", required = false) String session) {
        try {
            ClassPathResource resource = new ClassPathResource("static/google-sso.html");
            try (InputStream is = resource.getInputStream()) {
                String html = StreamUtils.copyToString(is, StandardCharsets.UTF_8);
                return ResponseEntity.ok(html);
            }
        } catch (Exception e) {
            return ResponseEntity.status(500).body("<h1>Error loading SSO page: " + e.getMessage() + "</h1>");
        }
    }
}
