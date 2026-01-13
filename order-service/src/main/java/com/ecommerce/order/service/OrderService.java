package com.ecommerce.order.service;

import com.ecommerce.order.dto.OrderRequest;
import com.ecommerce.order.dto.Product;
import com.ecommerce.order.model.Order;
import com.ecommerce.order.model.OrderStatus;
import com.ecommerce.order.repository.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class OrderService {
    
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private RestTemplate restTemplate;
    
    private static final String PRODUCT_SERVICE_URL = "http://product-service:8081/api/products";
    
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }
    
    public Optional<Order> getOrderById(Long id) {
        return orderRepository.findById(id);
    }
    
    public List<Order> getOrdersByEmail(String email) {
        return orderRepository.findByCustomerEmail(email);
    }
    
    public List<Order> getOrdersByStatus(OrderStatus status) {
        return orderRepository.findByStatus(status);
    }
    
    public Order createOrder(OrderRequest orderRequest) {
        // Fetch product details from Product Service
        String url = PRODUCT_SERVICE_URL + "/" + orderRequest.getProductId();
        Product product = restTemplate.getForObject(url, Product.class);
        
        if (product == null) {
            throw new RuntimeException("Product not found");
        }
        
        if (product.getStock() < orderRequest.getQuantity()) {
            throw new RuntimeException("Insufficient stock");
        }
        
        // Create order
        Order order = new Order();
        order.setProductId(orderRequest.getProductId());
        order.setCustomerName(orderRequest.getCustomerName());
        order.setCustomerEmail(orderRequest.getCustomerEmail());
        order.setQuantity(orderRequest.getQuantity());
        order.setTotalPrice(product.getPrice().multiply(BigDecimal.valueOf(orderRequest.getQuantity())));
        order.setStatus(OrderStatus.PENDING);
        
        Order savedOrder = orderRepository.save(order);
        
        // Update product stock
        try {
            String stockUrl = PRODUCT_SERVICE_URL + "/" + orderRequest.getProductId() + 
                             "/stock?quantity=" + orderRequest.getQuantity();
            restTemplate.put(stockUrl, null);
        } catch (Exception e) {
            // Rollback order if stock update fails
            orderRepository.delete(savedOrder);
            throw new RuntimeException("Failed to update product stock");
        }
        
        return savedOrder;
    }
    
    public Order updateOrderStatus(Long id, OrderStatus status) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found with id: " + id));
        
        order.setStatus(status);
        return orderRepository.save(order);
    }
    
    public void cancelOrder(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found with id: " + id));
        
        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);
    }
}