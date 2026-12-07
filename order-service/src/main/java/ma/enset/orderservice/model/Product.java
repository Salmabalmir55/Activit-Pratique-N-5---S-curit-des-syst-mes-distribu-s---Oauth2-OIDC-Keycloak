package ma.enset.orderservice.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Représentation d'un produit du micro-service Inventory, telle que reçue par OpenFeign. */
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class Product {
    private String id;
    private String name;
    private double price;
    private int quantity;
}
