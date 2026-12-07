package vn.iotstar.controllers;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("activePage", "dashboard");
        return "index";
    }

    @GetMapping("/admin/categories")
    public String categoriesPage(Model model) {
        model.addAttribute("activePage", "categories");
        return "admin/categories";
    }

    @GetMapping("/admin/products")
    public String productsPage(Model model) {
        model.addAttribute("activePage", "products");
        return "admin/products";
    }
}
