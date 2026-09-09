package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.MainTopic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MainTopicRepository extends JpaRepository<MainTopic, Integer> {
}
