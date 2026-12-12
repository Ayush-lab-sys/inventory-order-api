package com.ayush.inventory;

import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository repo;

    public ProductService(ProductRepository repo) {
        this.repo = repo;
    }

    public List<Product> getAll() {
        return repo.findAll();
    }

    public Product getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id " + id));
    }

    public Product create(Product product) {
        if (repo.existsBySku(product.getSku())) {
            throw new DuplicateResourceException("SKU already exists: " + product.getSku());
        }
        return repo.save(product);
    }

    public Product update(Long id, Product updated) {
        Product existing = getById(id);

        boolean skuChanged = !existing.getSku().equals(updated.getSku());
        if (skuChanged && repo.existsBySku(updated.getSku())) {
            throw new DuplicateResourceException("SKU already exists: " + updated.getSku());
        }

        existing.setName(updated.getName());
        existing.setSku(updated.getSku());
        existing.setPrice(updated.getPrice());
        existing.setQuantity(updated.getQuantity());
        return repo.save(existing);
    }

    public void delete(Long id) {
        Product existing = getById(id);
        repo.delete(existing);
    }
}