package com.expensetracker.config;

import com.expensetracker.entity.Category;
import com.expensetracker.entity.Role;
import com.expensetracker.entity.User;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seed(UserRepository userRepository,
                           CategoryRepository categoryRepository,
                           PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.count() > 0) {
                return;
            }

            User admin = new User();
            admin.setEmail("admin@expense.com");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setName("Admin");
            admin.setLastName("User");
            admin.setRole(Role.ADMIN);
            admin.setPhone("+639170000001");
            userRepository.save(admin);

            User demo = new User();
            demo.setEmail("user@expense.com");
            demo.setPassword(passwordEncoder.encode("user123"));
            demo.setName("Demo");
            demo.setLastName("User");
            demo.setRole(Role.USER);
            demo.setPhone("+639170000002");
            userRepository.save(demo);

            List<String> defaultCategories = Arrays.asList(
                    "Food", "Transport", "Bills", "Shopping", "Health", "Entertainment", "Other");
            for (String name : defaultCategories) {
                Category c = new Category();
                c.setName(name);
                c.setUserId(null);
                categoryRepository.save(c);
            }

        };
    }
}
