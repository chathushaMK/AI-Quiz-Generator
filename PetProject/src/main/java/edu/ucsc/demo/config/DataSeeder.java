package edu.ucsc.demo.config;

import edu.ucsc.demo.entity.LearningSubject;
import edu.ucsc.demo.repository.LearningSubjectRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final LearningSubjectRepository learningSubjectRepository;

    public DataSeeder(LearningSubjectRepository learningSubjectRepository) {
        this.learningSubjectRepository = learningSubjectRepository;
    }

    @Override
    public void run(String... args) {
        if (learningSubjectRepository.count() > 0) {
            return;
        }

        learningSubjectRepository.saveAll(List.of(
                new LearningSubject(
                        "Java Basics",
                        "Core Java language concepts",
                        "Variables, data types, operators, control flow, methods, and classes form the foundation of Java programming."
                ),
                new LearningSubject(
                        "Spring Boot",
                        "Build backend APIs quickly",
                        "Spring Boot simplifies Spring configuration, supports REST APIs, dependency injection, and rapid application development."
                ),
                new LearningSubject(
                        "MySQL Database",
                        "Relational database management",
                        "MySQL stores structured data in tables, supports SQL queries, relationships, indexes, and transactional updates."
                ),
                new LearningSubject(
                        "React Frontend",
                        "Build interactive user interfaces",
                        "React uses reusable components, state, props, and hooks to create interactive user interfaces for web applications."
                )
        ));
    }
}

