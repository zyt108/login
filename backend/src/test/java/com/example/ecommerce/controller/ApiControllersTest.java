package com.example.ecommerce.controller;

import com.example.ecommerce.dto.response.BannerDTO;
import com.example.ecommerce.dto.response.CartDTO;
import com.example.ecommerce.dto.response.CategoryDTO;
import com.example.ecommerce.dto.response.CouponDTO;
import com.example.ecommerce.dto.response.LogisticsDTO;
import com.example.ecommerce.dto.response.LogisticsTraceDTO;
import com.example.ecommerce.dto.response.MerchantDTO;
import com.example.ecommerce.dto.response.OrderDTO;
import com.example.ecommerce.dto.response.ProductDTO;
import com.example.ecommerce.exception.GlobalExceptionHandler;
import com.example.ecommerce.service.AfterSaleService;
import com.example.ecommerce.service.AddressService;
import com.example.ecommerce.service.BannerService;
import com.example.ecommerce.service.CartService;
import com.example.ecommerce.service.CategoryService;
import com.example.ecommerce.service.CouponService;
import com.example.ecommerce.service.JwtService;
import com.example.ecommerce.service.MerchantService;
import com.example.ecommerce.service.OrderExportService;
import com.example.ecommerce.service.OrderService;
import com.example.ecommerce.service.PaymentService;
import com.example.ecommerce.service.ProductService;
import com.example.ecommerce.service.ReviewService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        ProductController.class,
        CategoryController.class,
        CartController.class,
        OrderController.class,
        BannerController.class,
        CouponController.class,
        AddressController.class,
        ReviewController.class,
        AfterSaleController.class,
        MerchantController.class
})
@Import(GlobalExceptionHandler.class)
@AutoConfigureMockMvc(addFilters = false)
class ApiControllersTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    @MockBean
    private CategoryService categoryService;

    @MockBean
    private CartService cartService;

    @MockBean
    private OrderService orderService;

    @MockBean
    private OrderExportService orderExportService;

    @MockBean
    private PaymentService paymentService;

    @MockBean
    private BannerService bannerService;

    @MockBean
    private CouponService couponService;

    @MockBean
    private AddressService addressService;

    @MockBean
    private ReviewService reviewService;

    @MockBean
    private AfterSaleService afterSaleService;

    @MockBean
    private MerchantService merchantService;

    @MockBean
    private JwtService jwtService;

    private UsernamePasswordAuthenticationToken auth() {
        return new UsernamePasswordAuthenticationToken(1L, null, Collections.emptyList());
    }

    @Test
    void getProducts_shouldReturn200() throws Exception {
        when(productService.getProducts(eq(null), any())).thenReturn(new PageImpl<>(
                Collections.singletonList(ProductDTO.builder().id(1L).name("耳机").build())));

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name").value("耳机"));
    }

    @Test
    void getCategories_shouldReturn200() throws Exception {
        when(categoryService.getAllCategories()).thenReturn(
                Collections.singletonList(CategoryDTO.builder().id(1L).name("数码").build()));

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("数码"));
    }

    @Test
    void getCart_shouldReturn200() throws Exception {
        when(cartService.getCart(1L)).thenReturn(CartDTO.builder().userId(1L).build());

        mockMvc.perform(get("/api/v1/cart").principal(auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(1));
    }

    @Test
    void getOrders_shouldReturn200() throws Exception {
        when(orderService.getOrders(eq(1L), eq(null), any())).thenReturn(new PageImpl<>(
                Collections.singletonList(OrderDTO.builder().id("ORD001").status("PENDING").build())));

        mockMvc.perform(get("/api/v1/orders").principal(auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value("ORD001"));
    }

    @Test
    void getBanners_shouldReturn200() throws Exception {
        when(bannerService.getActiveBanners()).thenReturn(
                Collections.singletonList(BannerDTO.builder().id(1L).title("活动").build()));

        mockMvc.perform(get("/api/v1/banners"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("活动"));
    }

    @Test
    void getCoupons_shouldReturn200() throws Exception {
        when(couponService.getCoupons(any())).thenReturn(new PageImpl<>(
                Collections.singletonList(CouponDTO.builder().id(1L).name("满减券").build())));

        mockMvc.perform(get("/api/v1/coupons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name").value("满减券"));
    }

    @Test
    void getAddresses_shouldReturn200() throws Exception {
        when(addressService.getAddresses(1L)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/v1/addresses").principal(auth()))
                .andExpect(status().isOk());
    }

    @Test
    void getProductReviews_shouldReturn200() throws Exception {
        when(reviewService.getProductReviews(eq(1L), any())).thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/api/v1/reviews/product/1"))
                .andExpect(status().isOk());
    }

    @Test
    void getAfterSales_shouldReturn200() throws Exception {
        when(afterSaleService.getUserAfterSales(eq(1L), any())).thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/api/v1/after-sales/user").principal(auth()))
                .andExpect(status().isOk());
    }

    @Test
    void getMerchantsAdmin_shouldReturn200() throws Exception {
        when(merchantService.getMerchants(eq(null), any())).thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/api/v1/merchants/admin"))
                .andExpect(status().isOk());
    }

    @Test
    void searchProducts_shouldReturn200() throws Exception {
        when(productService.searchProducts(eq("耳机"), any())).thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/api/v1/products/search").param("keyword", "耳机"))
                .andExpect(status().isOk());
    }

    @Test
    void getAdminOrders_shouldReturn200() throws Exception {
        when(orderService.getAdminOrders(eq(null), any())).thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/api/v1/orders/admin"))
                .andExpect(status().isOk());
    }

    @Test
    void getAvailableCoupons_shouldReturn200() throws Exception {
        when(couponService.getAvailableCoupons()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/v1/coupons/available").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void getProductById_shouldReturn200() throws Exception {
        when(productService.getProductById(1L)).thenReturn(ProductDTO.builder().id(1L).name("耳机").build());

        mockMvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("耳机"));
    }

    @Test
    void getCategoryById_shouldReturn200() throws Exception {
        when(categoryService.getCategoryById(1L)).thenReturn(CategoryDTO.builder().id(1L).name("数码").build());

        mockMvc.perform(get("/api/v1/categories/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("数码"));
    }

    @Test
    void getMerchantMe_shouldReturn200() throws Exception {
        when(merchantService.getCurrentMerchant(1L)).thenReturn(
                MerchantDTO.builder().id(1L).name("测试店").build());

        mockMvc.perform(get("/api/v1/merchants/me").principal(auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("测试店"));
    }

    @Test
    void getMerchantProducts_shouldReturn200() throws Exception {
        when(productService.getProductsByMerchant(eq(1L), any())).thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/api/v1/merchants/products").principal(auth()))
                .andExpect(status().isOk());
    }

    @Test
    void getMerchantOrders_shouldReturn200() throws Exception {
        when(orderService.getMerchantOrders(eq(1L), eq(null), any())).thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/api/v1/merchants/orders").principal(auth()))
                .andExpect(status().isOk());
    }

    @Test
    void exportMerchantOrders_shouldReturnCsv() throws Exception {
        when(orderExportService.exportMerchantOrders(eq(1L), eq(null)))
                .thenReturn("订单号,用户ID\nORD001,1\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        mockMvc.perform(get("/api/v1/merchants/orders/export").principal(auth()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ORD001")));
    }

    @Test
    void exportAdminOrders_shouldReturnCsv() throws Exception {
        when(orderExportService.exportAdminOrders(null))
                .thenReturn("订单号,用户ID\nORD001,1\n".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        mockMvc.perform(get("/api/v1/orders/admin/export"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ORD001")));
    }

    @Test
    void getAdminAfterSales_shouldReturn200() throws Exception {
        when(afterSaleService.getAfterSalesByStatus(eq(null), any())).thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/api/v1/after-sales/admin"))
                .andExpect(status().isOk());
    }

    @Test
    void getUserReviews_shouldReturn200() throws Exception {
        when(reviewService.getUserReviews(eq(1L), any())).thenReturn(new PageImpl<>(Collections.emptyList()));

        mockMvc.perform(get("/api/v1/reviews/user").principal(auth()))
                .andExpect(status().isOk());
    }

    @Test
    void getAllBanners_shouldReturn200() throws Exception {
        when(bannerService.getAllBanners()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/v1/banners").param("all", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void getOrderById_shouldReturn200() throws Exception {
        when(orderService.getOrderById(1L, "ORD001"))
                .thenReturn(OrderDTO.builder().id("ORD001").status("PENDING").build());

        mockMvc.perform(get("/api/v1/orders/ORD001").principal(auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("ORD001"));
    }

    @Test
    void getAdminOrderById_shouldReturn200() throws Exception {
        when(orderService.getAdminOrderById("ORD002"))
                .thenReturn(OrderDTO.builder().id("ORD002").status("PAID").build());

        mockMvc.perform(get("/api/v1/orders/admin/ORD002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAID"));
    }

    @Test
    void getLogistics_shouldReturn200() throws Exception {
        when(orderService.getLogistics(1L, "ORD003", false))
                .thenReturn(LogisticsDTO.builder()
                        .orderId("ORD003")
                        .trackingNo("SF1234567890")
                        .carrier("顺丰速运")
                        .status("运输中")
                        .traces(Collections.singletonList(
                                LogisticsTraceDTO.builder()
                                        .location("转运中心")
                                        .description("快件已到达转运中心")
                                        .build()))
                        .build());

        mockMvc.perform(get("/api/v1/orders/ORD003/logistics").principal(auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trackingNo").value("SF1234567890"));
    }

    @Test
    void getAdminLogistics_shouldReturn200() throws Exception {
        when(orderService.getLogistics(null, "ORD004", true))
                .thenReturn(LogisticsDTO.builder()
                        .orderId("ORD004")
                        .trackingNo("YT9876543210")
                        .carrier("默认快递")
                        .status("已签收")
                        .traces(Collections.emptyList())
                        .build());

        mockMvc.perform(get("/api/v1/orders/admin/ORD004/logistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("已签收"));
    }

    @Test
    void getDefaultAddress_shouldReturn200() throws Exception {
        when(addressService.getDefaultAddress(1L)).thenReturn(null);

        mockMvc.perform(get("/api/v1/addresses/default").principal(auth()))
                .andExpect(status().isOk());
    }

    @Test
    void getCouponById_shouldReturn200() throws Exception {
        when(couponService.getCoupon(1L)).thenReturn(CouponDTO.builder().id(1L).name("满减券").build());

        mockMvc.perform(get("/api/v1/coupons/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("满减券"));
    }

    @Test
    void getBannerById_shouldReturn200() throws Exception {
        when(bannerService.getBanner(1L)).thenReturn(BannerDTO.builder().id(1L).title("活动").build());

        mockMvc.perform(get("/api/v1/banners/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("活动"));
    }
}
