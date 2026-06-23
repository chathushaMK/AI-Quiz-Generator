package edu.ucsc.demo.dto;

import java.util.List;

public record QuizResponse(
        List<QuizQuestion> questions,
        String source
) {
}

