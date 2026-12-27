package com.fci.art.controller;

import com.fci.common.api.ApiResult;
import com.fci.common.exception.BizException;
import com.fci.common.exception.ErrorCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 商品域扩展接口：果品分级标准（ART-D01）、商品图册（ART-D05）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "商品-分级标准与图册")
public class ArtExtController {

    private final JdbcTemplate jdbcTemplate;

    @GetMapping("/grade-standards:aggregate")
    @PreAuthorize("hasAuthority('art:product:view')")
    @Operation(summary = "分级标准聚合：按分类/等级汇总规格、重量、糖度、外观合格率与SKU数量")
    public ApiResult<List<Map<String, Object>>> aggregateGradeStandards(@RequestParam(required = false) Long categoryId) {
        String sql = "SELECT g.category_id,g.grade_code,g.grade_name,g.min_weight,g.max_weight,g.min_sugar,"
                + "g.max_sugar,g.appearance_pass_rate,g.price_factor,COUNT(s.id) sku_count,"
                + "MIN(s.tare_weight) min_tare_weight,MAX(s.tare_weight) max_tare_weight "
                + "FROM art_grade_standard g LEFT JOIN art_sku s ON s.grade=g.grade_code AND s.is_deleted=0 "
                + "LEFT JOIN art_product p ON p.id=s.product_id AND p.is_deleted=0 AND p.category_id=g.category_id "
                + "WHERE g.is_deleted=0";
        java.util.List<Object> args = new java.util.ArrayList<>();
        if (categoryId != null) {
            sql += " AND g.category_id=?";
            args.add(categoryId);
        }
        sql += " GROUP BY g.category_id,g.grade_code,g.grade_name,g.min_weight,g.max_weight,g.min_sugar,"
                + "g.max_sugar,g.appearance_pass_rate,g.price_factor ORDER BY g.category_id,g.grade_code";
        return ApiResult.ok(jdbcTemplate.queryForList(sql, args.toArray()));
    }

    @GetMapping("/grade-standards")
    @PreAuthorize("hasAuthority('art:product:view')")
    @Operation(summary = "分级标准查询（按分类）")
    public ApiResult<List<Map<String, Object>>> listGradeStandards(@RequestParam(required = false) Long categoryId) {
        if (categoryId == null) {
            return ApiResult.ok(jdbcTemplate.queryForList(
                    "SELECT * FROM art_grade_standard WHERE is_deleted=0 ORDER BY category_id,grade_code"));
        }
        return ApiResult.ok(jdbcTemplate.queryForList(
                "SELECT * FROM art_grade_standard WHERE category_id=? AND is_deleted=0 ORDER BY grade_code", categoryId));
    }

    @PostMapping("/grade-standards")
    @PreAuthorize("hasAuthority('art:product:manage')")
    @Operation(summary = "新增/修改分级标准（果径/单果重/糖度/外观合格率/等级价系数）")
    public ApiResult<Long> saveGradeStandard(@RequestBody Map<String, Object> body) {
        Long id = asLong(body.get("id"));
        Long categoryId = asLong(body.get("categoryId"));
        String gradeCode = str(body.get("gradeCode"));
        if (categoryId == null || gradeCode == null) {
            throw new BizException(ErrorCode.COMMON_400, "categoryId/gradeCode 必填");
        }
        LocalDateTime now = LocalDateTime.now();
        if (id == null) {
            jdbcTemplate.update("INSERT INTO art_grade_standard(category_id,grade_code,grade_name,min_weight,max_weight,"
                            + "min_sugar,max_sugar,appearance_pass_rate,price_factor,status,create_time,update_time,is_deleted) "
                            + "VALUES(?,?,?,?,?,?,?,?,?,1,?,?,0)",
                    categoryId, gradeCode, str(body.get("gradeName")), asDecimal(body.get("minWeight")),
                    asDecimal(body.get("maxWeight")), asDecimal(body.get("minSugar")), asDecimal(body.get("maxSugar")),
                    asDecimal(body.get("appearancePassRate")), asDecimal(body.get("priceFactor")), now, now);
            id = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        } else {
            jdbcTemplate.update("UPDATE art_grade_standard SET category_id=?,grade_code=?,grade_name=?,min_weight=?,"
                            + "max_weight=?,min_sugar=?,max_sugar=?,appearance_pass_rate=?,price_factor=?,update_time=? "
                            + "WHERE id=?",
                    categoryId, gradeCode, str(body.get("gradeName")), asDecimal(body.get("minWeight")),
                    asDecimal(body.get("maxWeight")), asDecimal(body.get("minSugar")), asDecimal(body.get("maxSugar")),
                    asDecimal(body.get("appearancePassRate")), asDecimal(body.get("priceFactor")), now, id);
        }
        return ApiResult.ok(id);
    }

