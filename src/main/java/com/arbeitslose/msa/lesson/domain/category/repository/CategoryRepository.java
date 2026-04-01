package com.arbeitslose.msa.lesson.domain.category.repository;

import com.arbeitslose.msa.lesson.domain.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

}
