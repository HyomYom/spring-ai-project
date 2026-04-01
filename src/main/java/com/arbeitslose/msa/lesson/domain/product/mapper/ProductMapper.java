package com.arbeitslose.msa.lesson.domain.product.mapper;

import com.arbeitslose.msa.lesson.domain.product.dto.request.ProductRequest;
import com.arbeitslose.msa.lesson.domain.product.dto.response.ProductResponse;
import com.arbeitslose.msa.lesson.domain.product.entity.Product;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProductMapper {

  ProductResponse toProductResponse(Product product);

  Product toEntity(ProductRequest request);

}
