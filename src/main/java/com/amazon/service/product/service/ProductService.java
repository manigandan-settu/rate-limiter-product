package com.amazon.service.product.service;

import com.amazon.service.product.model.Product;
import com.amazon.service.product.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public List<Product> findAll() {
        List<Product> list = new ArrayList<>();
        repository.findAll().forEach(list::add);
        return list;
    }

    public void deleteAll() {
        repository.deleteAll();
    }

    public Optional<Product> findById(String id) {
        return repository.findById(id);
    }

    public Product save(Product p) {
        return repository.save(p);
    }
}

