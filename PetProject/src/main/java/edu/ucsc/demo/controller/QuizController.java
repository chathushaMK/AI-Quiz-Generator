package edu.ucsc.demo.controller;

import edu.ucsc.demo.dto.QuizGenerationRequest;
import edu.ucsc.demo.dto.QuizResponse;
import edu.ucsc.demo.dto.SubjectSummaryResponse;
import edu.ucsc.demo.service.QuizGenerationService;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/quiz")
@CrossOrigin(origins = {"http://localhost:3000", "http://localhost:5173"})
public class QuizController {

    private final QuizGenerationService quizGenerationService;

    public QuizController(QuizGenerationService quizGenerationService) {
        this.quizGenerationService = quizGenerationService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @GetMapping("/subjects")
    public List<SubjectSummaryResponse> subjects() {
        return quizGenerationService.getSubjects();
    }

    @PostMapping("/generate")
    public QuizResponse generate(@RequestBody QuizGenerationRequest request) {
        return quizGenerationService.generate(request);
    }
}

