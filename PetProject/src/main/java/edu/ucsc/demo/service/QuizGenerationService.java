package edu.ucsc.demo.service;

import edu.ucsc.demo.dto.LessonQuizRequest;
import edu.ucsc.demo.dto.QuizGenerationRequest;
import edu.ucsc.demo.dto.QuizQuestion;
import edu.ucsc.demo.dto.QuizResponse;
import edu.ucsc.demo.dto.SubjectSummaryResponse;
import edu.ucsc.demo.entity.LearningSubject;
import edu.ucsc.demo.repository.LearningSubjectRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class QuizGenerationService {

    private final RestTemplate restTemplate = new RestTemplate();
    private final String aiServiceBaseUrl;
    private final LearningSubjectRepository learningSubjectRepository;

    public QuizGenerationService(
            @Value("${ai.service.base-url:}") String aiServiceBaseUrl,
            LearningSubjectRepository learningSubjectRepository
    ) {
        this.aiServiceBaseUrl = aiServiceBaseUrl == null ? "" : aiServiceBaseUrl.trim();
        this.learningSubjectRepository = learningSubjectRepository;
    }

    public List<SubjectSummaryResponse> getSubjects() {
        return learningSubjectRepository.findAll(Sort.by("name")).stream()
                .map(subject -> new SubjectSummaryResponse(subject.getId(), subject.getName(), subject.getDescription()))
                .toList();
    }

    public QuizResponse generate(QuizGenerationRequest request) {
        if (request == null) {
            return fallbackResponse("");
        }

        if (request.getSubjectId() != null) {
            LearningSubject subject = learningSubjectRepository.findById(request.getSubjectId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found"));
            return generateFromText(subject.toPromptText());
        }

        return generateFromText(request.getLessonText());
    }

    public QuizResponse generate(LessonQuizRequest request) {
        return request == null ? fallbackResponse("") : generateFromText(request.lessonText());
    }

    public QuizResponse generate(String lessonText) {
        return generateFromText(lessonText);
    }

    private QuizResponse generateFromText(String lessonText) {
        String cleanedText = lessonText == null ? "" : lessonText.trim();

        if (cleanedText.isBlank()) {
            return fallbackResponse("");
        }

        if (!aiServiceBaseUrl.isBlank()) {
            try {
                ResponseEntity<QuizResponse> response = restTemplate.postForEntity(
                        aiServiceBaseUrl + "/generate",
                        new LessonQuizRequest(cleanedText),
                        QuizResponse.class
                );
                if (response.getBody() != null) {
                    return response.getBody();
                }
            } catch (RestClientException ignored) {
                // Fallback below keeps the backend usable when FastAPI/Ollama is offline.
            }
        }

        return fallbackResponse(cleanedText);
    }

    QuizResponse fallbackResponse(String lessonText) {
        String cleanedText = lessonText == null ? "" : lessonText.trim();
        List<String> keywords = extractKeywords(cleanedText);

        List<QuizQuestion> questions = new ArrayList<>();
        questions.add(new QuizQuestion(
                "What is the main idea of this lesson?",
                List.of(
                        keywordLabel(cleanedText, keywords, 0),
                        "The weather forecast",
                        "A random topic",
                        "A shopping list"
                ),
                keywordLabel(cleanedText, keywords, 0)
        ));
        questions.add(new QuizQuestion(
                "Which keyword best captures the lesson?",
                buildOptions(keywords, 0),
                firstKeyword(keywords)
        ));
        questions.add(new QuizQuestion(
                "What should a learner remember most?",
                buildOptions(keywords, 1),
                buildMemoryAnswer(cleanedText, keywords)
        ));
        questions.add(new QuizQuestion(
                "Which statement is most likely true based on the lesson?",
                buildOptions(keywords, 2),
                buildTrueStatement(cleanedText, keywords)
        ));

        return new QuizResponse(questions, "fallback");
    }

    private List<String> extractKeywords(String lessonText) {
        Set<String> keywords = new LinkedHashSet<>();
        for (String token : lessonText.split("\\W+")) {
            if (token.length() >= 5) {
                keywords.add(token.toLowerCase(Locale.ROOT));
            }
            if (keywords.size() == 4) {
                break;
            }
        }
        if (keywords.isEmpty()) {
            keywords.add("lesson");
            keywords.add("topic");
            keywords.add("concept");
        }
        return new ArrayList<>(keywords);
    }

    private List<String> buildOptions(List<String> keywords, int rotationSeed) {
        List<String> options = new ArrayList<>();
        String answer = firstKeyword(keywords);
        options.add(answer);
        options.add(keywordAt(keywords, rotationSeed + 1, "detail"));
        options.add(keywordAt(keywords, rotationSeed + 2, "example"));
        options.add(keywordAt(keywords, rotationSeed + 3, "summary"));
        return options.stream().distinct().collect(Collectors.toList());
    }

    private String buildMemoryAnswer(String lessonText, List<String> keywords) {
        String answer = keywords.size() > 1 ? keywords.get(1) : firstKeyword(keywords);
        if (!lessonText.isBlank()) {
            return answer + " is an important idea from the lesson.";
        }
        return "Key lesson details should be reviewed.";
    }

    private String buildTrueStatement(String lessonText, List<String> keywords) {
        String topic = firstKeyword(keywords);
        if (lessonText.isBlank()) {
            return "The lesson has a central topic.";
        }
        return "The lesson includes the topic: " + topic + ".";
    }

    private String firstKeyword(List<String> keywords) {
        return keywordAt(keywords, 0, "lesson");
    }

    private String keywordLabel(String lessonText, List<String> keywords, int index) {
        if (lessonText.isBlank()) {
            return keywordAt(keywords, index, "lesson");
        }
        return keywordAt(keywords, index, "lesson");
    }

    private String keywordAt(List<String> keywords, int index, String fallback) {
        if (keywords.isEmpty()) {
            return fallback;
        }
        return keywords.get(Math.min(index, keywords.size() - 1));
    }
}

