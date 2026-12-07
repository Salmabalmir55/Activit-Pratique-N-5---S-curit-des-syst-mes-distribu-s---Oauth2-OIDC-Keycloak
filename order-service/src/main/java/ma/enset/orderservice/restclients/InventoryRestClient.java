package ma.enset.orderservice.restclients;

import ma.enset.orderservice.model.Product;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/** Client OpenFeign du micro-service Inventory (communication synchrone entre micro-services). */
@FeignClient(name = "inventory-service", url = "http://localhost:8087")
public interface InventoryRestClient {

    @GetMapping("/api/products")
    List<Product> getAllProducts();

    @GetMapping("/api/products/{id}")
    Product findProductById(@PathVariable String id);
}
