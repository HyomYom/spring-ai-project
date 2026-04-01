package com.arbeitslose.msa.lesson.domain.order.repository;


import com.arbeitslose.msa.lesson.domain.order.entity.Order;
import com.arbeitslose.msa.lesson.domain.user.entity.User;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

  List<Order> findByUser(User user);
}
