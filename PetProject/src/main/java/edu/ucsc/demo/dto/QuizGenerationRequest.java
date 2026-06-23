package edu.ucsc.demo.dto;

public class QuizGenerationRequest {

    private Long subjectId;
    private String lessonText;

    public QuizGenerationRequest() {
    }

    public Long getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(Long subjectId) {
        this.subjectId = subjectId;
    }

    public String getLessonText() {
        return lessonText;
    }

    public void setLessonText(String lessonText) {
        this.lessonText = lessonText;
    }
}

