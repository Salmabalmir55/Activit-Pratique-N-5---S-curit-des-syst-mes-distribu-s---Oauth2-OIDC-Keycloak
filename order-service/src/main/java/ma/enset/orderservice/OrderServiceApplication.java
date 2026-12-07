package ma.enset.orderservice;

import ma.enset.orderservice.entities.Order;
import ma.enset.orderservice.entities.OrderState;
import ma.enset.orderservice.entities.ProductItem;
import ma.enset.orderservice.repository.OrderRepository;
import ma.enset.orderservice.repository.ProductItemRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import java.util.UUID;

@SpringBootApplication
@EnableFeignClients
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }

    /** Cinq commandes de test, chacune avec les trois produits de l'inventaire (P01, P02, P03). */
    @Bean
    CommandLineRunner commandLineRunner(OrderRepository orderRepository, ProductItemRepository productItemRepository) {
        return args -> {
            List<String> productIds = List.of("P01", "P02", "P03");
            Random random = new Random();
            for (int i = 0; i < 5; i++) {
                Order order = Order.builder()
                        .id(UUID.randomUUID().toString())
                        .date(LocalDate.now())
                        .state(OrderState.PENDING)
                        .build();
                Order savedOrder = orderRepository.save(order);
                productIds.forEach(productId -> {
                    ProductItem productItem = ProductItem.builder()
                            .productId(productId)
                            .quantity(1 + random.nextInt(20))
                            .price(Math.round((100 + Math.random() * 6000) * 100) / 100.0)
                            .order(savedOrder)
                            .build();
                    productItemRepository.save(productItem);
                });
            }
        };
    }
}
