package com.example.ecommerce.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 课程演示商品图（Pexels/Unsplash 语义匹配图，已落地到 frontend/public/demo）。
 */
final class DemoCatalogImages {

    static final String CAT_ELECTRONICS = "/demo/categories/electronics.jpg";
    static final String CAT_CLOTHING = "/demo/categories/clothing.jpg";
    static final String CAT_HOME = "/demo/categories/home.jpg";
    static final String CAT_BEAUTY = "/demo/categories/beauty.jpg";
    static final String CAT_BOOKS = "/demo/categories/books.jpg";
    static final String CAT_FOOD = "/demo/categories/food.jpg";

    private DemoCatalogImages() {
    }

    static List<String> earbuds() {
        return Arrays.asList(
                "/demo/products/earbuds-1.jpg",
                "/demo/products/earbuds-2.jpg"
        );
    }

    static List<String> keyboard() {
        return Arrays.asList(
                "/demo/products/keyboard-1.jpg",
                "/demo/products/keyboard-2.jpg"
        );
    }

    static List<String> smartwatch() {
        return Arrays.asList(
                "/demo/products/smartwatch-1.jpg",
                "/demo/products/smartwatch-2.jpg",
                "/demo/products/smartwatch-3.jpg"
        );
    }

    static List<String> sneakers() {
        return Arrays.asList(
                "/demo/products/sneakers-1.jpg",
                "/demo/products/sneakers-2.jpg"
        );
    }

    static List<String> tshirt() {
        return Arrays.asList(
                "/demo/products/tshirt-1.jpg",
                "/demo/products/tshirt-2.jpg"
        );
    }

    static List<String> backpack() {
        return Arrays.asList(
                "/demo/products/backpack-1.jpg",
                "/demo/products/backpack-2.jpg"
        );
    }

    static List<String> lamp() {
        return Arrays.asList(
                "/demo/products/lamp-1.jpg",
                "/demo/products/lamp-2.jpg"
        );
    }

    static List<String> thermos() {
        return Arrays.asList(
                "/demo/products/thermos-1.jpg",
                "/demo/products/thermos-2.jpg"
        );
    }

    static List<String> sofa() {
        return Arrays.asList(
                "/demo/products/sofa-1.jpg",
                "/demo/products/sofa-2.jpg",
                "/demo/products/sofa-3.jpg"
        );
    }

    static List<String> cream() {
        return Arrays.asList(
                "/demo/products/cream-1.jpg",
                "/demo/products/cream-2.jpg"
        );
    }

    static List<String> lipstick() {
        return Arrays.asList(
                "/demo/products/lipstick-1.jpg",
                "/demo/products/lipstick-2.jpg"
        );
    }

    static List<String> cleanser() {
        return Arrays.asList(
                "/demo/products/cleanser-1.jpg",
                "/demo/products/cleanser-2.jpg"
        );
    }

    static List<String> javaBook() {
        return Arrays.asList(
                "/demo/products/java-book-1.jpg",
                "/demo/products/java-book-2.jpg"
        );
    }

    static List<String> englishBook() {
        return Arrays.asList(
                "/demo/products/english-book-1.jpg",
                "/demo/products/english-book-2.jpg"
        );
    }

    static List<String> pens() {
        return Arrays.asList(
                "/demo/products/pens-1.jpg",
                "/demo/products/pens-2.jpg"
        );
    }

    static List<String> nuts() {
        return Arrays.asList(
                "/demo/products/nuts-1.jpg",
                "/demo/products/nuts-2.jpg"
        );
    }

    static List<String> coffee() {
        return Arrays.asList(
                "/demo/products/coffee-1.jpg",
                "/demo/products/coffee-2.jpg"
        );
    }

    static List<String> oats() {
        return Arrays.asList(
                "/demo/products/oats-1.jpg",
                "/demo/products/oats-2.jpg"
        );
    }

    static List<String> placeholder() {
        return Collections.singletonList("/demo/placeholder-product.jpg");
    }
}
