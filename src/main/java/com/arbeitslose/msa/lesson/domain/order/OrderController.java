package com.arbeitslose.msa.lesson.domain.order;


import com.arbeitslose.msa.lesson.domain.order.dto.request.OrderRequest;
import com.arbeitslose.msa.lesson.domain.order.dto.response.OrderResponse;
import com.arbeitslose.msa.lesson.domain.order.service.OrderService;
import com.arbeitslose.msa.lesson.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

  private final OrderService orderService;

  @PostMapping
  public ApiResponse<OrderResponse> placeOrder(@Valid @RequestBody OrderRequest request) {
    return ApiResponse.ok(orderService.order(request));
  }

}
