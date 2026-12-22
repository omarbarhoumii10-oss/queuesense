import { NavLink, Link } from 'react-router-dom';
import Logo from './Logo.jsx';
import './NavBar.css';

const LINKS = [
  { to: '/map', label: 'Map' },
  { to: '/business', label: 'For Businesses' },
  { to: '/about', label: 'About' },
  { to: '/pricing', label: 'Pricing' },
];

export default function NavBar() {
  return (
    <header className="nav">
      <div className="nav__inner">
        <Link to="/" className="nav__brand" aria-label="QueueSense home">
          <Logo />
        </Link>
        <nav className="nav__links" aria-label="Main">
          {LINKS.map((link) => (
            <NavLink
              key={link.to}
              to={link.to}
              className={({ isActive }) => `nav__link${isActive ? ' nav__link--active' : ''}`}
            >
              {link.label}
            </NavLink>
          ))}
        </nav>
        <button type="button" className="nav__signin">Sign in</button>
      </div>
    </header>
  );
}
