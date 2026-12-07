package ma.enset.orderservice.web;

import ma.enset.orderservice.model.Product;
import ma.enset.orderservice.restclients.InventoryRestClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrdersRestControllersSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private InventoryRestClient inventoryRestClient;

    @Test
    void sansJetonLAccesEstRefuse() throws Exception {
        mockMvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    void unJetonSansLeRoleUserEstRefuse() throws Exception {
        mockMvc.perform(get("/api/orders").with(jwt().authorities(new SimpleGrantedAuthority("ADMIN"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void unUtilisateurVoitLesCommandesAvecLesProduitsDeLInventaire() throws Exception {
        when(inventoryRestClient.findProductById(anyString()))
                .thenReturn(Product.builder().id("P01").name("Computer").price(2300).quantity(5).build());
        mockMvc.perform(get("/api/orders").with(jwt().authorities(new SimpleGrantedAuthority("USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[0].productItems.length()").value(3))
                .andExpect(jsonPath("$[0].productItems[0].product.name").value("Computer"));
    }
}
