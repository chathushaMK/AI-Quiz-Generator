package edu.ucsc.demo.repository;

import edu.ucsc.demo.entity.LearningSubject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LearningSubjectRepository extends JpaRepository<LearningSubject, Long> {

    List<LearningSubject> findAllByOrderByNameAsc();
}

