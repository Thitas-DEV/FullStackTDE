package com.unifan.FullStackTDE.config;

import com.unifan.FullStackTDE.model.MainTopic;
import com.unifan.FullStackTDE.repository.MainTopicRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TopicDataSeeder implements CommandLineRunner {

    private static final List<String> DEFAULT_TOPICS = List.of(
            "Fundamentos",
            "Conceitos Avançados",
            "Aplicação Prática",
            "Modelagem e Projeto"
    );

    private final MainTopicRepository mainTopicRepository;

    public TopicDataSeeder(MainTopicRepository mainTopicRepository) {
        this.mainTopicRepository = mainTopicRepository;
    }

    @Override
    public void run(String... args) {
        for (String topicName : DEFAULT_TOPICS) {
            if (mainTopicRepository.findByNameIgnoreCase(topicName).isEmpty()) {
                mainTopicRepository.save(MainTopic.builder().name(topicName).build());
            }
        }
    }
}
