import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Building, Check, Info, Sparkles, Store, User, Zap } from 'lucide-react';
import './PricingPage.css';

const PLANS = [
  {
    id: 'individuals',
    icon: User,
    name: 'Individuals',
    tagline: 'For anyone who hates waiting in line.',
    price: 'Free',
    period: 'forever',
    features: ['Live occupancy map', 'Report occupancy in one tap', 'Basic forecasts and best time to go', 'Search and filters by place type'],
    cta: { label: 'Open the map', to: '/map' },
  },
  {
    id: 'small-business',
    icon: Store,
    name: 'Small Business',
    tagline: 'For a pharmacy, a shop or a local office.',
    price: '€14',
    period: 'per month',
    recommended: true,
    features: ['Everything in Individuals', 'Business dashboard', 'Peak hours and busiest days analytics', 'Website widget showing your live status'],
    cta: { label: 'Get started' },
  },
  {
    id: 'professional',
    icon: Zap,
    name: 'Professional',
    tagline: 'For busy places that plan their staff.',
    price: '€39',
    period: 'per month',
    features: ['Everything in Small Business', 'Advanced forecasts', 'Notifications before peaks', 'Data exports (CSV)'],
    cta: { label: 'Go Professional' },
  },
  {
    id: 'enterprise',
    icon: Building,
    name: 'Multi-location',
    tagline: 'For networks of branches and public services.',
    price: 'Custom',
    period: 'on request',
    features: ['Everything in Professional', 'Multiple branches in one account', 'Public API access', 'Consolidated analytics across sites'],
    cta: { label: 'Contact us' },
  },
];

const FAQ = [
  {
    q: 'Is the map free for everyone?',
    a: 'Yes. Seeing and reporting occupancy will always be free: the data comes from the community.',
  },
  {
    q: 'Can a business change what people report?',
    a: 'No. Paid plans give tools to read the data, never to edit it. Reports stay independent.',
  },
  {
    q: 'Can I pay today?',
    a: 'Not yet. These prices are a hypothesis to validate with real businesses. No payment is taken.',
  },
];

export default function PricingPage() {
  const [notice, setNotice] = useState(null);

  return (
    <div className="pricing">
      <header className="pricing-hero">
        <span className="eyebrow">Pricing</span>
        <h1>Free for people. Simple plans for places.</h1>
        <p>Everyone sees and reports queues for free. Businesses pay for the tools that help them manage their own.</p>
      </header>

      <div className="plans">
        {PLANS.map((plan) => (
          <article key={plan.id} className={`plan${plan.recommended ? ' plan--recommended' : ''}`}>
            {plan.recommended && (
              <span className="plan__badge">
                <Sparkles size={13} /> Recommended
              </span>
            )}
            <span className="plan__icon">
              <plan.icon size={20} />
            </span>
            <h2>{plan.name}</h2>
            <p className="plan__tagline">{plan.tagline}</p>
            <p className="plan__price">
              <strong>{plan.price}</strong>
              <span>{plan.period}</span>
            </p>
            {plan.cta.to ? (
              <Link to={plan.cta.to} className="btn btn--outline btn--block plan__cta">
                {plan.cta.label}
              </Link>
            ) : (
              <button
                type="button"
                className={`btn btn--block plan__cta ${plan.recommended ? 'btn--primary' : 'btn--outline'}`}
                onClick={() => setNotice(plan.id)}
              >
                {plan.cta.label}
              </button>
            )}
            {notice === plan.id && (
              <p className="plan__notice" role="status">
                Payments are not enabled: this is a portfolio project.
              </p>
            )}
            <ul className="plan__features">
              {plan.features.map((feature) => (
                <li key={feature}>
                  <Check size={16} strokeWidth={2.5} />
                  {feature}
                </li>
              ))}
            </ul>
          </article>
        ))}
      </div>

      <p className="pricing-disclaimer">
        <Info size={16} /> Validation pricing — this is a portfolio project. Prices exclude VAT and may change.
      </p>

      <section className="faq">
        <h2>Questions</h2>
        <dl>
          {FAQ.map(({ q, a }) => (
            <div key={q}>
              <dt>{q}</dt>
              <dd>{a}</dd>
            </div>
          ))}
        </dl>
      </section>
    </div>
  );
}
