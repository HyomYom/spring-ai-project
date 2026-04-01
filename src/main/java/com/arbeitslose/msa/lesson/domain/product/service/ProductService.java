package com.arbeitslose.msa.lesson.domain.product.service;


import com.arbeitslose.msa.lesson.domain.product.dto.request.ProductRequest;
import com.arbeitslose.msa.lesson.domain.product.dto.response.ProductResponse;
import com.arbeitslose.msa.lesson.domain.product.entity.Product;
import com.arbeitslose.msa.lesson.domain.product.mapper.ProductMapper;
import com.arbeitslose.msa.lesson.domain.product.repository.ProductQueryRepository;
import com.arbeitslose.msa.lesson.domain.product.repository.ProductRepository;
import com.arbeitslose.msa.lesson.global.exception.DomainException;
import com.arbeitslose.msa.lesson.global.exception.DomainExceptionCode;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {

  private final ProductRepository productRepository;
  private final ProductQueryRepository productQueryRepository;
  private final ProductMapper productMapper;
  private final EntityManager entityManager;

  public Page<ProductResponse> getAllProducts(String name, Pageable pageable) {
    return productQueryRepository.findPagedProducts(name, pageable);
  }

  @Transactional(readOnly = true)
  public ProductResponse getProduct(Long id) {
    Product product = productRepository.findById(id)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

    return productMapper.toProductResponse(product);
  }

  @Transactional
  public ProductResponse createProduct(ProductRequest request) {
    Product savedProduct = productRepository.save(productMapper.toEntity(request));

    return productMapper.toProductResponse(savedProduct);
  }

  public ProductResponse updateProduct(Long id, ProductRequest request) {
    Product product = productRepository.findById(id)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));
//    product.update(response.getName(), response.getStock(), response.getDescription(), response.getPrice());
    return ProductResponse.builder().build();
  }

  @Transactional
  public void decreaseStock(Long productId, int quantity) {

    // 1. 상품 조회, 이때 엔티티와 스냅샷이 영속성 컨텍스트에 로드됨
    Product product = productRepository.findById(productId).get();

    // 2. 객체의 상태 변경, 메모리 상의 엔티티 객체 필드만 변경됨
    //    - 현재 엔티티 : Product(id=1, name="노트북". stock=90)
    //    - 스냅샷     : {name="노트북", stock=100}
    product.decreaseStock(quantity);
  }

  // 3. 메서드 종료 -> @Transactional에 의해 트랜잭션 커밋 시도 - > Flush 자동 호출


  @Transactional
  public void createAndFlush(Product product) {

    // 1. 엔티티를 영속성 컨텍스트에 저장. (아직 Insert DB에서 실행되지 않음)
    productRepository.save(product);

    //  2. flush()를 호출하여 Insert 쿼리를 DB에 즉시 전송!
    entityManager.flush();

    //  3. 이후 로직에서 이 product를 ID로 조회하는 다른 쿼리를 하여도
    //      이미 DB에 데이터가 있으므로 정상적으로 조회된다.

  }

  public ProductResponse deleteProduct(Long id) {

    Product product = productRepository.findById(id)
        .orElseThrow(() -> new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT));

    productRepository.deleteById(product.getId());
//    productRepository.delete(product);

    return productMapper.toProductResponse(product);
  }

}
