import { Link } from 'react-router-dom';

const steps = [
  {
    num: '01',
    title: 'Symptom Input & Natural Registry',
    text: 'Patients articulate their symptoms either through free-form clinical narrative (with browser speech recognition) or by selecting standardized observable clinical signs. The interface avoids speculative diagnostics and focuses purely on objective patient presentation.',
  },
  {
    num: '02',
    title: 'Spring Boot REST Gateway & Persistence',
    text: 'Inputs are validated via Bean Validation and passed to a Spring Boot 3 service layer. Using Spring JDBC and JdbcTemplate, records are transactionally stored in normalized MySQL tables with server-generated reference identifiers.',
  },
  {
    num: '03',
    title: 'Machine-Learning Assessment Integration',
    text: 'When a legitimate predictive model is configured, the Spring Boot backend connects via an HTTP client to evaluate condition probabilities. In its absence, the platform honestly returns an explicit PREDICTION_UNAVAILABLE status without fabricating fake diagnoses or synthetic confidence scores.',
  },
  {
    num: '04',
    title: 'Independent Triage Urgency Grading',
    text: 'Crucially, clinical risk triage is decoupled from statistical ML confidence scores. Rule-based physiological red flags determine whether a patient needs routine supportive hydration, physician scheduling, or urgent emergency attention.',
  },
  {
    num: '05',
    title: 'Controlled Supportive Guidance',
    text: 'The platform outputs non-prescriptive, supportive self-care steps alongside unambiguous warning signs for medical escalation. No pharmaceutical medications or dosages are invented.',
  },
  {
    num: '06',
    title: 'Google Places Healthcare Discovery',
    text: 'When in-person assessment is advisable, MediSense queries the Google Places API via the backend service to locate verified clinics, hospitals, and trauma units with actual ratings, opening hours, straight-line distances, and Google Maps directions.',
  },
];

export default function AboutPage() {
  return (
    <div className="app-fade-in">
      <div className="about">
        {/* Header */}
        <div>
          <span className="about__header-label">Full-Stack System Architecture</span>
          <h1 className="about__title">About MediSense</h1>
          <p className="about__subtitle">
            MediSense is an educational healthcare guidance platform engineered to bridge symptom uncertainty and accredited medical care with patient-first transparency.
          </p>
        </div>

        {/* Architecture Steps */}
        <div className="about__section">
          <h2 className="about__section-title">How MediSense works</h2>

          <div className="about__steps">
            {steps.map((step) => (
              <div key={step.num} className="about-step">
                <span className="about-step__number">{step.num}</span>
                <div>
                  <h3 className="about-step__title">{step.title}</h3>
                  <p className="about-step__text">{step.text}</p>
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* Technical Architecture Banner */}
        <div className="tech-banner">
          <h3 className="tech-banner__title">Technical Stack &amp; Architectural Specifications</h3>
          <p className="tech-banner__desc">
            Production-grade full-stack architecture engineered with Spring Boot, Spring JDBC, Flyway migrations, MySQL, and real provider APIs:
          </p>
          <div className="tech-banner__grid">
            <div className="tech-card">
              <strong>Java 17 &amp; Spring Boot 3</strong>
              <span>REST APIs, Triage &amp; Validation</span>
            </div>
            <div className="tech-card">
              <strong>Spring JDBC &amp; MySQL 8</strong>
              <span>Flyway Migrations &amp; Parameterized SQL</span>
            </div>
            <div className="tech-card">
              <strong>Google Places API</strong>
              <span>Real Healthcare Provider Discovery</span>
            </div>
          </div>
        </div>

        <div className="about__cta">
          <Link to="/assessment" className="btn-primary">
            Start Assessment Experience
          </Link>
        </div>
      </div>
    </div>
  );
}
