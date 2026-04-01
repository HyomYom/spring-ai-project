package com.arbeitslose.msa.lesson.domain.product.controller;


import com.arbeitslose.msa.lesson.domain.product.dto.request.ProductRequest;
import com.arbeitslose.msa.lesson.domain.product.dto.response.ProductResponse;
import com.arbeitslose.msa.lesson.domain.product.service.ProductService;
import com.arbeitslose.msa.lesson.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController // API 요청을 가장 먼저 받는 클래스로 인식 -> API 스펙이 정의 된 곳
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

  private final ProductService productService;

//  @GetMapping("/api/products/{id}")
//  public Product findById(@PathVariable Long id) {
//    return Product.builder().build();
//  } // API [GET} /api/products/{id}

  @GetMapping("/{id}")
  public ApiResponse<ProductResponse> getProduct(@PathVariable Long id) {
    return ApiResponse.ok(productService.getProduct(id));
  } // API [GET} /api/products/{id}

  @GetMapping
  public ApiResponse<Page<ProductResponse>> getProducts(
      @RequestParam(name = "name", required = false) String name, Pageable pageable) {
    return ApiResponse.ok(productService.getAllProducts(name, pageable));
  }


  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ApiResponse<ProductResponse> createProduct(
      @Valid @RequestBody ProductRequest request) {
    return ApiResponse.ok(productService.createProduct(request));
  }

  @PutMapping
  public ApiResponse<ProductResponse> updateProduct(@Valid @PathVariable Long id,
      @RequestBody ProductRequest productRequest) {
    return ApiResponse.ok(ProductResponse.builder().build());
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public ApiResponse<ProductResponse> deleteProduct(@PathVariable Long id) {
    return ApiResponse.ok(productService.deleteProduct(id));
  }
}
