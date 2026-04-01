package com.arbeitslose.msa.lesson.domain.user.service;


import com.arbeitslose.msa.lesson.domain.order.entity.Order;
import com.arbeitslose.msa.lesson.domain.order.repository.OrderRepository;
import com.arbeitslose.msa.lesson.domain.user.dto.request.UserRequest;
import com.arbeitslose.msa.lesson.domain.user.dto.response.UserResponse;
import com.arbeitslose.msa.lesson.domain.user.entity.User;
import com.arbeitslose.msa.lesson.domain.user.mapper.UserMapper;
import com.arbeitslose.msa.lesson.domain.user.repository.UserRepository;
import com.arbeitslose.msa.lesson.global.exception.DomainException;
import com.arbeitslose.msa.lesson.global.exception.DomainExceptionCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

  private final UserRepository userRepository;
  private final OrderRepository orderRepository;
  private final UserMapper userMapper;
  private final PasswordEncoder passwordEncoder;

  public void getUser() {
    User user = userRepository.findById(1L).get();

    // TODO : 해당 유저에 주문 내역도 같이 Response 해줘;
    List<Order> orders1 = user.getOrder();

    for (Order order : orders1) {
      log.info("Order Status : {}", order.getStatus());

    }

    // or

    List<Order> orders2 = orderRepository.findByUser(user);

    for (Order order : orders2) {
      log.info("Order Status : {}", order.getStatus());

    }

  }

  public UserResponse save(UserRequest request) {

    if (userRepository.findByEmail(request.getEmail()).isPresent()) {
      throw new DomainException(DomainExceptionCode.DUPLICATE_EMAIL);
    }

    String encodedPassword = passwordEncoder.encode(request.getPassword());

    User userEntity = userMapper.toEntity(request, encodedPassword);
    User savedUser = userRepository.save(userEntity);

    return userMapper.toUserResponse(savedUser);
  }

  public UserResponse getUserById(Long id) {
    User user = userRepository.findById(id).orElseThrow(() -> new DomainException(
        DomainExceptionCode.NOT_FOUND_USER));

    return UserResponse.builder()
        .name(user.getName())
        .email(user.getEmail())
        .createdAt(user.getCreatedAt())
        .build();
  }

  public UserResponse update(Long id, UserRequest request) {
    return UserResponse.builder().build();
  }

  public void deleteById(Long id) {
  }
}
