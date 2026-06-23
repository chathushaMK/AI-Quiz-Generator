import { useEffect, useMemo, useState } from 'react';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '';

export default function App() {
  const [subjects, setSubjects] = useState([]);
  const [selectedSubjectId, setSelectedSubjectId] = useState('');
  const [subjectsLoading, setSubjectsLoading] = useState(true);
  const [subjectsError, setSubjectsError] = useState('');
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [currentQuestionIndex, setCurrentQuestionIndex] = useState(0);
  const [selectedOption, setSelectedOption] = useState('');
  const [feedback, setFeedback] = useState(null);
  const [score, setScore] = useState(0);

  useEffect(() => {
    const loadSubjects = async () => {
      setSubjectsLoading(true);
      setSubjectsError('');

      try {
        const response = await fetch(`${API_BASE_URL}/api/quiz/subjects`);

        if (!response.ok) {
          throw new Error(`Failed to load subjects (${response.status})`);
        }

        const data = await response.json();
        const safeSubjects = Array.isArray(data) ? data : [];
        setSubjects(safeSubjects);

        if (safeSubjects.length > 0) {
          setSelectedSubjectId((currentValue) => currentValue || String(safeSubjects[0].id));
        }
      } catch (loadError) {
        setSubjectsError(loadError.message || 'Could not load subjects from the database.');
      } finally {
        setSubjectsLoading(false);
      }
    };

    loadSubjects();
  }, []);

  const selectedSubject = useMemo(
    () => subjects.find((subject) => String(subject.id) === String(selectedSubjectId)),
    [selectedSubjectId, subjects],
  );

  const canSubmit = useMemo(
    () => Boolean(selectedSubjectId) && !loading && !subjectsLoading,
    [loading, selectedSubjectId, subjectsLoading],
  );

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!selectedSubjectId) return;

    setError('');
    setLoading(true);
    setResult(null);
    setCurrentQuestionIndex(0);
    setSelectedOption('');
    setFeedback(null);
    setScore(0);

    try {
      const response = await fetch(`${API_BASE_URL}/api/quiz/generate`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ subjectId: Number(selectedSubjectId) }),
      });

      if (!response.ok) {
        throw new Error(`Request failed with status ${response.status}`);
      }

      const data = await response.json();
      setResult(data);
    } catch (submitError) {
      setError(submitError.message || 'Something went wrong while generating the quiz.');
    } finally {
      setLoading(false);
    }
  };

  const currentQuestion = result?.questions?.[currentQuestionIndex];
  const quizFinished = Boolean(result) && currentQuestionIndex >= (result.questions?.length || 0);

  const handleOptionChange = (event) => {
    setSelectedOption(event.target.value);
  };

  const handleAnswerSubmit = (event) => {
    event.preventDefault();
    if (!currentQuestion || !selectedOption) return;

    const isCorrect = selectedOption === currentQuestion.answer;
    setFeedback({
      isCorrect,
      correctAnswer: currentQuestion.answer,
    });

    if (isCorrect) {
      setScore((currentScore) => currentScore + 1);
    }
  };

  const handleNextQuestion = () => {
    setFeedback(null);
    setSelectedOption('');
    setCurrentQuestionIndex((currentIndex) => currentIndex + 1);
  };

  return (
    <main className="app-shell">
      <section className="hero-card">
        <div>
          <p className="eyebrow">AI Lesson Quiz Generator</p>
          <h1>Choose a saved subject and generate quiz questions</h1>
          <p className="subtitle">
            React loads subjects from MySQL through Spring Boot. After you choose one, the backend uses the saved
            subject details to generate the quiz.
          </p>
        </div>

        <form className="quiz-form" onSubmit={handleSubmit}>
          <label htmlFor="subjectId">Saved subject</label>
          <select
            id="subjectId"
            value={selectedSubjectId}
            onChange={(event) => setSelectedSubjectId(event.target.value)}
            disabled={subjectsLoading || subjects.length === 0}
          >
            <option value="">{subjectsLoading ? 'Loading subjects...' : 'Select a subject...'}</option>
            {subjects.map((subject) => (
              <option key={subject.id} value={subject.id}>
                {subject.name}
              </option>
            ))}
          </select>

          <div className="subject-summary">
            {selectedSubject ? (
              <>
                <h3>{selectedSubject.name}</h3>
                <p>{selectedSubject.description}</p>
              </>
            ) : (
              <p>{subjectsLoading ? 'Loading subjects from the database...' : 'Select one saved subject to continue.'}</p>
            )}
          </div>

          <button type="submit" disabled={!canSubmit}>
            {loading ? 'Generating...' : 'Generate Quiz'}
          </button>
        </form>
      </section>

      {subjectsError ? <p className="error-banner">{subjectsError}</p> : null}
      {error ? <p className="error-banner">{error}</p> : null}

      {result ? (
        <section className="results-card">
          <div className="results-header">
            <div>
              <p className="eyebrow">Generated Result</p>
              <h2>Quiz Question {quizFinished ? result.questions?.length || 0 : currentQuestionIndex + 1}</h2>
            </div>
            <span className={`source-pill source-${result.source || 'unknown'}`}>
              {result.source || 'unknown'}
            </span>
          </div>

          {quizFinished ? (
            <div className="quiz-finished">
              <h3>Quiz completed</h3>
              <p>
                You answered {score} out of {result.questions?.length || 0} questions correctly.
              </p>
            </div>
          ) : currentQuestion ? (
            <form className="question-card" onSubmit={handleAnswerSubmit}>
              <h3>
                {currentQuestionIndex + 1}. {currentQuestion.question}
              </h3>

              <div className="option-list">
                {currentQuestion.options?.map((option) => (
                  <label className="option-item" key={option}>
                    <input
                      type="radio"
                      name="question-option"
                      value={option}
                      checked={selectedOption === option}
                      onChange={handleOptionChange}
                    />
                    <span>{option}</span>
                  </label>
                ))}
              </div>

              <button type="submit" disabled={!selectedOption || Boolean(feedback)}>
                Submit Answer
              </button>

              {feedback ? (
                <div className={`feedback-box ${feedback.isCorrect ? 'feedback-correct' : 'feedback-wrong'}`}>
                  <p>{feedback.isCorrect ? 'Correct!' : 'Wrong!'}</p>
                  {!feedback.isCorrect ? <p>Correct answer: {feedback.correctAnswer}</p> : null}
                  <button type="button" className="next-button" onClick={handleNextQuestion}>
                    {currentQuestionIndex + 1 < (result.questions?.length || 0) ? 'Next Question' : 'Finish Quiz'}
                  </button>
                </div>
              ) : null}
            </form>
          ) : null}
        </section>
      ) : null}
    </main>
  );
}

