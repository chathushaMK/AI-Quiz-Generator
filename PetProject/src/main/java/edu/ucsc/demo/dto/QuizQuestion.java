package edu.ucsc.demo.dto;

import java.util.List;

public record QuizQuestion(
        String question,
        List<String> options,
        String answer
) {
}

