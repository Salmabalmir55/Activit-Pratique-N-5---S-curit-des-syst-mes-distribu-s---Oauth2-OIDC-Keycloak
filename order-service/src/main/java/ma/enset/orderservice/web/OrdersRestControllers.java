package ma.enset.orderservice.web;

import ma.enset.orderservice.entities.Order;
import ma.enset.orderservice.repository.OrderRepository;
import ma.enset.orderservice.restclients.InventoryRestClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OrdersRestControllers {

    private final OrderRepository orderRepository;
    private final InventoryRestClient inventoryRestClient;

    public OrdersRestControllers(OrderRepository orderRepository, InventoryRestClient inventoryRestClient) {
        this.orderRepository = orderRepository;
        this.inventoryRestClient = inventoryRestClient;
    }

    /** Toutes les commandes, chaque ligne étant enrichie avec le produit lu dans le micro-service Inventory. */
    @GetMapping("/orders")
    @PreAuthorize("hasAuthority('USER')")
    @Transactional(readOnly = true)
    public List<Order> findAllOrders() {
        List<Order> allOrders = orderRepository.findAll();
        allOrders.forEach(this::loadProducts);
        return allOrders;
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("hasAuthority('USER')")
    @Transactional(readOnly = true)
    public Order findOrderById(@PathVariable String id) {
        Order order = orderRepository.findById(id).orElseThrow();
        loadProducts(order);
        return order;
    }

    private void loadProducts(Order order) {
        order.getProductItems().forEach(productItem ->
                productItem.setProduct(inventoryRestClient.findProductById(productItem.getProductId())));
    }
}
