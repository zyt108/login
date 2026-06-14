package com.example.ecommerce.config;



import com.example.ecommerce.domain.Category;

import com.example.ecommerce.domain.Merchant;

import com.example.ecommerce.domain.Product;

import com.example.ecommerce.repository.CategoryRepository;

import com.example.ecommerce.repository.MerchantRepository;

import com.example.ecommerce.repository.ProductRepository;

import com.fasterxml.jackson.core.JsonProcessingException;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;



import java.math.BigDecimal;

import java.util.List;



/**

 * 课程演示用商品分类与图片种子数据。

 */

@Slf4j

@Component

@RequiredArgsConstructor

public class DemoCatalogSeeder {



    private final CategoryRepository categoryRepository;

    private final ProductRepository productRepository;

    private final MerchantRepository merchantRepository;

    private final ObjectMapper objectMapper;



    public void seedIfEmpty() {

        if (categoryRepository.count() > 0) {

            return;

        }

        Long merchantId = merchantRepository.findByEmail("merchant@example.com")

                .map(Merchant::getId)

                .orElse(null);



        Category electronics = saveCategory("数码电子", "手机、电脑、耳机及智能配件", "📱", 1,

                DemoCatalogImages.CAT_ELECTRONICS);

        Category clothing = saveCategory("服饰鞋包", "男装、女装、运动鞋与箱包", "👕", 2,

                DemoCatalogImages.CAT_CLOTHING);

        Category home = saveCategory("家居生活", "家纺、厨具、收纳与日用好物", "🏠", 3,

                DemoCatalogImages.CAT_HOME);

        Category beauty = saveCategory("美妆护肤", "护肤、彩妆、香水与个人护理", "💄", 4,

                DemoCatalogImages.CAT_BEAUTY);

        Category books = saveCategory("图书文具", "畅销图书、考试教辅与办公文具", "📚", 5,

                DemoCatalogImages.CAT_BOOKS);

        Category food = saveCategory("食品饮料", "零食、茶饮、生鲜与地方特产", "🍎", 6,

                DemoCatalogImages.CAT_FOOD);



        seedProduct(demo("无线降噪蓝牙耳机", "蓝牙5.3 · 主动降噪 · 续航30小时", "1299.00", 80,

                electronics, DemoCatalogImages.earbuds()), merchantId);

        seedProduct(demo("机械键盘 RGB", "青轴手感 · 全键无冲 · 金属面板", "459.00", 50,

                electronics, DemoCatalogImages.keyboard()), merchantId);

        seedProduct(demo("智能手表 Pro", "心率血氧监测 · NFC支付 · 50米防水", "1899.00", 35,

                electronics, DemoCatalogImages.smartwatch()), merchantId);



        seedProduct(demo("休闲运动鞋", "轻便透气网面 · 缓震中底 · 日常通勤", "199.00", 200,

                clothing, DemoCatalogImages.sneakers()), merchantId);

        seedProduct(demo("纯棉圆领T恤", "100%纯棉 · 多色可选 · 四季百搭", "89.00", 300,

                clothing, DemoCatalogImages.tshirt()), merchantId);

        seedProduct(demo("双肩通勤背包", "15.6寸电脑仓 · 防泼水面料", "168.00", 120,

                clothing, DemoCatalogImages.backpack()), merchantId);



        seedProduct(demo("北欧简约台灯", "三档调光 · 护眼无频闪 · USB供电", "128.00", 90,

                home, DemoCatalogImages.lamp()), merchantId);

        seedProduct(demo("保温杯 500ml", "316不锈钢 · 24小时保温", "79.00", 250,

                home, DemoCatalogImages.thermos()), merchantId);

        seedProduct(demo("懒人沙发", "高密度海绵 · 可拆洗外套 · 多色", "399.00", 40,

                home, DemoCatalogImages.sofa()), merchantId);



        seedProduct(demo("保湿修护面霜", "玻尿酸配方 · 敏感肌适用", "158.00", 150,

                beauty, DemoCatalogImages.cream()), merchantId);

        seedProduct(demo("哑光唇釉套装", "三支礼盒装 · 持久显色", "99.00", 180,

                beauty, DemoCatalogImages.lipstick()), merchantId);

        seedProduct(demo("氨基酸洁面乳", "温和清洁 · 洗后不紧绷", "68.00", 220,

                beauty, DemoCatalogImages.cleanser()), merchantId);



        seedProduct(demo("Java 编程思想", "经典入门教材 · 第4版", "108.00", 60,

                books, DemoCatalogImages.javaBook()), merchantId);

        seedProduct(demo("考研英语词汇", "高频词根记忆法 · 配套音频", "45.00", 100,

                books, DemoCatalogImages.englishBook()), merchantId);

        seedProduct(demo("中性笔 12支装", "0.5mm子弹头 · 顺滑不断墨", "18.00", 500,

                books, DemoCatalogImages.pens()), merchantId);



        seedProduct(demo("每日坚果礼盒", "7种坚果搭配 · 独立小包装", "69.00", 200,

                food, DemoCatalogImages.nuts()), merchantId);

        seedProduct(demo("挂耳咖啡 10包", "中度烘焙 · 花香果酸", "39.00", 300,

                food, DemoCatalogImages.coffee()), merchantId);

        seedProduct(demo("有机燕麦片", "无蔗糖添加 · 即食冲泡", "32.00", 280,

                food, DemoCatalogImages.oats()), merchantId);



        log.info("Seeded demo catalog: 6 categories, 18 products with matched product images");

    }



    private Category saveCategory(String name, String description, String icon, int sortOrder, String coverImage) {

        return categoryRepository.save(Category.builder()

                .name(name)

                .description(description)

                .icon(icon)

                .sortOrder(sortOrder)

                .coverImage(coverImage)

                .build());

    }



    private DemoProduct demo(String name, String description, String price, int stock,

                             Category category, List<String> imageUrls) {

        return new DemoProduct(name, description, price, stock, category, imageUrls);

    }



    private void seedProduct(DemoProduct item, Long merchantId) {

        productRepository.save(Product.builder()

                .name(item.getName())

                .description(item.getDescription())

                .price(new BigDecimal(item.getPrice()))

                .stock(item.getStock())

                .categoryId(item.getCategory().getId())

                .merchantId(merchantId)

                .images(toImagesJson(item.getImageUrls()))

                .build());

    }



    private static final class DemoProduct {

        private final String name;

        private final String description;

        private final String price;

        private final int stock;

        private final Category category;

        private final List<String> imageUrls;



        private DemoProduct(String name, String description, String price, int stock,

                            Category category, List<String> imageUrls) {

            this.name = name;

            this.description = description;

            this.price = price;

            this.stock = stock;

            this.category = category;

            this.imageUrls = imageUrls;

        }



        private String getName() {

            return name;

        }



        private String getDescription() {

            return description;

        }



        private String getPrice() {

            return price;

        }



        private int getStock() {

            return stock;

        }



        private Category getCategory() {

            return category;

        }



        private List<String> getImageUrls() {

            return imageUrls;

        }

    }



    private String toImagesJson(List<String> urls) {

        try {

            return objectMapper.writeValueAsString(urls);

        }

        catch (JsonProcessingException e) {

            throw new IllegalStateException("Failed to serialize product images", e);

        }

    }

}


