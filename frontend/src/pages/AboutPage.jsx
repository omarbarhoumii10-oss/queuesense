import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Ban,
  Boxes,
  ChartLine,
  CircleCheck,
  Clock,
  Container,
  Database,
  EyeOff,
  GitBranch,
  CalendarClock,
  Layers,
  Map as MapIcon,
  Megaphone,
  Server,
  ShieldCheck,
  Store,
  Workflow,
} from 'lucide-react';
import { LEVELS } from '../lib/occupancy.js';
import './AboutPage.css';

const STEPS = [
  {
    icon: Megaphone,
    title: 'People report',
    text: 'Someone in the queue taps one of five levels, from Empty to Packed. It takes two seconds and shows on the map at once.',
  },
  {
    icon: CalendarClock,
    title: 'History builds up',
    text: 'Each report is stored with its time. Week after week, every place gets a typical profile for each day and hour.',
  },
  {
    icon: ChartLine,
    title: 'Forecasts follow',
    text: 'From that history, QueueSense predicts the next hours and the best time to go, with a confidence level. Recent weeks count more.',
  },
];

const RULES = [
  {
    icon: CircleCheck,
    title: 'Observed',
    text: 'A real report from the last 60 minutes. Shown as a solid pin, with "Reported 5 min ago".',
    sample: 'observed',
  },
  {
    icon: ChartLine,
    title: 'Predicted',
    text: 'No recent report, but enough history: the typical level for this hour, labelled "Predicted" with its confidence.',
    sample: 'predicted',
  },
  {
    icon: Ban,
    title: 'No data',
    text: 'Not enough reports? We say "No recent updates". We never fill the gap with a made-up value.',
    sample: 'none',
  },
];

const STACK = [
  { icon: Server, name: 'Java 17 · Spring Boot 3', text: 'REST API, validation, error handling, layered services' },
  { icon: Database, name: 'PostgreSQL 16', text: 'Places and reports, JPA repositories' },
  { icon: Layers, name: 'Flyway', text: 'Versioned database migrations' },
  { icon: Container, name: 'Docker · Compose', text: 'Multi-stage image, API + database with health checks' },
  { icon: Workflow, name: 'GitHub Actions', text: 'Tests, Docker build and frontend build on every pull request' },
  { icon: Boxes, name: 'React · Vite', text: 'Single-page app, routing, unit tests with Vitest' },
  { icon: MapIcon, name: 'Leaflet · OpenStreetMap', text: 'Interactive map with live occupancy pins' },
  { icon: GitBranch, name: 'JUnit 5 · Mockito', text: 'Unit and integration tests, one pull request per feature' },
];

export default function AboutPage() {
  return (
    <div className="about">
      <header className="about-hero">
        <span className="eyebrow">About QueueSense</span>
        <h1>
          Queues you can see <span>before you leave home.</span>
        </h1>
        <p>
          QueueSense shows and predicts how crowded everyday places are: pharmacies, post offices, banks, university
          restaurants. It is built for the small places that no big tech company maps.
        </p>
      </header>

      <section className="about-section about-problem">
        <div>
          <span className="eyebrow">The problem</span>
          <h2>Everyday queues are invisible</h2>
          <p>
            You only find out how long the queue is once you are standing in it. Big chains have apps, ticket systems
            and busy-hour charts. The corner pharmacy, the local post office or the university restaurant have nothing.
          </p>
        </div>
        <ul className="problem-list">
          <li>
            <EyeOff size={20} />
            <span>
              <strong>No visibility</strong>
              People walk in blind and waste time in line.
            </span>
          </li>
          <li>
            <Store size={20} />
            <span>
              <strong>No tools for small places</strong>
              Small shops and public services can't afford queue systems.
            </span>
          </li>
          <li>
            <Clock size={20} />
            <span>
              <strong>Time lost every week</strong>
              Peaks are predictable, but nobody shares them.
            </span>
          </li>
        </ul>
      </section>

      <section className="about-section">
        <span className="eyebrow">How it works</span>
        <h2>Crowdsourced reports, then forecasts from history</h2>
        <ol className="steps">
          {STEPS.map(({ icon: Icon, title, text }, i) => (
            <li key={title}>
              <span className="steps__icon">
                <Icon size={22} />
              </span>
              <span className="steps__num">Step {i + 1}</span>
              <h3>{title}</h3>
              <p>{text}</p>
            </li>
          ))}
        </ol>
        <p className="about-note">
          Forecasts today come from a statistical baseline: a recency-weighted weekly profile per place. A machine
          learning model is on the roadmap, once there is enough real data to train and evaluate it.
        </p>
      </section>

      <section className="about-section">
        <span className="eyebrow">Data honesty</span>
        <h2>Observed vs predicted. We never invent a value.</h2>
        <div className="rules">
          {RULES.map(({ icon: Icon, title, text, sample }) => (
            <article key={title} className="rule">
              <div className="rule__head">
                <SamplePin kind={sample} />
                <h3>{title}</h3>
                <Icon size={18} className="rule__icon" />
              </div>
              <p>{text}</p>
            </article>
          ))}
        </div>
        <p className="about-note">
          <ShieldCheck size={16} /> Every forecast shows how many past reports it is based on and how confident it is.
        </p>
      </section>

      <section className="about-section">
        <span className="eyebrow">Under the hood</span>
        <h2>Technologies</h2>
        <ul className="stack">
          {STACK.map(({ icon: Icon, name, text }) => (
            <li key={name}>
              <Icon size={20} />
              <span>
                <strong>{name}</strong>
                {text}
              </span>
            </li>
          ))}
        </ul>
      </section>

      <section className="about-author">
        <div>
          <span className="eyebrow">The project</span>
          <h2>Built by Omar Barhoumi</h2>
          <p>
            QueueSense is a portfolio project, designed and built end to end: domain model, REST API, prediction,
            Docker, CI and the web app. The code is open on GitHub.
          </p>
        </div>
        <div className="about-author__actions">
          <Link to="/map" className="btn btn--primary">
            Explore the map <ArrowRight size={16} />
          </Link>
          <a
            href="https://github.com/omarbarhoumii10-oss/queuesense"
            className="btn btn--outline"
            target="_blank"
            rel="noreferrer"
          >
            <GitBranch size={16} /> View the code
          </a>
        </div>
      </section>
    </div>
  );
}

/** Small version of the map pins, so the rules read the same as the map. */
function SamplePin({ kind }) {
  const color = kind === 'none' ? '#94A3B8' : LEVELS.LOW.color;
  const fill = kind === 'predicted' ? '#fff' : color;
  return (
    <svg width="22" height="28" viewBox="0 0 24 32" aria-hidden="true">
      <path
        d="M12 1C5.9 1 1 5.8 1 11.8 1 20 12 31 12 31s11-11 11-19.2C23 5.8 18.1 1 12 1z"
        fill={fill}
        stroke={color}
        strokeWidth="2.5"
      />
      <circle cx="12" cy="11.5" r="4" fill={kind === 'predicted' ? color : '#fff'} />
    </svg>
  );
}
