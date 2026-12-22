import { Link } from 'react-router-dom';
import {
  ArrowRight,
  ChartColumn,
  Building2,
  Check,
  Circle,
  Clock,
  ChartLine,
  MapPin,
  Store,
  Users,
  Zap,
} from 'lucide-react';
import Logo from '../components/Logo.jsx';
import LiveMapPreview from '../components/home/LiveMapPreview.jsx';
import './HomePage.css';

const FEATURES = [
  { icon: Zap, title: 'Real-time updates', text: 'Live on the map' },
  { icon: ChartLine, title: 'Forecasts', text: 'From past reports' },
  { icon: Users, title: 'Crowdsourced', text: 'By the community' },
];

const WHY = [
  { icon: Clock, title: 'Save time', text: 'Find the best time to go.' },
  { icon: Store, title: 'Empower businesses', text: 'Understand and manage queues.' },
  { icon: Building2, title: 'Smarter cities', text: 'Better public services.' },
  { icon: Users, title: 'Built together', text: 'A community that helps.' },
];

// Kept in step with the roadmap in the README
const ROADMAP = [
  {
    title: 'Core MVP',
    items: [
      { label: 'Real-time map', done: true },
      { label: 'Report occupancy', done: true },
      { label: 'Basic forecasts', done: true },
    ],
  },
  {
    title: 'Business tools',
    items: [
      { label: 'Business dashboard', done: true },
      { label: 'Advanced analytics', done: false },
      { label: 'API & widget', done: false },
    ],
  },
  {
    title: 'Smart features',
    items: [
      { label: 'Personalized alerts', done: false },
      { label: 'Multi-language', done: false },
      { label: 'Gamification', done: false },
    ],
  },
];

export default function HomePage() {
  return (
    <div className="home">
      <section className="hero">
        <div className="hero__text">
          <h1>
            Skip the Queue.
            <br />
            <span>Plan Ahead.</span>
          </h1>
          <p className="hero__lead">
            Real-time crowd and queue occupancy tracker and predictor for everyday local places.
          </p>
          <div className="hero__actions">
            <Link to="/map" className="btn btn--primary">
              <MapPin size={18} /> Explore the Map <ArrowRight size={16} />
            </Link>
            <Link to="/business" className="btn btn--outline">
              For Businesses
            </Link>
          </div>
          <ul className="hero__features">
            {FEATURES.map(({ icon: Icon, title, text }) => (
              <li key={title}>
                <Icon size={20} />
                <span>
                  <strong>{title}</strong>
                  {text}
                </span>
              </li>
            ))}
          </ul>
        </div>
        <LiveMapPreview />
      </section>

      <section className="home-row">
        <div className="home-card">
          <h2>Why QueueSense?</h2>
          <ul className="why">
            {WHY.map(({ icon: Icon, title, text }) => (
              <li key={title}>
                <Icon size={26} />
                <strong>{title}</strong>
                <span>{text}</span>
              </li>
            ))}
          </ul>
        </div>

        <div className="home-card">
          <div className="home-card__head">
            <h2>Roadmap</h2>
            <a href="https://github.com/omarbarhoumii10-oss/queuesense#roadmap" target="_blank" rel="noreferrer">
              View all <ArrowRight size={14} />
            </a>
          </div>
          <ol className="roadmap">
            {ROADMAP.map((stage, i) => {
              const done = stage.items.every((item) => item.done);
              return (
                <li key={stage.title}>
                  <span className={`roadmap__step${done ? ' roadmap__step--done' : ''}`}>
                    {done ? <Check size={13} strokeWidth={3} /> : i + 1}
                  </span>
                  <strong>{stage.title}</strong>
                  <ul>
                    {stage.items.map((item) => (
                      <li key={item.label} className={item.done ? 'is-done' : ''}>
                        {item.done ? <Check size={14} /> : <Circle size={12} />}
                        {item.label}
                      </li>
                    ))}
                  </ul>
                </li>
              );
            })}
          </ol>
        </div>
      </section>

      <section className="home-cta">
        <div>
          <ChartColumn size={22} />
          <p>
            Run a pharmacy, a post office or a restaurant? See when your queue peaks and plan your staff.
          </p>
        </div>
        <Link to="/business" className="btn btn--primary">
          Open the dashboard <ArrowRight size={16} />
        </Link>
      </section>

      <footer className="home-footer">
        <Logo size={30} />
        <span>A smarter way to beat the queue.</span>
      </footer>
    </div>
  );
}
