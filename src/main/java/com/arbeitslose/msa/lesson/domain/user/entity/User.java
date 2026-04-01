package com.arbeitslose.msa.lesson.domain.user.entity;


import com.arbeitslose.msa.lesson.domain.order.entity.Order;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UpdateTimestamp;

@Data
@Entity
@Table(name = "users")
@Getter
@DynamicInsert // insert query 생성 시 null이 아닌 값들만 모아 만들어줌
@DynamicUpdate // 특정 변수가 포함되지 않는건 update 시키지 않음
@FieldDefaults(level = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED) //빈생성자
public class User {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  @Setter
  @Column(nullable = false, length = 50)
  String name;
  @Setter
  @Column(nullable = false, unique = true)
  String email;

  @Setter
  @Column(nullable = false)
  String password;

  @Column(nullable = false, updatable = false)
  @CreationTimestamp
  LocalDateTime createdAt;

  @Column
  @UpdateTimestamp
  LocalDateTime updatedAt;

  // -> 근데 여러 충돌 문제로 잘 사용 안한다.
  @OneToMany(mappedBy = "user") // oder가 쓰고 있는 field명
      List<Order> order = new ArrayList<>();

//  protected User(){  = @NoArgsContructor
//
//  }

  @Builder
  public User(String name, String email, String password) {
    this.name = name;
    this.email = email;
    this.password = password;
  }


}
