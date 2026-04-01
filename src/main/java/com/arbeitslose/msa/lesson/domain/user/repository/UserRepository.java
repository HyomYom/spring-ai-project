package com.arbeitslose.msa.lesson.domain.user.repository;


import com.arbeitslose.msa.lesson.domain.user.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

  Optional<User> findByEmail(String email);
  // select * from users u where u.email = "~~~";

}
