package com.arbeitslose.msa.lesson.domain.product.dto.request;


import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import org.wildfly.common.annotation.NotNull;

@Getter
@AllArgsConstructor // 생성자가 없으면 json 파싱을 못한다.
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductRequest {

  Long categoryId;

  @NotNull
  String name;

  String description;

  @NotNull
  @Positive //값을 양수로만( 0을 허용하지 않음)
  BigDecimal price;

  @NotNull
  @PositiveOrZero // 값을 양수 또는 0
  Integer stock;

}
