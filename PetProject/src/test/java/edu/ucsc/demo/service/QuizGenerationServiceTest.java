package edu.ucsc.demo.service;

import edu.ucsc.demo.dto.QuizResponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class QuizGenerationServiceTest {

    @Test
    void fallbackGenerationCreatesFiveQuestions() {
        QuizGenerationService service = new QuizGenerationService("");

        QuizResponse response = service.generate("Photosynthesis is the process plants use to convert light into energy.");

        assertThat(response.questions()).hasSize(5);
        assertThat(response.source()).isEqualTo("fallback");
    }
}

