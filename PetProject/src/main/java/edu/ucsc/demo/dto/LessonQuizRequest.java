package edu.ucsc.demo.dto;

import jakarta.validation.constraints.NotBlank;

public record LessonQuizRequest(
        @NotBlank(message = "Lesson text is required") String lessonText
) {
}

