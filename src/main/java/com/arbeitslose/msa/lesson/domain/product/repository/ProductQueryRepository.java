package com.arbeitslose.msa.lesson.domain.product.repository;

import static com.arbeitslose.msa.lesson.domain.category.entity.QCategory.category;
import static com.arbeitslose.msa.lesson.domain.product.entity.QProduct.product;

import com.arbeitslose.msa.lesson.domain.product.dto.response.ProductResponse;
import com.arbeitslose.msa.lesson.domain.product.dto.response.QProductResponse;
import com.arbeitslose.msa.lesson.domain.product.entity.Product;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ProductQueryRepository {

  private final JPAQueryFactory queryFactory;

  public List<Product> findProducts(String name, Double minPrice, Double maxPrice) {
    return queryFactory
        .selectFrom(product)
        .where(
//            // 각 조건이 null이면 무시됨
//            name != null ? product.name.contains(name) : null,
//            minPrice != null ? product.price.goe(minPrice) : null, // goe: >=
//            maxPrice != null ? product.price.loe(maxPrice) : null  // loe: <=

            //BooleanExpression 적용
//            SELECT * FROM product WHERE ( name liike "%홍길동%" or p.price > minPrice) and p.price < maxPrice
//            nameContains(name).or(priceGoe(minPrice))
            nameContains(name),
            priceGoe(minPrice),
            priceLoe(maxPrice)

        )
        .fetch();
  }

  public List<Product> findProductsByParentCategory(Long parentCategoryId) {
    return queryFactory
        .selectFrom(product)
        .join(product.category, category)
        .where(category.parent.id.eq(parentCategoryId))
        .fetch();
  }


  public Page<ProductResponse> findPagedProducts(String name, Pageable pageable) {
    List<ProductResponse> content = queryFactory
        .select(new QProductResponse(
            product.id,
            product.category.id,
            product.name,
            product.description,
            product.price,
            product.stock,
            product.createdAt
        ))
        .from(product)
        .where(
            nameContains(name)
        )
        .offset(pageable.getOffset())
        .limit(pageable.getPageSize())
        .orderBy(product.createdAt.desc())
        .fetch();

    Long total = queryFactory
        .select(product.count())
        .from(product)
        .where(
            nameContains(name)
        )
        .fetchOne();

    return new PageImpl<>(content, pageable, total);
  }

  // 조건들을 : 매서드로 분리
  private BooleanExpression nameContains(String name) {
    return name != null ? product.name.contains(name) : null;
  }

  private BooleanExpression priceGoe(Double minPrice) {
    return minPrice != null ? product.price.goe(minPrice) : null;
  }

  private BooleanExpression priceLoe(Double maxPrice) {
    return maxPrice != null ? product.price.loe(maxPrice) : null;
  }


}
