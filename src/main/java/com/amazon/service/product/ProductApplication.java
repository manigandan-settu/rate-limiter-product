package com.amazon.service.product;

import com.amazon.service.product.model.Product;
import com.amazon.service.product.service.ProductService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DataAccessException;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication
@EnableAspectJAutoProxy(proxyTargetClass = true)
public class ProductApplication {

	public static void main(String[] args) {
		SpringApplication.run(ProductApplication.class, args);
	}

	@Bean
	public ApplicationRunner dataLoader(ProductService service) {
		return args -> {
			try {
				service.deleteAll();
				service.save(new Product("1", "Keyboard", "Mechanical keyboard", 49.99));
				service.save(new Product("2", "Mouse", "Wireless mouse", 29.99));
				service.save(new Product("3", "Monitor", "24-inch monitor", 159.99));
				System.out.println("Sample products loaded into Redis (if available).");
			} catch (DataAccessException ex) {
				System.err.println("Could not load sample products into Redis: " + ex.getMessage());
			}
		};
	}

}
