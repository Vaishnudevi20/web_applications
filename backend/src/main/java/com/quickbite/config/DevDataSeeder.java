package com.quickbite.config;

import com.quickbite.category.Category;
import com.quickbite.category.CategoryRepository;
import com.quickbite.product.Product;
import com.quickbite.product.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.math.BigDecimal;
import java.time.Instant;

@Configuration
@Profile({"dev", "local"})
public class DevDataSeeder {

    @Bean
    CommandLineRunner seedDevData(CategoryRepository categories, ProductRepository products) {
        return args -> {
            if (products.count() > 0) return; // already seeded

            // Create a default category if none
            Category cat = categories.findAll().stream().findFirst().orElseGet(() -> {
                Category c = new Category();
                c.setName("Starters");
                c.setDescription("Quick bites to start your meal");
                c.setActive(true);
                c.setCreatedAt(Instant.now());
                c.setUpdatedAt(Instant.now());
                return categories.save(c);
            });

            // Seed a few products
            Product p1 = new Product();
            p1.setName("Garlic Bread");
            p1.setDescription("Toasted bread with garlic and herbs");
            p1.setPrice(new BigDecimal("3.99"));
            p1.setCategory(cat);
            p1.setImagePath("/images/garlic-bread.jpg");
            p1.setActive(true);
            p1.setStock(100);

            Product p2 = new Product();
            p2.setName("Cheese Fries");
            p2.setDescription("Crispy fries topped with melted cheese");
            p2.setPrice(new BigDecimal("5.49"));
            p2.setCategory(cat);
            p2.setImagePath("/images/cheese-fries.jpg");
            p2.setActive(true);
            p2.setStock(60);

            Product p3 = new Product();
            p3.setName("Bruschetta");
            p3.setDescription("Tomato, basil, olive oil on toasted bread");
            p3.setPrice(new BigDecimal("4.99"));
            p3.setCategory(cat);
            p3.setImagePath("/images/bruschetta.jpg");
            p3.setActive(true);
            p3.setStock(40);

            products.save(p1);
            products.save(p2);
            products.save(p3);
        };
    }
}