    @DeleteMapping("/grade-standards/{id}")
    @PreAuthorize("hasAuthority('art:product:manage')")
    @Operation(summary = "删除分级标准（软删）")
    public ApiResult<Void> deleteGradeStandard(@PathVariable Long id) {
        jdbcTemplate.update("UPDATE art_grade_standard SET is_deleted=1,update_time=? WHERE id=?", LocalDateTime.now(), id);
        return ApiResult.ok();
    }

    @GetMapping("/product-images")
    @PreAuthorize("hasAuthority('art:product:view')")
    @Operation(summary = "商品图片列表")
    public ApiResult<List<Map<String, Object>>> productImages(@RequestParam Long productId) {
        return ApiResult.ok(jdbcTemplate.queryForList(
                "SELECT * FROM art_product_image WHERE product_id=? AND is_deleted=0 ORDER BY image_type,sort_order", productId));
    }

    @PostMapping("/product-images")
    @PreAuthorize("hasAuthority('art:product:manage')")
    @Operation(summary = "新增商品图片（1主图 2详情 3图册）")
    public ApiResult<Long> saveProductImage(@RequestBody Map<String, Object> body) {
        Long productId = asLong(body.get("productId"));
        String imageUrl = str(body.get("imageUrl"));
        if (productId == null || imageUrl == null) {
            throw new BizException(ErrorCode.COMMON_400, "productId/imageUrl 必填");
        }
        jdbcTemplate.update("INSERT INTO art_product_image(product_id,image_url,image_type,sort_order,create_time,is_deleted) "
                        + "VALUES(?,?,?,?,?,0)",
                productId, imageUrl, asInt(body.get("imageType")), asInt(body.get("sortOrder")), LocalDateTime.now());
        return ApiResult.ok(jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class));
    }

    @DeleteMapping("/product-images/{id}")
    @PreAuthorize("hasAuthority('art:product:manage')")
    @Operation(summary = "删除商品图片（软删）")
    public ApiResult<Void> deleteProductImage(@PathVariable Long id) {
        jdbcTemplate.update("UPDATE art_product_image SET is_deleted=1 WHERE id=?", id);
        return ApiResult.ok();
    }

    @GetMapping("/prices/member-calc")
    @PreAuthorize("hasAuthority('art:price:view')")
    @Operation(summary = "会员价计算（读取 CRM 会员等级折扣率）")
    public ApiResult<Map<String, Object>> memberCalc(@RequestParam Long skuId,
                                                     @RequestParam Long memberId,
                                                     @RequestParam(required = false, defaultValue = "1") Integer qty) {
        List<Map<String, Object>> skus = jdbcTemplate.queryForList("SELECT price FROM art_sku WHERE id=?", skuId);
        if (skus.isEmpty()) {
            throw new BizException(ErrorCode.COMMON_404, "SKU不存在");
        }
        BigDecimal price = new BigDecimal(String.valueOf(skus.get(0).get("price")));
        List<Map<String, Object>> members = jdbcTemplate.queryForList(
                "SELECT m.level_code,COALESCE(l.discount_rate,1.0000) discount_rate FROM crm_member m "
                        + "LEFT JOIN crm_member_level_config l ON l.level_code=m.level_code AND l.is_deleted=0 WHERE m.id=?",
                memberId);
        String levelCode = members.isEmpty() ? "NORMAL" : String.valueOf(members.get(0).get("level_code"));
        BigDecimal rate = members.isEmpty() ? BigDecimal.ONE
                : new BigDecimal(String.valueOf(members.get(0).get("discount_rate")));
        int quantity = qty == null || qty < 1 ? 1 : qty;
        BigDecimal amount = price.multiply(rate).multiply(BigDecimal.valueOf(quantity))
                .setScale(2, java.math.RoundingMode.HALF_UP);
        return ApiResult.ok(Map.of("skuId", skuId, "memberId", memberId, "levelCode", levelCode,
                "unitPrice", price, "discountRate", rate, "qty", quantity, "amount", amount));
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static Long asLong(Object o) {
        if (o == null) {
            return null;
        }
        return o instanceof Number n ? n.longValue() : Long.parseLong(String.valueOf(o));
    }

    private static int asInt(Object o) {
        if (o == null) {
            return 0;
        }
        return o instanceof Number n ? n.intValue() : Integer.parseInt(String.valueOf(o));
    }

    private static BigDecimal asDecimal(Object o) {
        if (o == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(String.valueOf(o));
    }
}