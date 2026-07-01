package com.example.devify_backend.mail.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.devify_backend.mail.service.MailService;


@RestController
@RequestMapping("/mail")
public class MailController {

    private final MailService mailService;

    public MailController(MailService mailService) {
        this.mailService = mailService;
    }

    @GetMapping("/test")
    public String testMail() {

        mailService.sendVerificationEmail(
                "hemant.sikarwar7300@gmail.com",
                "https://devify.com/verify?token=test123");

        return "Mail Sent Successfully";
    }
}