import { Link } from 'react-router-dom';

export default function HomePage() {
  return (
    <div className="app-fade-in">
      {/* Hero Section */}
      <section className="hero">
        <div className="hero__content">
          <div className="hero__badge">
            <span className="hero__badge-dot"></span>
            Thoughtful Symptom Guidance
          </div>

          <h1 className="hero__title">
            Understand your symptoms.<br />Know what to do next.
          </h1>

          <p className="hero__subtitle">
            MediSense helps you understand reported symptoms, assess urgency, and find nearby healthcare facilities with calm, evidence-informed clarity.
          </p>

          <div className="hero__actions">
            <Link to="/assessment" className="btn-primary">
              Start Assessment
              <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.2">
                <path strokeLinecap="round" strokeLinejoin="round" d="M13.5 4.5L21 12m0 0l-7.5 7.5M21 12H3" />
              </svg>
            </Link>
            <button
              className="btn-text"
              onClick={() =>
                document.getElementById('how-it-works-section')?.scrollIntoView({ behavior: 'smooth' })
              }
            >
              How MediSense works
            </button>
          </div>
        </div>

        <div>
          <div className="hero__image-wrapper">
            <img
              src="/hero.jpg"
              alt="Calm woman resting in natural morning light"
              className="hero__image"
            />
            <div className="hero__image-overlay"></div>
          </div>
        </div>
      </section>

      {/* How It Works Section */}
      <section id="how-it-works-section" className="how-it-works">
        <div className="how-it-works__header">
          <div>
            <span className="how-it-works__label">Structured Clarity</span>
            <h2 className="how-it-works__title">How MediSense guides your care</h2>
          </div>
          <p className="how-it-works__desc">
            A four-part journey intentionally unburdened by alarming scores or opaque algorithmic leaps.
          </p>
        </div>

        <div className="how-it-works__grid">
          {[
            { num: '01', title: 'Describe symptoms', desc: 'Enter your observations naturally in plain language or choose from common clinical indicators.' },
            { num: '02', title: 'Get an assessment', desc: 'Review possible matching conditions paired transparently with statistical model alignment values.' },
            { num: '03', title: 'Understand urgency', desc: 'Access an independent risk triage rating decoupled from ML probability to know when care is required.' },
            { num: '04', title: 'Find nearby care', desc: 'Connect directly with accredited clinics, outpatient hospitals, and active emergency trauma centers.' },
          ].map((step) => (
            <div key={step.num} className="step">
              <span className="step__number">{step.num}</span>
              <h3 className="step__title">{step.title}</h3>
              <p className="step__desc">{step.desc}</p>
            </div>
          ))}
        </div>
      </section>

      {/* Philosophy Section */}
      <section className="philosophy">
        <div className="philosophy__grid">
          <div>
            <span className="philosophy__label">Our Core Philosophy</span>
            <h3 className="philosophy__title">Designed for human clarity, not algorithmic speculation</h3>
            <p className="philosophy__desc">
              Digital wellness should never compound distress. We reject synthetic hyperbole, probabilistic guesswork masquerading as certainty, and opaque algorithmic diagnoses.
            </p>
          </div>
          <div className="philosophy__cards">
            <div className="philosophy-card">
              <div className="philosophy-card__icon">99</div>
              <div>
                <h4 className="philosophy-card__title">Clear explanations over definitive claims</h4>
                <p className="philosophy-card__text">
                  We present plausible educational possibilities instead of definitive pronouncements. You receive digestible, medically validated context so you can have more productive consultations with your doctor.
                </p>
              </div>
            </div>
            <div className="philosophy-card">
              <div className="philosophy-card__icon">
                <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                  <path strokeLinecap="round" strokeLinejoin="round" d="M10.5 6h9.75M10.5 6a1.5 1.5 0 11-3 0m3 0a1.5 1.5 0 10-3 0M3.75 6H7.5m3 12h9.75m-9.75 0a1.5 1.5 0 01-3 0m3 0a1.5 1.5 0 00-3 0m-3.75 0H7.5m9-6h3.75m-3.75 0a1.5 1.5 0 01-3 0m3 0a1.5 1.5 0 00-3 0m-9.75 0h9.75" />
                </svg>
              </div>
              <div>
                <h4 className="philosophy-card__title">Transparent urgency decoupled from machine learning</h4>
                <p className="philosophy-card__text">
                  Our clinical urgency rules use rule-based physiological red flags curated by practicing clinicians, ensuring critical safety thresholds are never clouded by statistical hallucinations.
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Health Notice */}
      <section className="health-notice">
        <div className="health-notice__content">
          <div className="health-notice__icon">
            <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
              <path strokeLinecap="round" strokeLinejoin="round" d="M11.25 11.25l.041-.02a.75.75 0 011.063.852l-.708 2.836a.75.75 0 001.063.853l.041-.021M21 12a9 9 0 11-18 0 9 9 0 0118 0zm-9-3.75h.008v.008H12V8.25z" />
            </svg>
          </div>
          <p className="health-notice__text">
            <strong>Important Health Notice:</strong> MediSense provides health-information support and is not a replacement for professional medical diagnosis, laboratory testing, prescriptions, or emergency services.
          </p>
        </div>
        <div className="health-notice__actions">
          <span className="health-notice__emergency">
            Emergency: <strong>112 / 911</strong>
          </span>
          <Link to="/hospitals" className="btn-find-clinics">Find Clinics</Link>
        </div>
      </section>
    </div>
  );
}
