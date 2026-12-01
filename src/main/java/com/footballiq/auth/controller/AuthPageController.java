
package com.footballiq.auth.controller;

import com.footballiq.auth.dto.LoginRequest;
import com.footballiq.auth.dto.RegisterRequest;
import com.footballiq.auth.service.AuthService;
import com.footballiq.auth.service.AuthSessionService;
import com.footballiq.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthPageController {

    private final AuthService authService;
    private final AuthSessionService authSessionService;

    public AuthPageController(
            AuthService authService,
            AuthSessionService authSessionService
    ) {
        this.authService = authService;
        this.authSessionService = authSessionService;
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new LoginRequest());
        }
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(
            @Valid @ModelAttribute("form") LoginRequest form,
            BindingResult bindingResult,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            return "auth/login";
        }

        try {
            authSessionService.login(form, request, response);
            return "redirect:/";
        } catch (AuthenticationException exception) {
            model.addAttribute(
                    "errorMessage",
                    "Thông tin đăng nhập không chính xác hoặc tài khoản không thể đăng nhập."
            );
            return "auth/login";
        }
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new RegisterRequest());
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("form") RegisterRequest form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        try {
            authService.register(form);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đăng ký thành công. Hãy đăng nhập để tiếp tục."
            );
            return "redirect:/login";
        } catch (BusinessException exception) {
            model.addAttribute("errorMessage", exception.getMessage());
            return "auth/register";
        }
    }
}
