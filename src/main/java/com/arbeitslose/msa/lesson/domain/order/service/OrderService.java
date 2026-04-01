package com.arbeitslose.msa.lesson.domain.order.service;


import com.arbeitslose.msa.lesson.domain.order.dto.request.OrderRequest;
import com.arbeitslose.msa.lesson.domain.order.dto.request.OrderRequest.OrderProductRequest;
import com.arbeitslose.msa.lesson.domain.order.dto.response.OrderResponse;
import com.arbeitslose.msa.lesson.domain.order.entity.Order;
import com.arbeitslose.msa.lesson.domain.order.entity.OrderProduct;
import com.arbeitslose.msa.lesson.domain.order.repository.OrderProductRepository;
import com.arbeitslose.msa.lesson.domain.order.repository.OrderRepository;
import com.arbeitslose.msa.lesson.domain.product.entity.Product;
import com.arbeitslose.msa.lesson.domain.product.repository.ProductRepository;
import com.arbeitslose.msa.lesson.domain.user.entity.User;
import com.arbeitslose.msa.lesson.domain.user.repository.UserRepository;
import com.arbeitslose.msa.lesson.global.constants.enums.OrderStatus;
import com.arbeitslose.msa.lesson.global.exception.DomainException;
import com.arbeitslose.msa.lesson.global.exception.DomainExceptionCode;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


@Slf4j // = log4j
@Service
@RequiredArgsConstructor
public class OrderService {

  private final OrderRepository orderRepository;
  private final ProductRepository productRepository;
  private final UserRepository userRepository;
  private final OrderProductRepository orderProductRepository;


  public OrderResponse order(OrderRequest request) {

    // 1. 사용자 조회
    User user = userRepository.findById(request.getUserId()).orElseThrow(
        () -> new DomainException(DomainExceptionCode.NOT_FOUND_USER)
    );

    // 2. 상품 일괄 조회
    List<@NotNull Long> productIds = request.getProducts().stream().map(OrderProductRequest::getId)
        .toList();

    List<Product> products = productRepository.findAllById(productIds);

    if (products.size() != productIds.size()) {
      throw new DomainException(DomainExceptionCode.NOT_FOUND_PRODUCT);
    }

    Map<Long, Product> productMap = products.stream().collect(Collectors.toMap(Product::getId,
        Function.identity()));

    // 3. 재고 확인 및 감소 + 총 가격 계산
    BigDecimal totalPrice = request.getProducts().stream()
        .map(requestProduct -> {
          Product product = productMap.get(requestProduct.getId());

          if (product.getStock() < requestProduct.getQuantity()) {
            throw new DomainException(DomainExceptionCode.INSUFFICIENT_STOCK);
          }

          product.decreaseStock(requestProduct.getQuantity());

          return product.getPrice().multiply(new BigDecimal(requestProduct.getQuantity()));

        }).reduce(BigDecimal.ZERO, BigDecimal::add);

    Order savedOrder = orderRepository.save(
        Order.builder()
            .user(user)
            .totalPrice(totalPrice)
            .status(OrderStatus.PENDING)
            .build()

    );

    // 5. OrderProduct 생성 및 일괄 저장
    List<OrderProduct> orderProducts = request.getProducts().stream()
        .map(requestProduct -> {
          Product product = productMap.get(requestProduct.getId());

          return OrderProduct.builder()
              .order(savedOrder)
              .product(product)
              .quantity(requestProduct.getQuantity())
              .price(product.getPrice())
              .build();
        })
        .toList();

    orderProductRepository.saveAll(orderProducts);

    return OrderResponse.builder()
        .id(savedOrder.getId())
        .totalPrice(savedOrder.getTotalPrice())
        .status(savedOrder.getStatus())
        .createdAt(savedOrder.getCreatedAt())
        .user(OrderResponse.OrderUserResponse.builder()
            .id(user.getId())
            .name(user.getName())
            .build())
        .products(orderProducts.stream()
            .map(op -> OrderResponse.OrderProductResponse.builder()
                .id(op.getProduct().getId())
                .name(op.getProduct().getName())
                .quantity(op.getQuantity())
                .price(op.getPrice())
                .build())
            .toList())
        .build();
  }


}
